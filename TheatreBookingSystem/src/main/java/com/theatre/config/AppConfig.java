package com.theatre.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** Injectable clock so "past date / past show time" rules are testable. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
