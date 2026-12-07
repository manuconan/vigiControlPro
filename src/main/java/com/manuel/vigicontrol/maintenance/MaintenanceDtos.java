package com.manuel.vigicontrol.maintenance;

import com.manuel.vigicontrol.maintenance.MaintenanceRequestEntity.Status;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class MaintenanceDtos {

    private MaintenanceDtos() {
    }

    public record MaintenanceRequest(
            @NotBlank(message = "El tema es obligatorio")
            @Size(max = 150, message = "Máximo 150 caracteres") String subject,
            @NotBlank(message = "Indica a quién se ha enviado")
            @Size(max = 100, message = "Máximo 100 caracteres") String recipient,
            @Email(message = "El correo del destinatario no es válido")
            @Size(max = 150, message = "Máximo 150 caracteres") String recipientEmail,
            @Size(max = 2000, message = "Máximo 2000 caracteres") String body,
            StoreZone zone,
            Long incidentId,
            /** Si se deja vacío, ahora */
            @PastOrPresent(message = "La fecha de envío no puede ser futura") LocalDateTime sentAt
    ) {
    }

    public record StatusRequest(
            @NotNull(message = "El estado es obligatorio") Status status,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record MaintenanceResponse(
            Long id,
            String subject,
            String recipient,
            String recipientEmail,
            String body,
            StoreZone zone,
            Long incidentId,
            String incidentDescription,
            LocalDateTime sentAt,
            String sentBy,
            Status status,
            long daysOpen,
            LocalDateTime resolvedAt,
            String responseNotes,
            LocalDateTime updatedAt
    ) {
    }

    public record Recipient(String name, String email) {
    }

    public record MaintenanceFilter(
            List<Status> status,
            Long incidentId,
            StoreZone zone,
            @Parameter(description = "Busca en el tema, el destinatario y el texto") String q,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
