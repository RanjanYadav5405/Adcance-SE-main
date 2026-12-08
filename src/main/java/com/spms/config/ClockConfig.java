package com.spms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides the time source for every service. Injecting a Clock instead of calling
 * Instant.now() lets tests replace it with a fixed clock and check exact boundaries.
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();   // all times are stored and compared in UTC
    }
}
