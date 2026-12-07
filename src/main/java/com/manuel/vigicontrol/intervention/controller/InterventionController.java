package com.manuel.vigicontrol.intervention.controller;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.intervention.dto.InterventionFilter;
import com.manuel.vigicontrol.intervention.dto.InterventionRequestDTO;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import com.manuel.vigicontrol.intervention.dto.InterventionResponseDTO;
import com.manuel.vigicontrol.intervention.dto.InterventionStatusRequest;
import com.manuel.vigicontrol.intervention.service.InterventionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


/**
 * Todos los roles pueden consultar y registrar intervenciones.
 * Modificar: el autor o ADMIN/SUPERVISOR (se comprueba en el servicio). Borrar: solo ADMIN.
 */
@RestController
@RequestMapping("/interventions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
public class InterventionController {

    private final InterventionService interventionService;

    /**
     * Ejemplo: /interventions?incidentId=5&status=ABIERTA&page=0&size=20&sort=createdAt,desc
     */
    @GetMapping
    public ResponseEntity<PageResponse<InterventionResponseDTO>> findAll(
            @ParameterObject InterventionFilter filter,
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(interventionService.searchInterventions(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InterventionResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(interventionService.getInterventionById(id));
    }

    @PostMapping
    public ResponseEntity<InterventionResponseDTO> create(@Valid @RequestBody InterventionRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interventionService.createIntervention(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InterventionResponseDTO> update(@PathVariable Long id,
                                                          @Valid @RequestBody InterventionRequestDTO request) {
        return ResponseEntity.ok(interventionService.updateIntervention(id, request));
    }

    /**
     * Cambia el estado: body {"status": "FINALIZADA"}
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<InterventionResponseDTO> updateStatus(@PathVariable Long id,
                                                                @Valid @RequestBody InterventionStatusRequest request) {
        return ResponseEntity.ok(interventionService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        interventionService.deleteIntervention(id);
        return ResponseEntity.noContent().build();
    }
}
