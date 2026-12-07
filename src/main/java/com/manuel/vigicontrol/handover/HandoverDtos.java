package com.manuel.vigicontrol.handover;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class HandoverDtos {

    private HandoverDtos() {
    }

    public record NoteRequest(
            @NotBlank(message = "Escribe la novedad")
            @Size(max = 2000, message = "Máximo 2000 caracteres") String content,
            boolean important
    ) {
    }

    public record Reader(String username, LocalDateTime readAt) {
    }

    public record NoteResponse(
            Long id,
            String author,
            String content,
            boolean important,
            LocalDateTime createdAt,
            /** La ha escrito el usuario que consulta */
            boolean mine,
            /** El usuario que consulta ya la ha leído (las propias cuentan como leídas) */
            boolean readByMe,
            List<Reader> readers
    ) {
    }

    public record NoteFilter(
            @Parameter(description = "true: solo las que no he leído") Boolean unread,
            Boolean important,
            @Parameter(description = "Busca en el texto") String q,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
