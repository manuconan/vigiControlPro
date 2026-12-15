package com.manuel.vigicontrol.contractor;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.contractor.ContractorWorkerDtos.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Fichero de trabajadores de contratas.
 * Dar de alta, modificar, borrar y ver el fichero completo: SOLO ADMIN.
 * El resto del equipo solo puede buscar (para registrar la entrada).
 */
@RestController
@RequestMapping("/contractor-workers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Trabajadores de contratas")
public class ContractorWorkerController {

    private final ContractorWorkerService service;

    @GetMapping
    public PageResponse<WorkerResponse> search(
            @ParameterObject WorkerFilter filter,
            @ParameterObject @PageableDefault(sort = "fullName") Pageable pageable) {
        return service.search(filter, pageable);
    }

    /** Ejemplo: /contractor-workers/lookup?q=isa  o  ?q=34863 */
    @GetMapping("/lookup")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public List<WorkerResponse> lookup(@RequestParam(required = false) String q) {
        return service.lookup(q);
    }

    @GetMapping("/companies")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public List<String> companies() {
        return service.companies();
    }

    @PostMapping
    public ResponseEntity<WorkerResponse> create(@Valid @RequestBody WorkerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public WorkerResponse update(@PathVariable Long id, @Valid @RequestBody WorkerRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
