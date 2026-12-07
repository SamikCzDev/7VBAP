package cz.sportres.mapper;

import cz.sportres.domain.Reservation;
import cz.sportres.domain.ReservationEquipment;
import cz.sportres.dto.ReservationItemResponse;
import cz.sportres.dto.ReservationResponse;
import cz.sportres.dto.TimeSlotResponse;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public ReservationResponse toResponse(Reservation reservation) {
        List<ReservationItemResponse> items = reservation.getItems().stream()
                .map(this::toItemResponse)
                .sorted(Comparator.comparing(ReservationItemResponse::equipmentName))
                .toList();
        return new ReservationResponse(
                reservation.getId(),
                reservation.getVenue().getId(),
                reservation.getVenue().getName(),
                reservation.getUser().getId(),
                reservation.getUser().getEmail(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus(),
                reservation.getTotalPrice(),
                reservation.getNote(),
                reservation.getCreatedAt(),
                items);
    }

    public TimeSlotResponse toTimeSlot(Reservation reservation) {
        return new TimeSlotResponse(
                reservation.getStartTime().toLocalTime(), reservation.getEndTime().toLocalTime());
    }

    private ReservationItemResponse toItemResponse(ReservationEquipment item) {
        return new ReservationItemResponse(item.getEquipment().getId(), item.getEquipment().getName(),
                item.getQuantity(), item.getEquipment().getRentalPrice());
    }
}
