package com.manuel.vigicontrol.incident.controller;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.incident.dto.IncidentFilter;
import com.manuel.vigicontrol.incident.dto.IncidentRequestDTO;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import com.manuel.vigicontrol.incident.dto.IncidentResponseDTO;
import com.manuel.vigicontrol.incident.dto.IncidentStatusRequest;
import com.manuel.vigicontrol.incident.service.IncidentService;
import com.manuel.vigicontrol.incident.dto.IncidentStatsDTO;
import com.manuel.vigicontrol.incident.service.IncidentStatsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class IncidentController {

    private final IncidentService incidentService;
    private final IncidentStatsService incidentStatsService;

    /**
     * Listado paginado con filtros. Ejemplo:
     * /incidents?status=ABIERTA&priority=CRITICA&zone=CAJAS&from=2026-01-01&page=0&size=20&sort=createdAt,desc
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public ResponseEntity<PageResponse<IncidentResponseDTO>> getIncidents(
            @ParameterObject IncidentFilter filter,
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(incidentService.searchIncidents(filter, pageable));
    }

    /**
     * Cifras para el panel: totales, por estado, activas por prioridad,
     * y por zona y por día en los últimos {@code days} días (1-90, por defecto 14).
     */
    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public ResponseEntity<IncidentStatsDTO> getStats(
            @RequestParam(defaultValue = "" + IncidentStatsService.DEFAULT_DAYS) int days) {
        return ResponseEntity.ok(incidentStatsService.getStats(days));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public ResponseEntity<IncidentResponseDTO> getIncidentById(@PathVariable Long id) {
        return ResponseEntity.ok(incidentService.getIncidentById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public ResponseEntity<IncidentResponseDTO> createIncident(@Valid @RequestBody IncidentRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.createIncident(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<IncidentResponseDTO> updateIncident(@PathVariable Long id,
                                                              @Valid @RequestBody IncidentRequestDTO request) {
        return ResponseEntity.ok(incidentService.updateIncident(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> deleteIncidentById(@PathVariable Long id) {
        incidentService.deleteIncident(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Cambia el estado: body {"status": "EN_CURSO"}
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<IncidentResponseDTO> updateStatus(@PathVariable Long id,
                                                            @Valid @RequestBody IncidentStatusRequest request) {
        return ResponseEntity.ok(incidentService.updateStatus(id, request.status()));
    }
}
