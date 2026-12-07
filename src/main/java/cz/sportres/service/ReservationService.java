package cz.sportres.service;

import cz.sportres.dto.ReservationRequest;
import cz.sportres.dto.ReservationResponse;
import cz.sportres.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReservationService {

    /** Správce vidí všechny rezervace, běžný uživatel jen své. */
    Page<ReservationResponse> findAll(String filter, Pageable pageable, CurrentUser currentUser);

    ReservationResponse findById(Long id, CurrentUser currentUser);

    ReservationResponse create(ReservationRequest request, CurrentUser currentUser);

    ReservationResponse update(Long id, ReservationRequest request, CurrentUser currentUser);

    /** Rezervaci zruší (stav CANCELLED); záznam zůstává v historii. */
    void cancel(Long id, CurrentUser currentUser);
}
