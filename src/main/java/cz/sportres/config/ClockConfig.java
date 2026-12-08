package cz.sportres.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** The clock is a bean so that tests can replace the current time with a fixed value. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
