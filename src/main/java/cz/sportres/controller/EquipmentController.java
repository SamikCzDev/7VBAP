package cz.sportres.controller;

import cz.sportres.config.OpenApiConfig;
import cz.sportres.dto.EquipmentRequest;
import cz.sportres.dto.EquipmentResponse;
import cz.sportres.service.EquipmentService;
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
@RequestMapping("/api/equipment")
@Tag(name = "Vybavení")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    @Operation(summary = "Seznam vybavení k zapůjčení")
    public List<EquipmentResponse> list() {
        return equipmentService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail vybavení")
    public EquipmentResponse get(@PathVariable Long id) {
        return equipmentService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Vytvoření vybavení (jen ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody EquipmentRequest request) {
        EquipmentResponse created = equipmentService.create(request);
        return ResponseEntity.created(Locations.ofCreated(created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Úprava vybavení (jen ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request) {
        return equipmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Smazání vybavení (jen ADMIN); 409, pokud je součástí rezervací")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public void delete(@PathVariable Long id) {
        equipmentService.delete(id);
    }
}
