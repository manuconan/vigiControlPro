package com.manuel.vigicontrol.lostitem;

import com.manuel.vigicontrol.lostitem.LostItemEntity.Category;
import com.manuel.vigicontrol.lostitem.LostItemEntity.Status;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class LostItemDtos {

    private LostItemDtos() {
    }

    public record LostItemRequest(
            @NotBlank(message = "Describe el objeto")
            @Size(max = 500, message = "La descripción no puede superar los 500 caracteres") String description,
            @NotNull(message = "La categoría es obligatoria") Category category,
            @NotNull(message = "Indica cuándo se encontró")
            @PastOrPresent(message = "La fecha del hallazgo no puede ser futura") LocalDateTime foundAt,
            @NotNull(message = "Indica dónde se encontró") StoreZone foundZone,
            @Size(max = 100, message = "Máximo 100 caracteres") String foundBy,
            @Size(max = 100, message = "Máximo 100 caracteres") String storageLocation
    ) {
    }

    /** Cerrar la custodia: entregar al dueño, enviar al ayuntamiento o desechar */
    public record ResolveRequest(
            @NotNull(message = "Indica qué se ha hecho con el objeto") Status status,
            @Size(max = 100, message = "Máximo 100 caracteres") String ownerName,
            @Size(max = 30, message = "Máximo 30 caracteres") String ownerDocument,
            @Size(max = 30, message = "Máximo 30 caracteres") String ownerPhone,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record LostItemResponse(
            Long id,
            String description,
            Category category,
            LocalDateTime foundAt,
            StoreZone foundZone,
            String foundBy,
            String storageLocation,
            Status status,
            String registeredBy,
            long daysInCustody,
            /** Lleva más de {@link LostItemService#CUSTODY_ALERT_DAYS} días guardado */
            boolean longInCustody,
            LocalDateTime resolvedAt,
            String resolvedBy,
            String ownerName,
            String ownerDocument,
            String ownerPhone,
            String resolutionNotes,
            LocalDateTime createdAt
    ) {
    }

    public record LostItemFilter(
            List<Status> status,
            Category category,
            StoreZone zone,
            @Parameter(description = "Busca en la descripción, quién lo encontró, el dueño y su documento") String q,
            @Parameter(description = "Solo los que llevan demasiado tiempo en custodia") Boolean longInCustody,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
