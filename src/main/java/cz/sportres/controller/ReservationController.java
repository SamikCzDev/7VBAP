package cz.sportres.controller;

import cz.sportres.config.OpenApiConfig;
import cz.sportres.dto.PageResponse;
import cz.sportres.dto.ReservationRequest;
import cz.sportres.dto.ReservationResponse;
import cz.sportres.security.CurrentUserProvider;
import cz.sportres.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Rezervace")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class ReservationController {

    private final ReservationService reservationService;
    private final CurrentUserProvider currentUserProvider;

    public ReservationController(ReservationService reservationService,
                                 CurrentUserProvider currentUserProvider) {
        this.reservationService = reservationService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @Operation(summary = "Stránkovaný seznam rezervací (uživatel vidí své, ADMIN všechny)")
    public PageResponse<ReservationResponse> list(
            @Parameter(description = VenueController.FILTER_DESCRIPTION + """
                     Pole: id, status, startTime, endTime, totalPrice, venueId, venueName, city, \
                    userEmail, equipment (cv).""",
                    example = "status eq CONFIRMED AND startTime ge 2027-01-01T00:00")
            @RequestParam(required = false) String filter,
            @ParameterObject @PageableDefault(sort = "startTime", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return PageResponse.from(reservationService.findAll(filter, pageable, currentUserProvider.get()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail rezervace")
    public ReservationResponse get(@PathVariable Long id) {
        return reservationService.findById(id, currentUserProvider.get());
    }

    @PostMapping
    @Operation(summary = "Vytvoření rezervace; 409 při kolizi termínu nebo nedostatku vybavení")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse created = reservationService.create(request, currentUserProvider.get());
        return ResponseEntity.created(Locations.ofCreated(created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Změna termínu, sportoviště, poznámky a vybavení rezervace")
    public ReservationResponse update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request) {
        return reservationService.update(id, request, currentUserProvider.get());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Zrušení rezervace; záznam zůstává v historii ve stavu CANCELLED")
    public void cancel(@PathVariable Long id) {
        reservationService.cancel(id, currentUserProvider.get());
    }
}
