package com.vvdn.ems.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix="app")
public record AppProperties(
        String jwtSecret,
        long jwtExpirationMs
) {
}
