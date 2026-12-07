package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.theft.TheftDtos.*;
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

@RestController
@RequestMapping("/thefts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Hurtos y retenciones")
public class TheftController {

    private final TheftService service;

    @GetMapping
    public PageResponse<TheftResponse> search(
            @ParameterObject TheftFilter filter,
            @ParameterObject @PageableDefault(sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    /** Totales de los últimos días: /thefts/stats?days=30 */
    @GetMapping("/stats")
    public TheftStats stats(@RequestParam(required = false) Integer days) {
        return service.stats(days);
    }

    /** Secciones, sitios de envoltorios, perfil, horas y días: /thefts/analysis?days=90 */
    @GetMapping("/analysis")
    public TheftAnalysis analysis(@RequestParam(required = false) Integer days) {
        return service.analysis(days);
    }

    @GetMapping("/{id}")
    public TheftResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<TheftResponse> create(@Valid @RequestBody TheftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public TheftResponse update(@PathVariable Long id, @Valid @RequestBody TheftRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
