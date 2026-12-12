package com.taskmaster.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed binding for the {@code taskmaster.*} properties in application.yml. */
@ConfigurationProperties(prefix = "taskmaster")
public record AppProperties(Jwt jwt, String uploadDir) {
    public record Jwt(String secret, long expirationMinutes) {}
}
