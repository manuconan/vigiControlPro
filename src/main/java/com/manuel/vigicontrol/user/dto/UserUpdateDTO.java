package com.manuel.vigicontrol.user.dto;

import com.manuel.vigicontrol.user.enums.RoleName;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Modificación de usuario: todos los campos son opcionales,
 * solo se cambia lo que se envía (ya no obliga a reenviar la contraseña).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    @Size(min = 3, max = 50, message = "El usuario debe tener entre 3 y 50 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El usuario solo puede contener letras, números, '.', '_' y '-'")
    private String username;

    @Size(min = 8, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres")
    private String password;

    private RoleName roleName;

    /** Acceso a los casos de denuncias (null = no se cambia / no) */
    private Boolean complaintsAccess;

    private Boolean enabled;
}
