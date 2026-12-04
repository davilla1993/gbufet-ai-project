package com.dgtcp.gbufet_backend.shared.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Racine de l'application (/sygefe/ en production) : index.html servi directement. Sans ce
 * contrôleur, Spring Boot la sert par un renvoi interne (« welcome page ») qui perd les en-têtes
 * de sécurité (CSP, interdiction de mise en cache). Les autres adresses : voir WebConfig.
 */
@Controller
public class SpaIndexController {

    private static final Resource INDEX = new ClassPathResource("static/index.html");

    @GetMapping("/")
    public ResponseEntity<Resource> index() {
        if (!INDEX.exists()) {
            return ResponseEntity.notFound().build();  // développement : l'écran tourne sur ng serve
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(INDEX);
    }
}
