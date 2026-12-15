package com.manuel.vigicontrol.desktop;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * En la versión de escritorio el propio Spring Boot sirve el frontend compilado
 * (classpath:/static), así no hace falta nginx.
 * <p>
 * Las rutas de la interfaz están en castellano (/incidencias, /turnos...) y las de la API
 * en inglés (/incidents, /shifts...), así que no se pisan.
 */
@Configuration
@Profile("desktop")
public class DesktopWebConfig {

    /** Tiene que coincidir con las rutas de frontend/src/App.tsx */
    static final String[] SPA_ROUTES = {
            "/", "/login", "/incidencias", "/incidencias/{id}", "/intervenciones",
            "/mis-turnos", "/turnos", "/usuarios", "/404",
            "/relevo", "/llaves", "/epis", "/visitas", "/objetos-perdidos", "/rondas",
            "/contra-incendios", "/hurtos", "/mantenimiento", "/trabajadores", "/denuncias"
    };

    /**
     * Ficheros compilados de la interfaz. Van en /ui/ y no en /assets/ (lo normal en Vite)
     * porque /assets es la API de llaves y EPIs (ver vite.config.ts).
     */
    private static final String[] PUBLIC_FILES = {"/index.html", "/ui/**", "/shield.svg", "/favicon.ico"};

    /** Se evalúa antes que la cadena de seguridad de la API: los ficheros de la interfaz son públicos. */
    @Bean
    @Order(0)
    SecurityFilterChain frontendFilterChain(HttpSecurity http) throws Exception {
        String[] all = new String[SPA_ROUTES.length + PUBLIC_FILES.length];
        System.arraycopy(SPA_ROUTES, 0, all, 0, SPA_ROUTES.length);
        System.arraycopy(PUBLIC_FILES, 0, all, SPA_ROUTES.length, PUBLIC_FILES.length);

        return http
                .securityMatcher(all)
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    /** Al recargar /incidencias/5 el navegador pide esa ruta: se devuelve la SPA y React Router hace el resto. */
    @Controller
    @Profile("desktop")
    static class SpaController {
        @GetMapping({"/", "/login", "/incidencias", "/incidencias/{id}", "/intervenciones",
                "/mis-turnos", "/turnos", "/usuarios", "/404",
                "/relevo", "/llaves", "/epis", "/visitas", "/objetos-perdidos", "/rondas",
                "/contra-incendios", "/hurtos", "/mantenimiento", "/trabajadores", "/denuncias"})
        String index() {
            return "forward:/index.html";
        }
    }
}
