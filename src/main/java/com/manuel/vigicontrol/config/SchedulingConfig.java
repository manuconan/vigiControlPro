package com.manuel.vigicontrol.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (@Scheduled), como el cierre automático de visitas */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
