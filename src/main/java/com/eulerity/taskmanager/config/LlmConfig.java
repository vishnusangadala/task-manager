package com.eulerity.taskmanager.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LlmConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}