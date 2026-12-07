package com.manuel.vigicontrol.shift.controller;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.shift.dto.ShiftFilter;
import com.manuel.vigicontrol.shift.dto.ShiftRequestDTO;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import com.manuel.vigicontrol.shift.dto.ShiftResponseDTO;
import com.manuel.vigicontrol.shift.dto.ShiftStatusRequest;
import com.manuel.vigicontrol.shift.service.ShiftService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


/**
 * Planificación de turnos (ADMIN/SUPERVISOR). Cada usuario puede ver los suyos en /shifts/me.
 */
@RestController
@RequestMapping("/shifts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
@SecurityRequirement(name = "bearerAuth")
public class ShiftController {

    private final ShiftService shiftService;

    /**
     * Ejemplo: /shifts?userId=4&status=PROGRAMADO&from=2026-12-01&to=2026-12-31&sort=startTime,asc
     */
    @GetMapping
    public ResponseEntity<PageResponse<ShiftResponseDTO>> findAll(
            @ParameterObject ShiftFilter filter,
            @ParameterObject @PageableDefault(sort = "startTime", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(shiftService.searchShifts(filter, pageable));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
    public ResponseEntity<PageResponse<ShiftResponseDTO>> findMine(
            @ParameterObject ShiftFilter filter,
            @ParameterObject @PageableDefault(sort = "startTime", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(shiftService.searchMyShifts(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShiftResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(shiftService.getShiftById(id));
    }

    @PostMapping
    public ResponseEntity<ShiftResponseDTO> create(@Valid @RequestBody ShiftRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.createShift(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ShiftResponseDTO> update(@PathVariable Long id,
                                                   @Valid @RequestBody ShiftRequestDTO request) {
        return ResponseEntity.ok(shiftService.updateShift(id, request));
    }

    /**
     * Cambia el estado: body {"status": "EN_CURSO"}
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ShiftResponseDTO> updateStatus(@PathVariable Long id,
                                                         @Valid @RequestBody ShiftStatusRequest request) {
        return ResponseEntity.ok(shiftService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        shiftService.deleteShift(id);
        return ResponseEntity.noContent().build();
    }
}
