package com.javabrains.catalog.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RefreshScope
@RestController
public class CatalogConfigurationController {
    @Value("${catalog.message:Welcome to the movie catalog}")
    private String message;
    private final Environment environment;

    public CatalogConfigurationController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/configuration")
    public ConfigurationResponse getConfiguration() {
        return new ConfigurationResponse(message, environment.getActiveProfiles());
    }

    public static class ConfigurationResponse {
        private final String message;
        private final String[] activeProfiles;

        public ConfigurationResponse(String message, String[] activeProfiles) {
            this.message = message;
            this.activeProfiles = activeProfiles;
        }

        public String getMessage() {
            return message;
        }

        public String[] getActiveProfiles() {
            return activeProfiles;
        }
    }
}
