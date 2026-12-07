package com.manuel.vigicontrol.user.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum RoleName {
    ROLE_ADMIN,
    ROLE_SUPERVISOR,
    ROLE_VIGILANTE;

    /**
     * Acepta tanto "ROLE_ADMIN" como "ADMIN" (sin distinguir mayúsculas)
     * en el JSON de entrada. Un valor desconocido produce un 400.
     */
    @JsonCreator
    public static RoleName fromJson(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        if (!normalized.startsWith("ROLE_")) {
            normalized = "ROLE_" + normalized;
        }
        return RoleName.valueOf(normalized);
    }
}
