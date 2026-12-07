package com.manuel.vigicontrol.fire;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.fire.FireDtos.*;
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
@RequestMapping("/fire-equipment")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Protección contra incendios")
public class FireController {

    private static final String MANAGER = "hasAnyRole('ADMIN','SUPERVISOR')";

    private final FireService service;

    /** Ejemplo: /fire-equipment?attention=true */
    @GetMapping
    public PageResponse<EquipmentResponse> search(
            @ParameterObject EquipmentFilter filter,
            @ParameterObject @PageableDefault(size = 50, sort = "code") Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping("/{id}")
    public EquipmentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize(MANAGER)
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody EquipmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(MANAGER)
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Registrar una comprobación (cualquier vigilante) */
    @PostMapping("/{id}/checks")
    public ResponseEntity<CheckResponse> addCheck(@PathVariable Long id, @Valid @RequestBody CheckRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addCheck(id, request));
    }

    @GetMapping("/{id}/checks")
    public PageResponse<CheckResponse> checks(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 10, sort = "checkedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.checks(id, pageable);
    }
}
