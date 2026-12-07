package com.manuel.vigicontrol.common;

import com.manuel.vigicontrol.exception.BadRequestException;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Utilidades comunes para búsquedas paginadas con filtros.
 */
public final class QueryUtils {

    private QueryUtils() {
    }

    /**
     * Solo se permite ordenar por campos de una lista blanca:
     * evita errores 500 y que el cliente ordene por columnas internas.
     */
    public static void checkSort(Pageable pageable, Set<String> allowed) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowed.contains(order.getProperty())) {
                throw new BadRequestException("No se puede ordenar por '" + order.getProperty()
                        + "'. Campos permitidos: " + allowed);
            }
        }
    }

    public static void checkDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("La fecha 'from' no puede ser posterior a 'to'");
        }
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static boolean notEmpty(Collection<?> values) {
        return values != null && !values.isEmpty();
    }

    /** "  " -> null, " abc " -> "abc" (los campos opcionales vacíos se guardan como null) */
    public static String trimToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    /**
     * Búsqueda de texto "contiene" (sin distinguir mayúsculas) en varios campos a la vez.
     * Los campos pueden ser de una entidad relacionada: "asset.code".
     */
    public static <T> Specification<T> textSearch(String text, String... fields) {
        String pattern = containsPattern(text);
        return (root, query, cb) -> cb.or(Arrays.stream(fields)
                .map(field -> {
                    Path<?> path = root;
                    for (String part : field.split("\\.")) {
                        path = path.get(part);
                    }
                    return cb.like(cb.lower(path.as(String.class)), pattern, '\\');
                })
                .toArray(Predicate[]::new));
    }

    /** Fecha y hora entre dos días (ambos incluidos); cualquiera de los dos puede ser null */
    public static <T> List<Specification<T>> dayRange(String field, LocalDate from, LocalDate to) {
        List<Specification<T>> specs = new ArrayList<>();
        if (from != null) {
            specs.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get(field), from.atStartOfDay()));
        }
        if (to != null) {
            specs.add((root, query, cb) -> cb.lessThan(root.get(field), to.plusDays(1).atStartOfDay()));
        }
        return specs;
    }

    /**
     * Patrón para LIKE "contiene", en minúsculas y escapando los comodines % y _
     * que pudiera escribir el usuario. Usar con '\\' como carácter de escape.
     */
    public static String containsPattern(String text) {
        String escaped = text.trim().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
