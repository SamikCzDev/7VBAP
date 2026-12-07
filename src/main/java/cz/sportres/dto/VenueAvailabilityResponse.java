package cz.sportres.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Obsazenost sportoviště v jednom dni: otevírací doba a již zarezervované intervaly. */
public record VenueAvailabilityResponse(
        Long venueId,
        LocalDate date,
        LocalTime opensAt,
        LocalTime closesAt,
        List<TimeSlotResponse> occupied) {
}
