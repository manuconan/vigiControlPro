package com.manuel.vigicontrol.contractor;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ContractorWorkerDtos {

    private ContractorWorkerDtos() {
    }

    public record WorkerRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "Máximo 100 caracteres") String fullName,
            @NotBlank(message = "El DNI/NIE es obligatorio")
            @Size(max = 30, message = "Máximo 30 caracteres")
            @Pattern(regexp = "^[A-Za-z0-9 .\\-]+$", message = "El documento solo admite letras, números, puntos y guiones")
            String document,
            @NotBlank(message = "La empresa es obligatoria")
            @Size(max = 100, message = "Máximo 100 caracteres") String company,
            /** null = activo */
            Boolean active,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record WorkerResponse(
            Long id,
            String fullName,
            String document,
            String company,
            boolean active,
            String notes,
            /** ¿Está dentro de la tienda ahora mismo? */
            boolean inside,
            LocalDateTime createdAt
    ) {
    }

    public record WorkerFilter(
            @Parameter(description = "Busca en nombre, documento y empresa") String q,
            String company,
            @Parameter(description = "true: solo activos") Boolean active
    ) {
    }
}
