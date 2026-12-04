package com.dgtcp.gbufet_backend.auth.twofa.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class EmailTemplateService {

    /** Les valeurs sont échappées : un nom saisi ne peut pas injecter de HTML dans l'email. */
    public String render(String templateName, Map<String, String> variables) throws IOException {
        String template = load(templateName);
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            template = template.replace("{{" + entry.getKey() + "}}", HtmlUtils.htmlEscape(entry.getValue(), "UTF-8"));
        }
        return template;
    }

    private String load(String templateName) throws IOException {
        ClassPathResource resource = new ClassPathResource("templates/" + templateName);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}