package com.youthjupjup.backend.housing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "youthjupjup.api.lh")
public record LhApiProperties(String serviceKey) {
}
