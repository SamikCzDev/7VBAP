package cz.sportres.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** Hodiny jako bean, aby šel čas v testech nahradit pevnou hodnotou. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
