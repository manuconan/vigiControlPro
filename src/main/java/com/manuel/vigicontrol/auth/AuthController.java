package com.manuel.vigicontrol.auth;

import com.manuel.vigicontrol.user.dto.UserResponseDTO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
/**
 * No hay registro público: las cuentas las crea un ADMIN en /users.
 * En una aplicación de seguridad con datos personales, nadie debe poder
 * darse de alta a sí mismo.
 */
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Datos del usuario autenticado (para el frontend).
     */
    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<UserResponseDTO> me() {
        return ResponseEntity.ok(authService.me());
    }
}
