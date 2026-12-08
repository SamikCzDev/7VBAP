package cz.sportres.repository;

import cz.sportres.domain.Venue;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VenueRepository extends JpaRepository<Venue, Long>, JpaSpecificationExecutor<Venue> {

    boolean existsBySportsId(Long sportId);

    boolean existsByEquipmentId(Long equipmentId);

    /**
     * Loads the venue with a row lock. Concurrent bookings of the same venue are thereby
     * serialized, so the overlap check can never run twice over the same data.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venue v where v.id = :id")
    Optional<Venue> findByIdForUpdate(@Param("id") Long id);
}
