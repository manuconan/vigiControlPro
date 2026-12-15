package com.manuel.vigicontrol.visit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Tarea programada: cada hora cierra las visitas que se quedaron abiertas de días anteriores.
 * <p>
 * ¿Por qué cada hora y también al arrancar, y no una vez a las 5:00?
 * La versión de escritorio puede estar apagada a esa hora. Repetirlo no hace daño
 * (es idempotente: lo que ya está cerrado no se toca), así que se ejecuta a menudo.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.visits.auto-close.enabled", havingValue = "true", matchIfMissing = true)
public class VisitAutoCloseJob {

    private final VisitService visitService;

    /** Hora a la que empieza el "día de trabajo" (por defecto las 5:00) */
    @Value("${app.visits.auto-close.change-hour:5}")
    private int changeHour;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        run();
    }

    @Scheduled(cron = "${app.visits.auto-close.cron:0 5 * * * *}")
    public void run() {
        int closed = visitService.closeForgottenVisits(LocalDateTime.now(), changeHour);
        if (closed > 0) {
            log.warn("{} visita(s) de días anteriores sin salida registrada: cerradas automáticamente", closed);
        }
    }
}
