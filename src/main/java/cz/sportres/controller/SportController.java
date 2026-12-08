package cz.sportres.controller;

import cz.sportres.config.OpenApiConfig;
import cz.sportres.dto.SportRequest;
import cz.sportres.dto.SportResponse;
import cz.sportres.service.SportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sports")
@Tag(name = "Sports")
public class SportController {

    private final SportService sportService;

    public SportController(SportService sportService) {
        this.sportService = sportService;
    }

    @GetMapping
    @Operation(summary = "List of sports")
    public List<SportResponse> list() {
        return sportService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Sport detail")
    public SportResponse get(@PathVariable Long id) {
        return sportService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a sport (ADMIN only)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<SportResponse> create(@Valid @RequestBody SportRequest request) {
        SportResponse created = sportService.create(request);
        return ResponseEntity.created(Locations.ofCreated(created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a sport (ADMIN only)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public SportResponse update(@PathVariable Long id, @Valid @RequestBody SportRequest request) {
        return sportService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a sport (ADMIN only); 409 if it is assigned to a venue")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public void delete(@PathVariable Long id) {
        sportService.delete(id);
    }
}
