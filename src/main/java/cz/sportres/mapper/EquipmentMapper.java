package cz.sportres.mapper;

import cz.sportres.domain.Equipment;
import cz.sportres.dto.EquipmentResponse;
import org.springframework.stereotype.Component;

@Component
public class EquipmentMapper {

    public EquipmentResponse toResponse(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(),
                equipment.getRentalPrice(), equipment.getTotalQuantity());
    }
}
