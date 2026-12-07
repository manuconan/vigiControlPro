package com.manuel.vigicontrol.patrol;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.patrol.PatrolDtos.*;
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

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Rondas")
public class PatrolController {

    private static final String MANAGER = "hasAnyRole('ADMIN','SUPERVISOR')";

    private final PatrolService service;

    // ---------- Puntos de control

    @GetMapping("/patrol-points")
    public List<PointResponse> points(@RequestParam(defaultValue = "false") boolean onlyActive) {
        return service.points(onlyActive);
    }

    @PostMapping("/patrol-points")
    @PreAuthorize(MANAGER)
    public ResponseEntity<PointResponse> createPoint(@Valid @RequestBody PointRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPoint(request));
    }

    @PutMapping("/patrol-points/{id}")
    @PreAuthorize(MANAGER)
    public PointResponse updatePoint(@PathVariable Long id, @Valid @RequestBody PointRequest request) {
        return service.updatePoint(id, request);
    }

    @DeleteMapping("/patrol-points/{id}")
    @PreAuthorize(MANAGER)
    public ResponseEntity<Void> deletePoint(@PathVariable Long id) {
        service.deletePoint(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- Rondas

    @GetMapping("/patrols")
    public PageResponse<PatrolResponse> search(
            @ParameterObject PatrolFilter filter,
            @ParameterObject @PageableDefault(sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    /** Mi ronda en curso (204 si no tengo ninguna) */
    @GetMapping("/patrols/current")
    public ResponseEntity<PatrolResponse> current() {
        return service.current().map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/patrols/{id}")
    public PatrolResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** Empezar una ronda */
    @PostMapping("/patrols")
    public ResponseEntity<PatrolResponse> start() {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.start());
    }

    @PostMapping("/patrols/{id}/checks")
    public PatrolResponse check(@PathVariable Long id, @Valid @RequestBody CheckRequest request) {
        return service.check(id, request);
    }

    @PostMapping("/patrols/{id}/finish")
    public PatrolResponse finish(@PathVariable Long id, @Valid @RequestBody(required = false) FinishRequest request) {
        return service.finish(id, request);
    }

    @DeleteMapping("/patrols/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
