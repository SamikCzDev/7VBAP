package cz.sportres.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** Vazební entita M:N mezi rezervací a vybavením, nese počet půjčených kusů. */
@Entity
@Table(name = "reservation_equipment")
public class ReservationEquipment {

    @EmbeddedId
    private ReservationEquipmentId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("reservationId")
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("equipmentId")
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(nullable = false)
    private int quantity;

    protected ReservationEquipment() {
        // JPA
    }

    ReservationEquipment(Reservation reservation, Equipment equipment, int quantity) {
        this.id = new ReservationEquipmentId(reservation.getId(), equipment.getId());
        this.reservation = reservation;
        this.equipment = equipment;
        this.quantity = quantity;
    }

    /** Porovnává podle id, protože líně načtená vazba může být proxy objekt. */
    boolean refersTo(Equipment other) {
        return equipment.getId().equals(other.getId());
    }

    public Reservation getReservation() {
        return reservation;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public int getQuantity() {
        return quantity;
    }

    void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
