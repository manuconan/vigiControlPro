package com.manuel.vigicontrol.intervention.enums;

import java.util.Set;

/**
 * Ciclo de vida de una intervención:
 * ABIERTA -> EN_CURSO -> FINALIZADA (o CANCELADA). Los estados finales no cambian.
 */
public enum InterventionStatus {
    ABIERTA,
    EN_CURSO,
    FINALIZADA,
    CANCELADA;

    public Set<InterventionStatus> allowedNext() {
        return switch (this) {
            case ABIERTA -> Set.of(EN_CURSO, FINALIZADA, CANCELADA);
            case EN_CURSO -> Set.of(FINALIZADA, CANCELADA);
            case FINALIZADA, CANCELADA -> Set.of();
        };
    }

    public boolean canTransitionTo(InterventionStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isFinal() {
        return allowedNext().isEmpty();
    }
}
