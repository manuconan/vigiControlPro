package com.manuel.vigicontrol.theft;

/**
 * Catálogos del análisis de hurtos.
 * <p>
 * El perfil del autor se limita a rasgos objetivos y útiles para la vigilancia
 * (sexo, edad aproximada, si actúa solo o en grupo, forma de actuar, reincidencia).
 * A propósito NO se recoge nacionalidad, origen ni rasgos étnicos: son datos
 * especialmente protegidos (RGPD art. 9, Ley 15/2022) y perfilar por ellos es discriminatorio.
 */
public final class TheftEnums {

    private TheftEnums() {
    }

    /** Sección de la tienda a la que pertenece el producto */
    public enum StoreSection {
        MATERIALES, MADERA, ELECTRICIDAD, ILUMINACION, HERRAMIENTAS, FERRETERIA, FONTANERIA, BANO, COCINA,
        CERAMICA, SUELOS, PINTURA, DECORACION, JARDIN, CLIMATIZACION, ORDENACION, OTRA
    }

    public enum SuspectSex {
        HOMBRE, MUJER
    }

    public enum AgeRange {
        MENOR, DE_18_A_25, DE_26_A_35, DE_36_A_45, DE_46_A_60, MAS_DE_60
    }

    /** Forma de actuar */
    public enum Method {
        OCULTA_EN_ROPA, BOLSO_MOCHILA, ARRANCA_BLISTER, CAMBIA_ETIQUETA, DENTRO_DE_OTRO_PRODUCTO,
        SALE_SIN_PAGAR, CARRO_LLENO, CAJA_AUTOCOBRO, OTRO
    }
}
