package cz.sportres.controller;

import cz.sportres.config.OpenApiConfig;
import cz.sportres.dto.PageResponse;
import cz.sportres.dto.VenueAvailabilityResponse;
import cz.sportres.dto.VenueRequest;
import cz.sportres.dto.VenueResponse;
import cz.sportres.service.VenueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/venues")
@Tag(name = "Sportoviště")
public class VenueController {

    static final String FILTER_DESCRIPTION = """
            Pokročilý filtr. Operátory: eq, ne, gt, ge, lt, le, in, ct, sw, cv; \
            spojky AND a OR, závorky pro prioritu.""";

    private final VenueService venueService;

    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    @GetMapping
    @Operation(summary = "Stránkovaný seznam sportovišť s filtrem a řazením")
    public PageResponse<VenueResponse> list(
            @Parameter(description = FILTER_DESCRIPTION + """
                     Pole: id, name, address, city, surface, indoor, capacity, hourlyPrice, \
                    opensAt, closesAt, sports (cv).""",
                    example = "(city eq 'Ostrava' OR city eq 'Opava') AND hourlyPrice le 500 AND sports cv 'Tenis'")
            @RequestParam(required = false) String filter,
            @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return PageResponse.from(venueService.findAll(filter, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail sportoviště")
    public VenueResponse get(@PathVariable Long id) {
        return venueService.findById(id);
    }

    @GetMapping("/{id}/availability")
    @Operation(summary = "Obsazené časy sportoviště v daném dni")
    public VenueAvailabilityResponse availability(
            @PathVariable Long id,
            @Parameter(example = "2027-01-15")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return venueService.getAvailability(id, date);
    }

    @PostMapping
    @Operation(summary = "Vytvoření sportoviště včetně přiřazení sportů (jen ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<VenueResponse> create(@Valid @RequestBody VenueRequest request) {
        VenueResponse created = venueService.create(request);
        return ResponseEntity.created(Locations.ofCreated(created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Úprava sportoviště a jeho sportů (jen ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public VenueResponse update(@PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return venueService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Smazání sportoviště (jen ADMIN); 409, pokud k němu existují rezervace")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public void delete(@PathVariable Long id) {
        venueService.delete(id);
    }
}
