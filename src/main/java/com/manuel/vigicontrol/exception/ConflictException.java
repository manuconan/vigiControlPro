package com.manuel.vigicontrol.exception;

/**
 * La petición es válida pero choca con el estado actual de los datos
 * (usuario duplicado, transición de estado no permitida, solapamiento...).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
