package com.manuel.vigicontrol.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class UserResponseDTO {

    private Long id;

    private String username;

    private String role;

    private boolean enabled;

    private LocalDateTime createdAt;

    /** Permiso concedido expresamente por el ADMIN */
    private boolean complaintsAccess;

    /** Lo que puede hacer de verdad: permiso concedido o ser ADMIN (para el menú del frontend) */
    private boolean canAccessComplaints;
}
