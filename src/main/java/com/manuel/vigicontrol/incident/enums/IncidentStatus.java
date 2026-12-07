package com.manuel.vigicontrol.incident.enums;

import java.util.Set;

/**
 * Ciclo de vida de una incidencia:
 * ABIERTA -> EN_CURSO -> RESUELTA -> CERRADA
 * (se permite reabrir una RESUELTA o CERRADA)
 */
public enum IncidentStatus {
    ABIERTA,
    EN_CURSO,
    RESUELTA,
    CERRADA;

    public Set<IncidentStatus> allowedNext() {
        return switch (this) {
            case ABIERTA -> Set.of(EN_CURSO, RESUELTA, CERRADA);
            case EN_CURSO -> Set.of(ABIERTA, RESUELTA);
            case RESUELTA -> Set.of(EN_CURSO, CERRADA);
            case CERRADA -> Set.of(ABIERTA);
        };
    }

    public boolean canTransitionTo(IncidentStatus next) {
        return allowedNext().contains(next);
    }
}
