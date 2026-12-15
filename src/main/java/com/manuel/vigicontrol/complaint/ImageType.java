package com.manuel.vigicontrol.complaint;

/**
 * Reconoce el tipo de imagen por sus primeros bytes ("números mágicos").
 * El nombre del fichero y el Content-Type los decide quien sube el fichero:
 * no sirven para saber lo que hay dentro de verdad.
 */
final class ImageType {

    private ImageType() {
    }

    /** @return "image/jpeg", "image/png", "image/webp" o null si no es ninguna */
    static String detect(byte[] d) {
        if (d == null || d.length < 12) {
            return null;
        }
        if ((d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
            return "image/png";
        }
        if (d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
