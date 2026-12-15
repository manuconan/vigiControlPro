package com.manuel.vigicontrol.visit;

import com.manuel.vigicontrol.visit.VisitEntity.VisitorType;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class VisitDtos {

    private VisitDtos() {
    }

    public record VisitRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "Máximo 100 caracteres") String visitorName,
            @NotBlank(message = "El documento (DNI/NIE) es obligatorio")
            @Size(max = 30, message = "Máximo 30 caracteres") String document,
            @Size(max = 100, message = "Máximo 100 caracteres") String company,
            @NotNull(message = "Indica el tipo de visita") VisitorType visitorType,
            @NotBlank(message = "Indica el motivo")
            @Size(max = 255, message = "Máximo 255 caracteres") String reason,
            @Size(max = 100, message = "Máximo 100 caracteres") String host,
            @Size(max = 30, message = "Máximo 30 caracteres") String badge,
            @Size(max = 20, message = "Máximo 20 caracteres") String vehiclePlate,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes,
            /** Opcional: trabajador del fichero de contratas. Si se indica, nombre, DNI y empresa se toman de su ficha */
            Long workerId
    ) {
    }

    public record ExitRequest(@Size(max = 500, message = "Máximo 500 caracteres") String notes) {
    }

    public record VisitResponse(
            Long id,
            String visitorName,
            String document,
            String company,
            VisitorType visitorType,
            String reason,
            String host,
            String badge,
            String vehiclePlate,
            LocalDateTime enteredAt,
            LocalDateTime exitedAt,
            boolean inside,
            String registeredBy,
            String exitRegisteredBy,
            String notes,
            Long workerId,
            /** Salida no registrada: la cerró el sistema al cambiar de día */
            boolean autoClosed
    ) {
    }

    public record VisitFilter(
            @Parameter(description = "true: solo quien está dentro ahora") Boolean inside,
            List<VisitorType> type,
            @Parameter(description = "Busca en nombre, documento, empresa, matrícula, tarjeta y a quién visita") String q,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "true: solo las que se cerraron solas (nadie registró la salida)") Boolean autoClosed
    ) {
    }
}
