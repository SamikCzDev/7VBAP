package cz.sportres.dto;

import java.time.LocalTime;

public record TimeSlotResponse(LocalTime from, LocalTime to) {
}
