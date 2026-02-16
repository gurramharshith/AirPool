package com.airpool.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Application configuration for async and scheduled tasks.
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfiguration {
    // Async configuration is auto-configured by Spring Boot
}
