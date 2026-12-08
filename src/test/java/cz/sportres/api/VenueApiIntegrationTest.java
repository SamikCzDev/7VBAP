package cz.sportres.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cz.sportres.domain.Equipment;
import cz.sportres.domain.Sport;
import cz.sportres.domain.SurfaceType;
import cz.sportres.domain.Venue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VenueApiIntegrationTest extends AbstractApiIntegrationTest {

    private Sport tennis;
    private Sport badminton;
    private Sport football;
    private Venue clayCourt;

    @BeforeEach
    void setUpVenues() {
        tennis = createSport("Tennis");
        badminton = createSport("Badminton");
        football = createSport("Football");
        clayCourt = createVenue("Clay Court", "Ostrava", "280.00", SurfaceType.CLAY, false, tennis);
        createVenue("Tennis Hall", "Opava", "420.00", SurfaceType.HARDCOURT, true, tennis, badminton);
        createVenue("Badminton Arena", "Ostrava", "240.00", SurfaceType.SYNTHETIC, true, badminton);
        createVenue("Football Pitch", "Brno", "1200.00", SurfaceType.GRASS, false, football);
    }

    @Test
    void listIsPublicAndPaginated() throws Exception {
        mockMvc.perform(get("/api/venues?page=0&size=3&sort=hourlyPrice,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name",
                        contains("Football Pitch", "Tennis Hall", "Clay Court")))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(3)))
                .andExpect(jsonPath("$.totalElements", is(4)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        mockMvc.perform(get("/api/venues?page=1&size=3&sort=hourlyPrice,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Badminton Arena")));
    }

    @Test
    void sortByUnknownPropertyReturns400() throws Exception {
        mockMvc.perform(get("/api/venues?sort=unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filterByEqualityAndComparison() throws Exception {
        mockMvc.perform(get("/api/venues").param("filter", "city eq 'Ostrava' AND hourlyPrice gt 250"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Clay Court")));
    }

    @Test
    void filterWithParenthesesAndOr() throws Exception {
        mockMvc.perform(get("/api/venues")
                        .param("filter", "(city eq 'Opava' OR city eq 'Brno') AND indoor eq false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Football Pitch")));
    }

    @Test
    void filterWithInNeAndRangeOperators() throws Exception {
        mockMvc.perform(get("/api/venues")
                        .param("filter", "surface in (CLAY, GRASS) AND city ne 'Brno'"))
                .andExpect(jsonPath("$.content[*].name", contains("Clay Court")));

        mockMvc.perform(get("/api/venues")
                        .param("filter", "hourlyPrice ge 240 AND hourlyPrice le 280"))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Clay Court", "Badminton Arena")));

        mockMvc.perform(get("/api/venues").param("filter", "hourlyPrice lt 240"))
                .andExpect(jsonPath("$.totalElements", is(0)));
    }

    @Test
    void filterWithContainsAndStartsWithIsCaseInsensitive() throws Exception {
        mockMvc.perform(get("/api/venues").param("filter", "name ct 'COURT'"))
                .andExpect(jsonPath("$.content[*].name", contains("Clay Court")));

        mockMvc.perform(get("/api/venues").param("filter", "name sw 'tennis'"))
                .andExpect(jsonPath("$.content[*].name", contains("Tennis Hall")));
    }

    @Test
    void filterWithCollectionContains() throws Exception {
        mockMvc.perform(get("/api/venues").param("filter", "sports cv 'Badminton'"))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Tennis Hall", "Badminton Arena")));

        mockMvc.perform(get("/api/venues")
                        .param("filter", "sports cv 'Tennis' AND sports cv 'Badminton'"))
                .andExpect(jsonPath("$.content[*].name", contains("Tennis Hall")));

        mockMvc.perform(get("/api/venues")
                        .param("filter", "sports cv 'Football' OR city eq 'Opava'"))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Football Pitch", "Tennis Hall")));
    }

    @Test
    void invalidFilterReturns400() throws Exception {
        mockMvc.perform(get("/api/venues").param("filter", "city eq"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title", is("Invalid filter")));

        mockMvc.perform(get("/api/venues").param("filter", "secret eq 'x'"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Unknown field")));

        mockMvc.perform(get("/api/venues").param("filter", "capacity gt 'many'"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getReturnsVenueWithSports() throws Exception {
        mockMvc.perform(get("/api/venues/{id}", clayCourt.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Clay Court")))
                .andExpect(jsonPath("$.surface", is("CLAY")))
                .andExpect(jsonPath("$.sports[*].name", contains("Tennis")));
    }

    @Test
    void getUnknownVenueReturns404() throws Exception {
        mockMvc.perform(get("/api/venues/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void getWithNonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/venues/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCreatesUpdatesAndDeletesVenue() throws Exception {
        String location = mockMvc.perform(json(post("/api/venues"), venueJson("New Hall", tennis.getId()))
                        .with(as(admin)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/venues/")))
                .andExpect(jsonPath("$.name", is("New Hall")))
                .andExpect(jsonPath("$.sports[*].name", contains("Tennis")))
                .andReturn().getResponse().getHeader("Location");
        String path = location.substring(location.indexOf("/api/"));

        mockMvc.perform(json(put(path), venueJson("Renamed Hall", badminton.getId(), football.getId()))
                        .with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Renamed Hall")))
                .andExpect(jsonPath("$.sports[*].name", contains("Badminton", "Football")));

        mockMvc.perform(delete(path).with(as(admin)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(path))
                .andExpect(status().isNotFound());
    }

    @Test
    void venueEquipmentCanBeAssignedFilteredAndReplaced() throws Exception {
        Equipment racket = createEquipment("Racket", "60.00", 5);
        Equipment ball = createEquipment("Ball", "30.00", 5);

        String location = mockMvc.perform(json(post("/api/venues"),
                        venueJson("New Hall", tennis.getId()).replace("\"sportIds\"",
                                "\"equipmentIds\": [%d, %d], \"sportIds\"".formatted(racket.getId(), ball.getId())))
                        .with(as(admin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipment[*].name", contains("Ball", "Racket")))
                .andReturn().getResponse().getHeader("Location");
        String path = location.substring(location.indexOf("/api/"));

        mockMvc.perform(get("/api/venues").param("filter", "equipment cv 'Racket'"))
                .andExpect(jsonPath("$.content[*].name", contains("New Hall")));

        // equipment offered by a venue cannot be deleted
        mockMvc.perform(delete("/api/equipment/{id}", racket.getId()).with(as(admin)))
                .andExpect(status().isConflict());

        // omitting equipmentIds removes all offered equipment
        mockMvc.perform(json(put(path), venueJson("New Hall", tennis.getId())).with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipment", hasSize(0)));
        mockMvc.perform(delete("/api/equipment/{id}", racket.getId()).with(as(admin)))
                .andExpect(status().isNoContent());
    }

    @Test
    void createWithUnknownEquipmentReturns404() throws Exception {
        String body = venueJson("Hall", tennis.getId())
                .replace("\"sportIds\"", "\"equipmentIds\": [999999], \"sportIds\"");

        mockMvc.perform(json(post("/api/venues"), body).with(as(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void writeOperationsRequireAdmin() throws Exception {
        String body = venueJson("Hall", tennis.getId());

        mockMvc.perform(json(post("/api/venues"), body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(json(post("/api/venues"), body).with(as(user)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/venues/{id}", clayCourt.getId()).with(as(user)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createWithInvalidPayloadReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(json(post("/api/venues"), """
                        {"name": "", "city": "Ostrava", "capacity": 0, "hourlyPrice": -5, "sportIds": []}""")
                        .with(as(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.capacity").exists())
                .andExpect(jsonPath("$.errors.hourlyPrice").exists())
                .andExpect(jsonPath("$.errors.surface").exists())
                .andExpect(jsonPath("$.errors.sportIds").exists());
    }

    @Test
    void createWithUnknownEnumValueReturns400() throws Exception {
        String body = venueJson("Hall", tennis.getId()).replace("PARQUET", "LAVA");

        mockMvc.perform(json(post("/api/venues"), body).with(as(admin)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithClosingBeforeOpeningReturns400() throws Exception {
        String body = venueJson("Hall", tennis.getId()).replace("22:00", "06:00");

        mockMvc.perform(json(post("/api/venues"), body).with(as(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.closesAt").exists());
    }

    @Test
    void createWithUnknownSportReturns404() throws Exception {
        mockMvc.perform(json(post("/api/venues"), venueJson("Hall", 999999L)).with(as(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateUnknownVenueReturns404() throws Exception {
        mockMvc.perform(json(put("/api/venues/999999"), venueJson("Hall", tennis.getId())).with(as(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(patch("/api/venues/{id}", clayCourt.getId()).with(as(admin)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status", is(405)));
    }

    @Test
    void sportAssignedToVenueCannotBeDeleted() throws Exception {
        mockMvc.perform(delete("/api/sports/{id}", tennis.getId()).with(as(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    void sportCrudAndDuplicateName() throws Exception {
        mockMvc.perform(json(post("/api/sports"), """
                        {"name": "Squash"}""").with(as(admin)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/sports/")));

        mockMvc.perform(json(post("/api/sports"), """
                        {"name": "squash"}""").with(as(admin)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/sports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Badminton", "Football", "Squash", "Tennis")));
    }

    @Test
    void equipmentCrud() throws Exception {
        String location = mockMvc.perform(json(post("/api/equipment"), """
                        {"name": "Racket", "rentalPrice": 60.00, "totalQuantity": 5}""").with(as(admin)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        String path = location.substring(location.indexOf("/api/"));

        mockMvc.perform(json(put(path), """
                        {"name": "Racket Pro", "rentalPrice": 90.00, "totalQuantity": 3}""").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Racket Pro")))
                .andExpect(jsonPath("$.totalQuantity", is(3)));

        mockMvc.perform(json(put(path), """
                        {"name": "Racket", "rentalPrice": -1, "totalQuantity": 3}""").with(as(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rentalPrice").exists());

        mockMvc.perform(delete(path).with(as(admin)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(path))
                .andExpect(status().isNotFound());
    }

    @Test
    void locationHeaderPointsToCreatedResource() throws Exception {
        mockMvc.perform(json(post("/api/sports"), """
                        {"name": "Floorball"}""").with(as(admin)))
                .andExpect(header().string("Location", endsWith(
                        "/api/sports/" + sportRepository.findAll().stream()
                                .filter(sport -> sport.getName().equals("Floorball"))
                                .findFirst().orElseThrow().getId())));
    }

    private static String venueJson(String name, Long... sportIds) {
        return """
                {
                  "name": "%s",
                  "address": "Main Street 1",
                  "city": "Ostrava",
                  "surface": "PARQUET",
                  "indoor": true,
                  "capacity": 20,
                  "hourlyPrice": 500.00,
                  "opensAt": "08:00",
                  "closesAt": "22:00",
                  "sportIds": %s
                }""".formatted(name, java.util.Arrays.toString(sportIds));
    }
}
