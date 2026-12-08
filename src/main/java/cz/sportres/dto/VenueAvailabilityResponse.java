package cz.sportres.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Occupancy of a venue on one day: opening hours and the intervals already booked. */
public record VenueAvailabilityResponse(
        Long venueId,
        LocalDate date,
        LocalTime opensAt,
        LocalTime closesAt,
        List<TimeSlotResponse> occupied) {
}
