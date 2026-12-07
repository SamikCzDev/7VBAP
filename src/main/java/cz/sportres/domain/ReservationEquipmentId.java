package cz.sportres.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ReservationEquipmentId implements Serializable {

    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "equipment_id")
    private Long equipmentId;

    protected ReservationEquipmentId() {
        // JPA
    }

    public ReservationEquipmentId(Long reservationId, Long equipmentId) {
        this.reservationId = reservationId;
        this.equipmentId = equipmentId;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public Long getEquipmentId() {
        return equipmentId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ReservationEquipmentId that)) {
            return false;
        }
        return Objects.equals(reservationId, that.reservationId)
                && Objects.equals(equipmentId, that.equipmentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reservationId, equipmentId);
    }
}
