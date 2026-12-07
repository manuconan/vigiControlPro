package com.manuel.vigicontrol.shift.enums;

import java.util.Set;

/**
 * Ciclo de vida de un turno:
 * PROGRAMADO -> EN_CURSO -> FINALIZADO, o PROGRAMADO -> CANCELADO.
 */
public enum ShiftStatus {
    PROGRAMADO,
    EN_CURSO,
    FINALIZADO,
    CANCELADO;

    public Set<ShiftStatus> allowedNext() {
        return switch (this) {
            case PROGRAMADO -> Set.of(EN_CURSO, CANCELADO);
            case EN_CURSO -> Set.of(FINALIZADO);
            case FINALIZADO, CANCELADO -> Set.of();
        };
    }

    public boolean canTransitionTo(ShiftStatus next) {
        return allowedNext().contains(next);
    }
}
