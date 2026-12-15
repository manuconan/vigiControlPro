package com.manuel.vigicontrol.complaint;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ComplaintDtos {

    private ComplaintDtos() {
    }

    public record CaseRequest(
            @NotBlank(message = "El número de caso es obligatorio")
            @Size(max = 50, message = "Máximo 50 caracteres") String caseNumber,
            @NotNull(message = "Indica la fecha y hora de los hechos")
            @PastOrPresent(message = "La fecha de los hechos no puede ser futura") LocalDateTime occurredAt,
            @NotBlank(message = "Describe lo que se denuncia")
            @Size(max = 2000, message = "Máximo 2000 caracteres") String facts,
            @NotNull(message = "Indica el importe (0 si no hay)")
            @DecimalMin(value = "0.00", message = "El importe no puede ser negativo")
            @Digits(integer = 8, fraction = 2, message = "Importe no válido (máximo 2 decimales)") BigDecimal amount,
            boolean repeatOffender,
            @Size(max = 100, message = "Máximo 100 caracteres") String suspectName,
            @Size(max = 30, message = "Máximo 30 caracteres") String suspectDocument,
            @Size(max = 1000, message = "Máximo 1000 caracteres") String notes
    ) {
    }

    /** Fila del listado (sin fotos) */
    public record CaseSummary(
            Long id,
            String caseNumber,
            LocalDateTime occurredAt,
            String facts,
            BigDecimal amount,
            boolean repeatOffender,
            String suspectName,
            String suspectDocument,
            String registeredBy
    ) {
    }

    /** Detalle: con la lista de fotos y los casos anteriores de la misma persona */
    public record CaseDetail(
            Long id,
            String caseNumber,
            LocalDateTime occurredAt,
            String facts,
            BigDecimal amount,
            boolean repeatOffender,
            String suspectName,
            String suspectDocument,
            String notes,
            String registeredBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            /** Otros casos con el mismo documento (pista de reincidencia) */
            long previousCases,
            List<ComplaintPhotoInfo> photos
    ) {
    }

    public record CaseFilter(
            @Parameter(description = "Busca en nº de caso, hechos, nombre y documento") String q,
            @Parameter(description = "true: solo reincidentes") Boolean repeatOffender,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
