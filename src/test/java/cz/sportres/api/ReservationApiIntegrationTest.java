package cz.sportres.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import cz.sportres.domain.AppUser;
import cz.sportres.domain.Equipment;
import cz.sportres.domain.Role;
import cz.sportres.domain.SurfaceType;
import cz.sportres.domain.Venue;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationApiIntegrationTest extends AbstractApiIntegrationTest {

    /** A day far enough in the future so the tests do not depend on the current time. */
    private static final LocalDate DAY = LocalDate.now().plusDays(30);

    private Venue court;
    private Venue hall;
    private Equipment racket;
    private AppUser otherUser;

    @BeforeEach
    void setUpCatalog() {
        court = createVenue("Clay Court", "Ostrava", "300.00", SurfaceType.CLAY, false, createSport("Tennis"));
        hall = createVenue("Hall", "Opava", "900.00", SurfaceType.PARQUET, true, createSport("Floorball"));
        racket = createEquipment("Racket", "60.00", 4);
        offer(court, racket);
        offer(hall, racket);
        otherUser = createUser("other@test.cz", Role.USER);
    }

    @Test
    void createReservationCalculatesPriceAndStoresEquipment() throws Exception {
        mockMvc.perform(json(post("/api/reservations"),
                        reservationJson(court, "10:00", "11:30", racket, 2)).with(as(user)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("CONFIRMED")))
                .andExpect(jsonPath("$.venueName", is("Clay Court")))
                .andExpect(jsonPath("$.userEmail", is("user@test.cz")))
                // 1.5 h x 300 + 2 x 60
                .andExpect(jsonPath("$.totalPrice", is(570.00)))
                .andExpect(jsonPath("$.equipment", hasSize(1)))
                .andExpect(jsonPath("$.equipment[0].equipmentName", is("Racket")))
                .andExpect(jsonPath("$.equipment[0].quantity", is(2)));
    }

    @Test
    void createRequiresAuthentication() throws Exception {
        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "10:00", "11:00")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void overlappingReservationReturns409() throws Exception {
        createReservation(user, court, "10:00", "12:00");

        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "11:00", "13:00"))
                        .with(as(otherUser)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("already booked")));
    }

    @Test
    void adjacentReservationAndOtherVenueAreAllowed() throws Exception {
        createReservation(user, court, "10:00", "12:00");

        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "12:00", "13:00"))
                        .with(as(otherUser)))
                .andExpect(status().isCreated());
        mockMvc.perform(json(post("/api/reservations"), reservationJson(hall, "10:00", "12:00"))
                        .with(as(otherUser)))
                .andExpect(status().isCreated());
    }

    @Test
    void equipmentBeyondStockReturns409() throws Exception {
        mockMvc.perform(json(post("/api/reservations"),
                        reservationJson(court, "10:00", "11:00", racket, 3)).with(as(user)))
                .andExpect(status().isCreated());

        // at the same time only 1 of 4 pieces is left for another venue
        mockMvc.perform(json(post("/api/reservations"),
                        reservationJson(hall, "10:30", "11:30", racket, 2)).with(as(otherUser)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("available: 1")));
    }

    @Test
    void equipmentNotOfferedByVenueReturns400() throws Exception {
        Equipment paddle = createEquipment("Paddle", "20.00", 5);

        mockMvc.perform(json(post("/api/reservations"),
                        reservationJson(court, "10:00", "11:00", paddle, 1)).with(as(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.equipment", containsString("not offered by venue")));
    }

    @Test
    void invalidTimesReturn400() throws Exception {
        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "12:00", "11:00")).with(as(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.endTime").exists());

        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "06:00", "09:00")).with(as(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.startTime").exists());

        mockMvc.perform(json(post("/api/reservations"), """
                        {"venueId": %d, "startTime": "2020-01-01T10:00", "endTime": "2020-01-01T11:00"}"""
                        .formatted(court.getId())).with(as(user)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void incompletePayloadReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(json(post("/api/reservations"), """
                        {"equipment": [{"equipmentId": 1, "quantity": 0}]}""").with(as(user)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.venueId").exists())
                .andExpect(jsonPath("$.errors.startTime").exists())
                .andExpect(jsonPath("$.errors['equipment[0].quantity']").exists());
    }

    @Test
    void unknownVenueOrEquipmentReturns404() throws Exception {
        mockMvc.perform(json(post("/api/reservations"), """
                        {"venueId": 999999, "startTime": "%sT10:00", "endTime": "%sT11:00"}"""
                        .formatted(DAY, DAY)).with(as(user)))
                .andExpect(status().isNotFound());

        mockMvc.perform(json(post("/api/reservations"), """
                        {"venueId": %d, "startTime": "%sT10:00", "endTime": "%sT11:00",
                         "equipment": [{"equipmentId": 999999, "quantity": 1}]}"""
                        .formatted(court.getId(), DAY, DAY)).with(as(user)))
                .andExpect(status().isNotFound());
    }

    @Test
    void userSeesOnlyOwnReservationsAdminSeesAll() throws Exception {
        createReservation(user, court, "10:00", "11:00");
        createReservation(otherUser, court, "12:00", "13:00");

        mockMvc.perform(get("/api/reservations").with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].userEmail", is("user@test.cz")));

        mockMvc.perform(get("/api/reservations").with(as(admin)))
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void filterCannotBeUsedToReadForeignReservations() throws Exception {
        createReservation(otherUser, court, "12:00", "13:00");

        mockMvc.perform(get("/api/reservations")
                        .param("filter", "userEmail eq 'other@test.cz' OR id gt 0").with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(0)));
    }

    @Test
    void reservationsCanBeFilteredAndSorted() throws Exception {
        createReservation(user, court, "10:00", "11:00");
        long hallReservation = createReservation(user, hall, "14:00", "16:00", racket, 1);
        mockMvc.perform(delete("/api/reservations/{id}", hallReservation).with(as(user)));
        createReservation(user, hall, "17:00", "18:00", racket, 1);

        mockMvc.perform(get("/api/reservations")
                        .param("filter", "status eq CONFIRMED AND venueName sw 'Hal'").with(as(user)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        mockMvc.perform(get("/api/reservations")
                        .param("filter", "equipment cv 'Racket'")
                        .param("sort", "startTime,asc").with(as(user)))
                .andExpect(jsonPath("$.content[*].status", contains("CANCELLED", "CONFIRMED")));

        mockMvc.perform(get("/api/reservations")
                        .param("filter", "startTime ge %sT12:00 AND totalPrice gt 500".formatted(DAY))
                        .with(as(user)))
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void foreignReservationIsForbidden() throws Exception {
        long id = createReservation(user, court, "10:00", "11:00");

        mockMvc.perform(get("/api/reservations/{id}", id).with(as(otherUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(put("/api/reservations/{id}", id), reservationJson(court, "13:00", "14:00"))
                        .with(as(otherUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/reservations/{id}", id).with(as(otherUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reservations/{id}", id).with(as(admin)))
                .andExpect(status().isOk());
    }

    @Test
    void updateReschedulesAndReplacesEquipment() throws Exception {
        Equipment ball = createEquipment("Ball", "30.00", 5);
        offer(hall, racket, ball);
        long id = createReservation(user, court, "10:00", "11:00", racket, 2);

        // moving to a partly overlapping time must not collide with itself
        mockMvc.perform(json(put("/api/reservations/{id}", id),
                        reservationJson(court, "10:30", "12:30", racket, 1)).with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice", is(660.00)))
                .andExpect(jsonPath("$.equipment[0].quantity", is(1)));

        mockMvc.perform(json(put("/api/reservations/{id}", id),
                        reservationJson(hall, "10:00", "11:00", ball, 3)).with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.venueName", is("Hall")))
                .andExpect(jsonPath("$.totalPrice", is(990.00)))
                .andExpect(jsonPath("$.equipment[*].equipmentName", contains("Ball")));
    }

    @Test
    void updateIntoOccupiedSlotReturns409() throws Exception {
        createReservation(otherUser, court, "14:00", "15:00");
        long id = createReservation(user, court, "10:00", "11:00");

        mockMvc.perform(json(put("/api/reservations/{id}", id), reservationJson(court, "14:30", "15:30"))
                        .with(as(user)))
                .andExpect(status().isConflict());
    }

    @Test
    void cancelFreesTheSlotAndKeepsHistory() throws Exception {
        long id = createReservation(user, court, "10:00", "11:00");

        mockMvc.perform(delete("/api/reservations/{id}", id).with(as(user)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reservations/{id}", id).with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(json(put("/api/reservations/{id}", id), reservationJson(court, "12:00", "13:00"))
                        .with(as(user)))
                .andExpect(status().isConflict());
        mockMvc.perform(json(post("/api/reservations"), reservationJson(court, "10:00", "11:00"))
                        .with(as(otherUser)))
                .andExpect(status().isCreated());
    }

    @Test
    void unknownReservationReturns404() throws Exception {
        mockMvc.perform(get("/api/reservations/999999").with(as(user)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/reservations/999999").with(as(user)))
                .andExpect(status().isNotFound());
    }

    @Test
    void availabilityListsConfirmedReservationsOfTheDay() throws Exception {
        createReservation(user, court, "10:00", "11:00");
        long cancelled = createReservation(user, court, "15:00", "16:00");
        mockMvc.perform(delete("/api/reservations/{id}", cancelled).with(as(user)));

        mockMvc.perform(get("/api/venues/{id}/availability", court.getId()).param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opensAt", is("08:00:00")))
                .andExpect(jsonPath("$.occupied", hasSize(1)))
                .andExpect(jsonPath("$.occupied[0].from", is("10:00:00")));

        mockMvc.perform(get("/api/venues/{id}/availability", court.getId()).param("date", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void venueWithReservationsAndReservedEquipmentCannotBeDeleted() throws Exception {
        createReservation(user, court, "10:00", "11:00", racket, 1);

        mockMvc.perform(delete("/api/venues/{id}", court.getId()).with(as(admin)))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/equipment/{id}", racket.getId()).with(as(admin)))
                .andExpect(status().isConflict());
    }

    private long createReservation(AppUser owner, Venue venue, String from, String to) throws Exception {
        return createReservation(owner, venue, from, to, null, 0);
    }

    private long createReservation(AppUser owner, Venue venue, String from, String to,
                                   Equipment equipment, int quantity) throws Exception {
        String response = mockMvc.perform(json(post("/api/reservations"),
                        reservationJson(venue, from, to, equipment, quantity)).with(as(owner)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private static String reservationJson(Venue venue, String from, String to) {
        return reservationJson(venue, from, to, null, 0);
    }

    private static String reservationJson(Venue venue, String from, String to, Equipment equipment, int quantity) {
        String items = equipment == null
                ? "[]"
                : "[{\"equipmentId\": %d, \"quantity\": %d}]".formatted(equipment.getId(), quantity);
        return """
                {"venueId": %d, "startTime": "%sT%s", "endTime": "%sT%s", "note": "test", "equipment": %s}"""
                .formatted(venue.getId(), DAY, from, DAY, to, items);
    }
}
