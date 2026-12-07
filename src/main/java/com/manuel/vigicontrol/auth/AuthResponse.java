package com.manuel.vigicontrol.auth;

/**
 * Respuesta de login/registro. Incluye el rol para que el frontend
 * pueda mostrar el menú adecuado sin decodificar el token.
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        String username,
        String role
) {
}
