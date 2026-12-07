package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.theft.TheftEnums.AgeRange;
import com.manuel.vigicontrol.theft.TheftEnums.Method;
import com.manuel.vigicontrol.theft.TheftEnums.StoreSection;
import com.manuel.vigicontrol.theft.TheftEnums.SuspectSex;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class TheftDtos {

    private TheftDtos() {
    }

    public record TheftRequest(
            @NotNull(message = "Indica cuándo ocurrió")
            @PastOrPresent(message = "La fecha no puede ser futura") LocalDateTime occurredAt,
            @NotNull(message = "La zona es obligatoria") StoreZone zone,
            @NotBlank(message = "Indica los productos")
            @Size(max = 500, message = "Máximo 500 caracteres") String products,
            @NotNull(message = "Indica el valor recuperado (0 si nada)")
            @PositiveOrZero(message = "El valor no puede ser negativo")
            @Digits(integer = 8, fraction = 2, message = "Importe no válido") BigDecimal recoveredValue,
            @NotNull(message = "Indica el valor perdido (0 si nada)")
            @PositiveOrZero(message = "El valor no puede ser negativo")
            @Digits(integer = 8, fraction = 2, message = "Importe no válido") BigDecimal lostValue,
            boolean detained,
            boolean policeNotified,
            @Size(max = 50, message = "Máximo 50 caracteres") String complaintNumber,
            @Size(max = 500, message = "Máximo 500 caracteres") String suspectDescription,
            Long incidentId,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes,
            // Análisis (todos opcionales: null = no consta)
            StoreSection section,
            SuspectSex suspectSex,
            AgeRange suspectAge,
            @Min(value = 1, message = "Al menos 1 persona")
            @Max(value = 20, message = "Máximo 20 personas") Integer suspectsCount,
            Method method,
            boolean repeatOffender
    ) {
    }

    public record TheftResponse(
            Long id,
            LocalDateTime occurredAt,
            StoreZone zone,
            String products,
            BigDecimal recoveredValue,
            BigDecimal lostValue,
            boolean detained,
            boolean policeNotified,
            String complaintNumber,
            String suspectDescription,
            Long incidentId,
            String registeredBy,
            String notes,
            LocalDateTime createdAt,
            StoreSection section,
            SuspectSex suspectSex,
            AgeRange suspectAge,
            Integer suspectsCount,
            Method method,
            boolean repeatOffender
    ) {
    }

    // ------------------------------------------------------------------ Envoltorios encontrados

    public record PackagingFindRequest(
            @NotNull(message = "Indica cuándo se encontró")
            @PastOrPresent(message = "La fecha no puede ser futura") LocalDateTime foundAt,
            @NotNull(message = "La zona es obligatoria") StoreZone zone,
            @NotBlank(message = "Indica el sitio exacto")
            @Size(max = 150, message = "Máximo 150 caracteres") String location,
            @NotNull(message = "Indica la sección del producto") StoreSection section,
            @Size(max = 200, message = "Máximo 200 caracteres") String product,
            @NotNull(message = "Indica cuántos")
            @Min(value = 1, message = "Al menos 1")
            @Max(value = 999, message = "Máximo 999") Integer quantity,
            @PositiveOrZero(message = "El valor no puede ser negativo")
            @Digits(integer = 8, fraction = 2, message = "Importe no válido") BigDecimal estimatedValue,
            @Size(max = 500, message = "Máximo 500 caracteres") String notes
    ) {
    }

    public record PackagingFindResponse(
            Long id,
            LocalDateTime foundAt,
            StoreZone zone,
            String location,
            StoreSection section,
            String product,
            int quantity,
            BigDecimal estimatedValue,
            String registeredBy,
            String notes,
            LocalDateTime createdAt
    ) {
    }

    public record PackagingFindFilter(
            StoreZone zone,
            List<StoreSection> section,
            @Parameter(description = "Busca en producto, sitio y observaciones") String q,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }

    // ------------------------------------------------------------------ Análisis

    /** Un valor de un catálogo (sección, sexo, edad...) con su recuento; key null = no consta */
    public record Count(String key, long count) {
    }

    public record SectionTotal(StoreSection section, long thefts, BigDecimal theftValue, long finds, long findItems,
                               BigDecimal findValue) {
    }

    public record LocationTotal(StoreZone zone, String location, long finds, long items) {
    }

    public record TheftAnalysis(
            int days,
            long thefts,
            long finds,
            /** Hurtos y envoltorios por sección, de más a menos */
            List<SectionTotal> bySection,
            /** Zonas donde aparecen envoltorios */
            List<Count> findsByZone,
            /** Sitios concretos donde más aparecen (agrupando el texto sin mayúsculas ni espacios de más) */
            List<LocationTotal> topFindLocations,
            List<Count> bySex,
            List<Count> byAge,
            /** SOLO, PAREJA o GRUPO */
            List<Count> byGroup,
            List<Count> byMethod,
            /** Hurtos por hora del día (0-23, las 24) */
            List<Count> byHour,
            /** Hurtos por día de la semana (1 = lunes ... 7 = domingo, los 7) */
            List<Count> byWeekday,
            long repeatOffenders,
            /** Hurtos con algún dato de perfil rellenado (para saber cuánto pesa la muestra) */
            long withProfile
    ) {
    }

    public record ZoneTotal(StoreZone zone, long count, BigDecimal value) {
    }

    public record TheftStats(
            int days,
            long count,
            long detained,
            BigDecimal recoveredValue,
            BigDecimal lostValue,
            List<ZoneTotal> byZone
    ) {
    }

    public record TheftFilter(
            StoreZone zone,
            List<StoreSection> section,
            Boolean detained,
            Boolean policeNotified,
            @Parameter(description = "Busca en productos, descripción, nº de denuncia y observaciones") String q,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
