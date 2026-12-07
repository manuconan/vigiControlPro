package com.manuel.vigicontrol.user.dto;

/**
 * Datos mínimos de un usuario para desplegables (p.ej. asignar un turno).
 */
public record UserSummaryDTO(Long id, String username, String role) {
}
