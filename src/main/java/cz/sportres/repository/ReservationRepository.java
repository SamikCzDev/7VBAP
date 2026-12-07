package cz.sportres.repository;

import cz.sportres.domain.Reservation;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long>, JpaSpecificationExecutor<Reservation> {

    boolean existsByVenueId(Long venueId);

    boolean existsByItemsEquipmentId(Long equipmentId);

    @Query("""
            select count(r) > 0 from Reservation r
            where r.venue.id = :venueId
              and r.status = cz.sportres.domain.ReservationStatus.CONFIRMED
              and r.startTime < :end and r.endTime > :start
              and (:excludedId is null or r.id <> :excludedId)
            """)
    boolean existsOverlapping(@Param("venueId") Long venueId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("excludedId") Long excludedId);

    @Query("""
            select coalesce(sum(i.quantity), 0) from ReservationEquipment i
            where i.equipment.id = :equipmentId
              and i.reservation.status = cz.sportres.domain.ReservationStatus.CONFIRMED
              and i.reservation.startTime < :end and i.reservation.endTime > :start
              and (:excludedId is null or i.reservation.id <> :excludedId)
            """)
    long sumReservedQuantity(@Param("equipmentId") Long equipmentId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end,
                             @Param("excludedId") Long excludedId);

    @Query("""
            select r from Reservation r
            where r.venue.id = :venueId
              and r.status = cz.sportres.domain.ReservationStatus.CONFIRMED
              and r.startTime < :end and r.endTime > :start
            order by r.startTime
            """)
    List<Reservation> findConfirmedBetween(@Param("venueId") Long venueId,
                                           @Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);
}
