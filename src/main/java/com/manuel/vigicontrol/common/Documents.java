package com.manuel.vigicontrol.common;

import java.util.Locale;

/** Documentos de identidad (DNI, NIE, pasaporte) */
public final class Documents {

    private Documents() {
    }

    /**
     * Forma única de guardar un documento: "75.248.392-m " -> "75248392M".
     * Así la búsqueda por DNI encuentra a la persona lo escriba como lo escriba.
     */
    public static String normalize(String document) {
        if (document == null) {
            return null;
        }
        return document.replaceAll("[\\s.\\-]", "").toUpperCase(Locale.ROOT);
    }
}
