package com.manuel.vigicontrol.asset;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Peticiones y respuestas de llaves, EPIs y préstamos */
public final class AssetDtos {

    private AssetDtos() {
    }

    public record AssetRequest(
            @NotBlank(message = "El código es obligatorio")
            @Size(max = 30, message = "El código no puede superar los 30 caracteres")
            @Pattern(regexp = "^[A-Za-z0-9._/-]+$", message = "El código solo puede tener letras, números y . _ / -")
            String code,
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
            String name,
            @NotNull(message = "La categoría es obligatoria") AssetCategory category,
            StoreZone zone,
            @Size(max = 100, message = "La ubicación no puede superar los 100 caracteres") String storageLocation,
            @Size(max = 60, message = "El número de serie no puede superar los 60 caracteres") String serialNumber,
            LocalDate nextInspection,
            LocalDate expiryDate,
            @Size(max = 500, message = "Las observaciones no pueden superar los 500 caracteres") String notes
    ) {
    }

    public record StatusRequest(@NotNull(message = "El estado es obligatorio") AssetStatus status) {
    }

    public record LoanRequest(
            @NotBlank(message = "Indica quién se lo lleva")
            @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
            String holderName,
            @Size(max = 100, message = "La empresa no puede superar los 100 caracteres") String holderCompany,
            @Size(max = 30, message = "El documento no puede superar los 30 caracteres") String holderDocument,
            @Size(max = 255, message = "El motivo no puede superar los 255 caracteres") String reason,
            /** Hora prevista de devolución (opcional) */
            LocalDateTime dueAt
    ) {
    }

    public record ReturnRequest(
            @NotNull(message = "Indica en qué estado se devuelve") ReturnCondition condition,
            @Size(max = 500, message = "Las observaciones no pueden superar los 500 caracteres") String notes
    ) {
    }

    public record AssetResponse(
            Long id,
            String code,
            String name,
            AssetCategory category,
            StoreZone zone,
            String storageLocation,
            String serialNumber,
            LocalDate nextInspection,
            LocalDate expiryDate,
            AssetStatus status,
            String notes,
            /** Caducado según la fecha del fabricante */
            boolean expired,
            /** Revisión obligatoria vencida */
            boolean inspectionOverdue,
            /** ¿Se puede entregar ahora mismo? */
            boolean available,
            /** Préstamo abierto, si está prestado */
            LoanResponse currentLoan,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record LoanResponse(
            Long id,
            Long assetId,
            String assetCode,
            String assetName,
            AssetCategory assetCategory,
            String holderName,
            String holderCompany,
            String holderDocument,
            String reason,
            String deliveredBy,
            LocalDateTime deliveredAt,
            LocalDateTime dueAt,
            boolean overdue,
            LocalDateTime returnedAt,
            String receivedBy,
            ReturnCondition returnCondition,
            String notes
    ) {
    }

    /** Filtros de GET /assets */
    public record AssetFilter(
            @Parameter(description = "LLAVES o EPIS") AssetCategory.Group group,
            @Parameter(description = "Una o varias categorías") List<AssetCategory> category,
            @Parameter(description = "Uno o varios estados") List<AssetStatus> status,
            StoreZone zone,
            @Parameter(description = "Busca en código, nombre, nº de serie y ubicación") String q,
            @Parameter(description = "Solo los que requieren atención: no aptos, caducados, revisión vencida o préstamo con retraso")
            Boolean attention
    ) {
    }

    /** Filtros de GET /asset-loans */
    public record LoanFilter(
            AssetCategory.Group group,
            Long assetId,
            @Parameter(description = "true: solo los que están fuera; false: solo devueltos") Boolean open,
            @Parameter(description = "Solo préstamos abiertos que han pasado la hora de devolución") Boolean overdue,
            @Parameter(description = "Busca en la persona, la empresa, el documento y el código o nombre del material") String q,
            @Parameter(description = "Entregados desde este día (incluido)")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Entregados hasta este día (incluido)")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
