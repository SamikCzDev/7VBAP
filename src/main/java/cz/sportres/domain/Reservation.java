package cz.sportres.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(length = 500)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReservationEquipment> items = new ArrayList<>();

    protected Reservation() {
        // JPA
    }

    public Reservation(AppUser user, LocalDateTime createdAt) {
        this.user = user;
        this.createdAt = createdAt;
        this.status = ReservationStatus.CONFIRMED;
    }

    public void schedule(Venue venue, LocalDateTime startTime, LocalDateTime endTime) {
        this.venue = venue;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /**
     * Nastaví půjčené vybavení. Existující položky se upravují na místě, aby se při uložení
     * nemazal a znovu nevkládal řádek se stejným složeným klíčem.
     */
    public void replaceEquipment(List<EquipmentOrder> orders) {
        items.removeIf(item -> orders.stream().noneMatch(order -> item.refersTo(order.equipment())));
        for (EquipmentOrder order : orders) {
            findItem(order.equipment()).ifPresentOrElse(
                    item -> item.setQuantity(order.quantity()),
                    () -> items.add(new ReservationEquipment(this, order.equipment(), order.quantity())));
        }
    }

    private Optional<ReservationEquipment> findItem(Equipment equipment) {
        return items.stream().filter(item -> item.refersTo(equipment)).findFirst();
    }

    public void cancel() {
        this.status = ReservationStatus.CANCELLED;
    }

    public boolean isCancelled() {
        return status == ReservationStatus.CANCELLED;
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public Venue getVenue() {
        return venue;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<ReservationEquipment> getItems() {
        return Collections.unmodifiableList(items);
    }
}
