package io.github.bharathgopalswamy.accessgate.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** One clock for the whole app, so "today" means the same thing everywhere and tests can control it. */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${accessgate.zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
