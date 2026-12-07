package com.manuel.vigicontrol.common;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Respuesta paginada estable para el frontend (no expone la clase interna Page de Spring).
 *
 * @param content       elementos de la página actual
 * @param page          número de página (empieza en 0)
 * @param size          tamaño de página solicitado
 * @param totalElements total de elementos que cumplen los filtros
 * @param totalPages    total de páginas
 * @param first         ¿es la primera página?
 * @param last          ¿es la última página?
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
