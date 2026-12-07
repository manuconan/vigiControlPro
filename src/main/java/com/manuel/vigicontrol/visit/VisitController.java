package com.manuel.vigicontrol.visit;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.visit.VisitDtos.*;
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
@RequestMapping("/visits")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Contratas y visitas")
public class VisitController {

    private final VisitService service;

    /** Ejemplo: /visits?inside=true */
    @GetMapping
    public PageResponse<VisitResponse> search(
            @ParameterObject VisitFilter filter,
            @ParameterObject @PageableDefault(sort = "enteredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    /** Registrar la entrada */
    @PostMapping
    public ResponseEntity<VisitResponse> registerEntry(@Valid @RequestBody VisitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registerEntry(request));
    }

    @PutMapping("/{id}")
    public VisitResponse update(@PathVariable Long id, @Valid @RequestBody VisitRequest request) {
        return service.update(id, request);
    }

    /** Registrar la salida */
    @PostMapping("/{id}/exit")
    public VisitResponse registerExit(@PathVariable Long id, @Valid @RequestBody(required = false) ExitRequest request) {
        return service.registerExit(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
