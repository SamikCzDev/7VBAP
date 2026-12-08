package cz.sportres.dto;

import cz.sportres.domain.SurfaceType;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public record VenueResponse(
        Long id,
        String name,
        String address,
        String city,
        SurfaceType surface,
        boolean indoor,
        int capacity,
        BigDecimal hourlyPrice,
        LocalTime opensAt,
        LocalTime closesAt,
        List<SportResponse> sports,
        List<EquipmentResponse> equipment) {
}
