package com.manuel.vigicontrol.maintenance;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.maintenance.MaintenanceDtos.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Registro de correos/avisos enviados a mantenimiento y su seguimiento */
@RestController
@RequestMapping("/maintenance-requests")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Avisos a mantenimiento")
public class MaintenanceController {

    private final MaintenanceService service;

    /** Ejemplo: /maintenance-requests?status=PENDIENTE&status=EN_PROCESO */
    @GetMapping
    public PageResponse<MaintenanceResponse> search(
            @ParameterObject MaintenanceFilter filter,
            @ParameterObject @PageableDefault(sort = "sentAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    /** Destinatarios usados anteriormente (para autocompletar) */
    @GetMapping("/recipients")
    public List<Recipient> recipients() {
        return service.recipients();
    }

    @GetMapping("/{id}")
    public MaintenanceResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<MaintenanceResponse> create(@Valid @RequestBody MaintenanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public MaintenanceResponse update(@PathVariable Long id, @Valid @RequestBody MaintenanceRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public MaintenanceResponse setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return service.setStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
