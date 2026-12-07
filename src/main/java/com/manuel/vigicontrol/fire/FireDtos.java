package com.manuel.vigicontrol.fire;

import com.manuel.vigicontrol.fire.FireCheckEntity.Result;
import com.manuel.vigicontrol.fire.FireEquipmentEntity.Type;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class FireDtos {

    private FireDtos() {
    }

    public record EquipmentRequest(
            @NotBlank(message = "El código es obligatorio")
            @Size(max = 30, message = "Máximo 30 caracteres")
            @Pattern(regexp = "^[A-Za-z0-9._/-]+$", message = "El código solo puede tener letras, números y . _ / -")
            String code,
            @NotNull(message = "El tipo es obligatorio") Type type,
            @NotBlank(message = "La ubicación es obligatoria")
            @Size(max = 150, message = "Máximo 150 caracteres") String location,
            @NotNull(message = "La zona es obligatoria") StoreZone zone,
            LocalDate nextReview,
            boolean active,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record CheckRequest(
            @NotNull(message = "Indica el resultado") Result result,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record CheckResponse(Long id, Long equipmentId, LocalDateTime checkedAt, String checkedBy, Result result, String notes) {
    }

    public record EquipmentResponse(
            Long id,
            String code,
            Type type,
            String location,
            StoreZone zone,
            LocalDate nextReview,
            boolean active,
            String notes,
            CheckResponse lastCheck,
            /** La revisión oficial ha vencido */
            boolean reviewOverdue,
            /** Sin comprobación de seguridad en los últimos {@link FireService#CHECK_INTERVAL_DAYS} días */
            boolean checkOverdue,
            /** La última comprobación encontró una deficiencia */
            boolean deficiency
    ) {
    }

    public record EquipmentFilter(
            List<Type> type,
            StoreZone zone,
            Boolean active,
            @Parameter(description = "Busca en código, ubicación y observaciones") String q,
            @Parameter(description = "Solo los que requieren atención: revisión vencida, sin comprobar o con deficiencia")
            Boolean attention
    ) {
    }
}
