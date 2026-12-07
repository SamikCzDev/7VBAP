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

    /**
     * Načte sportoviště se zámkem řádku. Souběžné rezervace stejného sportoviště se tím
     * serializují, takže kontrola kolize termínů nemůže proběhnout dvakrát nad stejnými daty.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venue v where v.id = :id")
    Optional<Venue> findByIdForUpdate(@Param("id") Long id);
}
