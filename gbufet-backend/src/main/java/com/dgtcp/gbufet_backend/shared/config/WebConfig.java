package com.dgtcp.gbufet_backend.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sert l'application Angular construite dans l'image Docker (copiée dans classpath:/static).
 * Un fichier existant est servi tel quel ; toute autre adresse de l'application
 * (/elaboration, /liquidations…) reçoit index.html, et le routeur Angular affiche l'écran.
 * Les adresses /api et /actuator inconnues restent des 404 (pas de page HTML à la place du JSON).
 * En développement, static/ est vide : rien n'est servi, l'écran tourne sur ng serve.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String STATIC = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        if (resourcePath.startsWith("api/") || resourcePath.startsWith("actuator/")) {
                            return null;
                        }
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        // Fichier absent (ex. /sygefe/assets/x.png) : 404, pas index.html
                        if (resourcePath.contains(".")) {
                            return null;
                        }
                        Resource index = new ClassPathResource("static/index.html");
                        return index.exists() ? index : null;
                    }
                });
    }
}
