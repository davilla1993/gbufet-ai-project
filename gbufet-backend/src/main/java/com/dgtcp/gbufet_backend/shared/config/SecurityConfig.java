package com.dgtcp.gbufet_backend.shared.config;

import com.dgtcp.gbufet_backend.auth.security.CustomUserDetailsService;
import com.dgtcp.gbufet_backend.auth.security.JwtAuthFilter;
import com.dgtcp.gbufet_backend.auth.security.PasswordChangeRequiredFilter;
import com.dgtcp.gbufet_backend.shared.security.SecurityErrorWriter;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.HeaderWriterFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final CustomUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final SecurityErrorWriter securityErrorWriter;
    private final RefusAuditRecorder refusAuditRecorder;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Value("${app.actuator.username}")
    private String actuatorUsername;

    @Value("${app.actuator.password}")
    private String actuatorPassword;

    /**
     * Chaîne dédiée à /actuator/** : HTTP Basic avec un utilisateur en mémoire,
     * indépendante du JWT — c'est ce que consomme le serveur Spring Boot Admin
     * pour lire l'état/les métriques de cette instance.
     * Son gestionnaire d'authentification est sans parent : seuls les identifiants Actuator sont
     * acceptés, jamais les comptes métier (qui échapperaient au limiteur, au verrouillage et à l'audit).
     */
    @Bean
    @Order(1)
    public SecurityFilterChain actuatorSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/actuator/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ACTUATOR"))
                .httpBasic(withDefaults())
                .authenticationManager(actuatorAuthenticationManager());

        return http.build();
    }

    private AuthenticationManager actuatorAuthenticationManager() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(actuatorUserDetailsService());
        provider.setPasswordEncoder(passwordEncoder);
        // ProviderManager construit sans parent : pas de repli sur le gestionnaire global.
        return new ProviderManager(provider);
    }

    @Bean
    public UserDetailsService actuatorUserDetailsService() {
        UserDetails actuatorUser = User.withUsername(actuatorUsername)
                .password(passwordEncoder.encode(actuatorPassword))
                .roles("ACTUATOR")
                .build();
        return new InMemoryUserDetailsManager(actuatorUser);
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // L'API ne sert que du JSON : rien à charger ni à afficher dans un cadre. S'ajoutent aux
                // en-têtes par défaut de Spring (nosniff, X-Frame-Options, HSTS en HTTPS, no-cache).
                // La CSP de l'application Angular est posée par frontendSecurityFilterChain.
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) ->
                                securityErrorWriter.write(req, res, HttpStatus.UNAUTHORIZED, ErrorMessages.TOKEN_MISSING))
                        .accessDeniedHandler((req, res, e) -> {
                                refusAuditRecorder.accesRefuse(req);
                                securityErrorWriter.write(req, res, HttpStatus.FORBIDDEN, ErrorMessages.ACCESS_DENIED);
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/auth/verify-2fa", "/api/auth/resend-otp", "/api/auth/logout").permitAll()
                        .anyRequest().authenticated())
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new PasswordChangeRequiredFilter(securityErrorWriter), JwtAuthFilter.class);

        return http.build();
    }

    /**
     * Fichiers de l'application Angular (index.html, scripts, styles, polices, images), servis par
     * ce même serveur en production (voir WebConfig). Publics : les données passent par /api, protégé
     * ci-dessus. CSP : uniquement des ressources de la même origine ; 'unsafe-inline' pour les styles,
     * qu'Angular injecte dans la page (styles de composants, liaisons [style]).
     */
    @Bean
    @Order(3)
    public SecurityFilterChain frontendSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
                                + "img-src 'self' data:; font-src 'self'; connect-src 'self'; "
                                + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'"))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN))
                        // En-têtes écrits dès l'entrée de la requête : sinon ils sont posés à la validation
                        // de la réponse, que le service des fichiers statiques contourne (index.html,
                        // scripts… partaient sans CSP ni interdiction de cache).
                        .addObjectPostProcessor(new ObjectPostProcessor<HeaderWriterFilter>() {
                            @Override
                            public <O extends HeaderWriterFilter> O postProcess(O filter) {
                                filter.setShouldWriteHeadersEagerly(true);
                                return filter;
                            }
                        }))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        // Par défaut, verrouillage et désactivation sont contrôlés AVANT le mot de passe : un mot de passe
        // faux révélerait alors l'état du compte. Ils sont contrôlés après : seul le titulaire du mot de
        // passe apprend que son compte est verrouillé ou désactivé (sinon : « identifiants incorrects »).
        provider.setPreAuthenticationChecks(user -> { });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (origins.isEmpty()) {
            throw new IllegalStateException("CORS_ALLOWED_ORIGINS doit contenir au moins une origine.");
        }
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Content-Type", "X-Requested-With"));
        // Le cookie du JWT accompagne les requêtes de l'application Angular (origines ci-dessus seulement).
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
