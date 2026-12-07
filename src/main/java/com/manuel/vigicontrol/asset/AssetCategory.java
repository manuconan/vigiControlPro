package com.manuel.vigicontrol.asset;

import java.util.Arrays;
import java.util.List;

/**
 * Qué tipo de material se controla. Las llaves y los EPIs (equipos de protección
 * individual) comparten inventario y préstamos; los EPIs además tienen revisión y caducidad.
 */
public enum AssetCategory {
    LLAVE,
    ARNES,
    LINEA_VIDA,
    CASCO,
    OTRO_EPI;

    public boolean isKey() {
        return this == LLAVE;
    }

    /** Pestañas de la aplicación: "Llaves" y "Arneses y EPIs" */
    public enum Group {
        LLAVES,
        EPIS;

        public List<AssetCategory> categories() {
            return Arrays.stream(AssetCategory.values())
                    .filter(c -> c.isKey() == (this == LLAVES))
                    .toList();
        }
    }
}
