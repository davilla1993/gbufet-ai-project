package com.dgtcp.gbufet_backend.auth.twofa.service;

import com.dgtcp.gbufet_backend.auth.twofa.model.AppConfig;
import com.dgtcp.gbufet_backend.auth.twofa.repository.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AppConfigService {

    private final AppConfigRepository repository;

    @Transactional(readOnly = true)
    public boolean getBoolean(String key, boolean defaultValue) {
        return repository.findByConfigKey(key)
                .map(c -> Boolean.parseBoolean(c.getConfigValue()))
                .orElse(defaultValue);
    }

    @Transactional
    public void setBoolean(String key, boolean value) {
        AppConfig config = repository.findByConfigKey(key)
                .orElseGet(() -> AppConfig.builder().configKey(key).build());
        config.setConfigValue(String.valueOf(value));
        repository.save(config);
    }
}