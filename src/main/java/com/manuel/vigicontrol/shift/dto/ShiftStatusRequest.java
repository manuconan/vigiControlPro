package com.manuel.vigicontrol.shift.dto;

import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de PATCH /shifts/{id}/status  ->  {"status": "EN_CURSO"}
 */
public record ShiftStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        ShiftStatus status
) {
}
