package com.manuel.vigicontrol.asset;

/**
 * PRESTADO solo lo pone el sistema al entregar y lo quita al recoger.
 * NO_APTO: dañado o pendiente de reparar/revisar. BAJA: ya no se usa (se conserva el historial).
 */
public enum AssetStatus {
    DISPONIBLE,
    PRESTADO,
    NO_APTO,
    BAJA
}
