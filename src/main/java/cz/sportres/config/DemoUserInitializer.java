package cz.sportres.config;

import cz.sportres.domain.AppUser;
import cz.sportres.domain.Role;
import cz.sportres.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Při startu založí ukázkové účty, pokud ještě neexistují. Hesla se hashují aplikací,
 * proto účty nejsou součástí SQL migrací. Lze vypnout přes {@code app.seed-demo-users=false}.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-users", havingValue = "true")
public class DemoUserInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoUserInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfMissing("admin@sportres.cz", "Admin123!", "Správce systému", Role.ADMIN);
        createIfMissing("user@sportres.cz", "User1234!", "Jana Nováková", Role.USER);
    }

    private void createIfMissing(String email, String password, String fullName, Role role) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(new AppUser(email, passwordEncoder.encode(password), fullName, role));
        }
    }
}
