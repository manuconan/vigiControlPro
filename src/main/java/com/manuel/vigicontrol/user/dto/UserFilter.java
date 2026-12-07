package com.manuel.vigicontrol.user.dto;

import com.manuel.vigicontrol.user.enums.RoleName;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * Filtros opcionales de GET /users.
 * Ejemplo: /users?role=ROLE_VIGILANTE&enabled=true&q=ana
 */
public record UserFilter(
        @Parameter(description = "Rol (ROLE_ADMIN, ROLE_SUPERVISOR, ROLE_VIGILANTE)") RoleName role,
        @Parameter(description = "Activo o desactivado") Boolean enabled,
        @Parameter(description = "Texto contenido en el nombre de usuario") String q
) {
}
