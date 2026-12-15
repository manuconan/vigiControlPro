package com.manuel.vigicontrol.complaint;

import java.time.LocalDateTime;

/**
 * Datos de una foto sin los bytes (para listarlas).
 * Va en su propio fichero y no dentro de ComplaintDtos porque la consulta JPQL
 * "select new ..." necesita el nombre completo de la clase.
 */
public record ComplaintPhotoInfo(
        Long id,
        String contentType,
        int sizeBytes,
        String uploadedBy,
        LocalDateTime uploadedAt
) {
}
