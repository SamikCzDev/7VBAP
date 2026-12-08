package cz.sportres.api;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import cz.sportres.domain.AppUser;
import cz.sportres.domain.Equipment;
import cz.sportres.domain.Role;
import cz.sportres.domain.Sport;
import cz.sportres.domain.SurfaceType;
import cz.sportres.domain.Venue;
import cz.sportres.repository.EquipmentRepository;
import cz.sportres.repository.SportRepository;
import cz.sportres.repository.UserRepository;
import cz.sportres.repository.VenueRepository;
import cz.sportres.security.JwtTokenService;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Base of the integration tests: the whole application on H2, requests sent through MockMvc
 * including the security filters. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@Transactional
abstract class AbstractApiIntegrationTest {

    protected static final String PASSWORD = "Password12345";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtTokenService tokenService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected SportRepository sportRepository;
    @Autowired
    protected VenueRepository venueRepository;
    @Autowired
    protected EquipmentRepository equipmentRepository;

    protected MockMvc mockMvc;
    protected AppUser admin;
    protected AppUser user;

    @BeforeEach
    void setUpMockMvcAndUsers() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        admin = createUser("admin@test.cz", Role.ADMIN);
        user = createUser("user@test.cz", Role.USER);
    }

    protected AppUser createUser(String email, Role role) {
        return userRepository.save(new AppUser(email, passwordEncoder.encode(PASSWORD), "Test " + role, role));
    }

    /** Adds an Authorization header with a valid token of the given user to the request. */
    protected RequestPostProcessor as(AppUser authenticated) {
        String token = tokenService.issue(authenticated).value();
        return request -> {
            request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
            return request;
        };
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
        return builder.contentType("application/json").content(body);
    }

    protected Sport createSport(String name) {
        return sportRepository.save(new Sport(name));
    }

    protected Equipment createEquipment(String name, String rentalPrice, int totalQuantity) {
        return equipmentRepository.save(new Equipment(name, new BigDecimal(rentalPrice), totalQuantity));
    }

    protected Venue createVenue(String name, String city, String hourlyPrice, SurfaceType surface,
                                boolean indoor, Sport... sports) {
        Venue venue = new Venue();
        venue.setName(name);
        venue.setAddress("Test Street 1");
        venue.setCity(city);
        venue.setSurface(surface);
        venue.setIndoor(indoor);
        venue.setCapacity(10);
        venue.setHourlyPrice(new BigDecimal(hourlyPrice));
        venue.setOpeningHours(LocalTime.of(8, 0), LocalTime.of(20, 0));
        venue.replaceSports(List.of(sports));
        return venueRepository.save(venue);
    }

    /** Sets the equipment that can be rented at the venue. */
    protected void offer(Venue venue, Equipment... equipment) {
        venue.replaceEquipment(List.of(equipment));
        venueRepository.save(venue);
    }
}
