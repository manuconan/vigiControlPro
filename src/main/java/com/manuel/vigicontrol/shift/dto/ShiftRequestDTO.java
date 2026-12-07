package com.manuel.vigicontrol.shift.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Getter
public class ShiftRequestDTO {

    @NotNull(message = "La fecha de inicio es obligatoria")
    private LocalDateTime startTime;

    @NotNull(message = "La fecha de fin es obligatoria")
    private LocalDateTime endTime;

    @NotBlank(message = "El tipo de turno es obligatorio")
    @Size(max = 50, message = "El tipo de turno no puede superar los 50 caracteres")
    private String shiftType;

    @NotNull(message = "La zona de la tienda es obligatoria")
    private StoreZone zone;

    /** Usuario (vigilante) al que se asigna el turno */
    @NotNull(message = "El usuario asignado es obligatorio")
    private Long userId;

    @JsonIgnore
    @AssertTrue(message = "La fecha de fin debe ser posterior a la de inicio")
    public boolean isValidRange() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
