package com.dgtcp.gbufet_backend.shared.config;

import java.net.ConnectException;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.codecentric.boot.admin.client.registration.Application;
import de.codecentric.boot.admin.client.registration.RegistrationClient;

/**
 * Remplace le WARN + stacktrace du client Spring Boot Admin (masqué dans
 * application.yml) par un message d'une ligne, émis uniquement aux changements
 * d'état : serveur SBA injoignable → enregistré, et inversement.
 */
@Configuration
public class SbaRegistrationLoggingConfig {

    @Bean
    static BeanPostProcessor sbaRegistrationClientLogger() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                return bean instanceof RegistrationClient client ? new LoggingRegistrationClient(client) : bean;
            }
        };
    }

    static final class LoggingRegistrationClient implements RegistrationClient {

        private static final Logger log = LoggerFactory.getLogger(LoggingRegistrationClient.class);

        private final RegistrationClient delegate;

        // null = aucune tentative encore, TRUE = enregistré, FALSE = en échec
        private final AtomicReference<Boolean> registered = new AtomicReference<>();

        LoggingRegistrationClient(RegistrationClient delegate) {
            this.delegate = delegate;
        }

        @Override
        public String register(String adminUrl, Application self) {
            try {
                String id = delegate.register(adminUrl, self);
                if (!Boolean.TRUE.equals(registered.getAndSet(Boolean.TRUE))) {
                    log.info("Monitoring : enregistré auprès de Spring Boot Admin ({}) sous l'id {}", adminUrl, id);
                }
                return id;
            } catch (RuntimeException ex) {
                if (!Boolean.FALSE.equals(registered.getAndSet(Boolean.FALSE))) {
                    if (isConnectionRefused(ex)) {
                        log.warn("Monitoring : serveur Spring Boot Admin non démarré ({}). "
                                + "L'application fonctionne normalement ; nouvel essai automatique en tâche de fond.",
                                adminUrl);
                    } else {
                        log.warn("Monitoring : échec de l'enregistrement auprès de Spring Boot Admin ({}) : {}. "
                                + "Nouvel essai automatique en tâche de fond.", adminUrl, ex.getMessage());
                    }
                }
                throw ex;
            }
        }

        @Override
        public void deregister(String adminUrl, String id) {
            delegate.deregister(adminUrl, id);
        }

        private static boolean isConnectionRefused(Throwable ex) {
            for (Throwable t = ex; t != null; t = t.getCause()) {
                if (t instanceof ConnectException) {
                    return true;
                }
            }
            return false;
        }
    }
}