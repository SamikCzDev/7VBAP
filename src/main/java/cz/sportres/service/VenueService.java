package cz.sportres.service;

import cz.sportres.dto.VenueAvailabilityResponse;
import cz.sportres.dto.VenueRequest;
import cz.sportres.dto.VenueResponse;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface VenueService {

    /**
     * @param filter výraz pokročilého filtru, může být {@code null}
     */
    Page<VenueResponse> findAll(String filter, Pageable pageable);

    VenueResponse findById(Long id);

    VenueAvailabilityResponse getAvailability(Long id, LocalDate date);

    VenueResponse create(VenueRequest request);

    VenueResponse update(Long id, VenueRequest request);

    void delete(Long id);
}
