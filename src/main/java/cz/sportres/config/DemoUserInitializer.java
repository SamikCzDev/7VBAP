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
 * Creates the demo accounts on startup unless they already exist. Passwords are hashed by the
 * application, which is why the accounts are not part of the SQL migrations. Can be turned off
 * with {@code app.seed-demo-users=false}.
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
        createIfMissing("admin@sportres.cz", "Admin123!", "System Administrator", Role.ADMIN);
        createIfMissing("user@sportres.cz", "User1234!", "Jane Novak", Role.USER);
    }

    private void createIfMissing(String email, String password, String fullName, Role role) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(new AppUser(email, passwordEncoder.encode(password), fullName, role));
        }
    }
}
