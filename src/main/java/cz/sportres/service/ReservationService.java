package cz.sportres.service;

import cz.sportres.dto.ReservationRequest;
import cz.sportres.dto.ReservationResponse;
import cz.sportres.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReservationService {

    /** An administrator sees all reservations, a regular user only their own. */
    Page<ReservationResponse> findAll(String filter, Pageable pageable, CurrentUser currentUser);

    ReservationResponse findById(Long id, CurrentUser currentUser);

    ReservationResponse create(ReservationRequest request, CurrentUser currentUser);

    ReservationResponse update(Long id, ReservationRequest request, CurrentUser currentUser);

    /** Cancels the reservation (status CANCELLED); the record stays in history. */
    void cancel(Long id, CurrentUser currentUser);
}
