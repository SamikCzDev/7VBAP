package cz.sportres.dto;

import cz.sportres.domain.ReservationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationResponse(
        Long id,
        Long venueId,
        String venueName,
        Long userId,
        String userEmail,
        LocalDateTime startTime,
        LocalDateTime endTime,
        ReservationStatus status,
        BigDecimal totalPrice,
        String note,
        LocalDateTime createdAt,
        List<ReservationItemResponse> equipment) {
}
