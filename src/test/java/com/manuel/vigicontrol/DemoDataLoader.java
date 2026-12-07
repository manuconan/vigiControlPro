package com.manuel.vigicontrol;

import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.incident.enums.IncidentPriority;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.incident.enums.IncidentType;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.intervention.entity.InterventionEntity;
import com.manuel.vigicontrol.intervention.enums.InterventionStatus;
import com.manuel.vigicontrol.intervention.repository.InterventionRepository;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.shift.entity.ShiftEntity;
import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import com.manuel.vigicontrol.shift.repository.ShiftRepository;
import com.manuel.vigicontrol.user.entity.UserEntity;
import com.manuel.vigicontrol.user.enums.RoleName;
import com.manuel.vigicontrol.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * Datos de demostración. Solo se activa con el perfil "demo" (DevApplication),
 * nunca en producción ni en los tests.
 */
@Slf4j
@Component
@Profile("demo")
@Order(100)
@RequiredArgsConstructor
public class DemoDataLoader implements ApplicationRunner {

    private final UserRepository userRepository;
    private final IncidentRepository incidentRepository;
    private final InterventionRepository interventionRepository;
    private final ShiftRepository shiftRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    private static final String[][] INCIDENTS = {
            {"Hurto de herramienta eléctrica detectado en línea de cajas", "ROBO", "ALTA", "CAJAS"},
            {"Puerta de emergencia abierta sin autorización", "INTRUSION", "CRITICA", "SALIDA_EMERGENCIA"},
            {"Cliente se marea en el pasillo de pinturas", "EMERGENCIA_MEDICA", "ALTA", "PASILLO_VENTA"},
            {"Pintadas en la fachada del parking", "VANDALISMO", "MEDIA", "PARKING"},
            {"Discusión entre clientes por plaza de aparcamiento", "DISTURBIO_CLIENTE", "BAJA", "PARKING"},
            {"Cámara 12 sin señal", "FALLO_TECNICO", "MEDIA", "SALA_TECNICA"},
            {"Cartera encontrada en atención al cliente", "OBJETO_PERDIDO", "BAJA", "ATENCION_AL_CLIENTE"},
            {"Humo en la zona de carga", "INCENDIO", "CRITICA", "ZONA_CARGA_DESCARGA"},
            {"Operario se golpea con un palé", "ACCIDENTE_LABORAL", "ALTA", "ALMACEN"},
            {"Alarma antihurto salta sin motivo aparente", "FALLO_TECNICO", "BAJA", "ENTRADA_PRINCIPAL"},
            {"Intento de sustracción de plantas en jardinería", "ROBO", "MEDIA", "JARDINERIA_EXTERIOR"},
            {"Persona merodeando el muelle de carga fuera de horario", "INTRUSION", "ALTA", "ZONA_CARGA_DESCARGA"},
    };

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByUsername("supervisor")) {
            return;
        }

        UserEntity admin = userRepository.findByUsername("admin").orElseThrow();
        UserEntity supervisor = user("supervisor", "Supervisor123", RoleName.ROLE_SUPERVISOR);
        UserEntity v1 = user("vigilante1", "Vigilante123", RoleName.ROLE_VIGILANTE);
        UserEntity v2 = user("vigilante2", "Vigilante123", RoleName.ROLE_VIGILANTE);
        user("vigilante3", "Vigilante123", RoleName.ROLE_VIGILANTE).setEnabled(false);

        List<UserEntity> reporters = List.of(v1, v2, supervisor, admin);
        IncidentStatus[] statuses = IncidentStatus.values();
        Random random = new Random(7);

        for (int round = 0; round < 3; round++) {
            for (int i = 0; i < INCIDENTS.length; i++) {
                String[] data = INCIDENTS[i];
                IncidentEntity incident = new IncidentEntity();
                incident.setDescription(data[0]);
                incident.setType(IncidentType.valueOf(data[1]));
                incident.setPriority(IncidentPriority.valueOf(data[2]));
                incident.setZone(StoreZone.valueOf(data[3]));
                incident.setStatus(round == 0 ? statuses[i % 2] : statuses[(i + round) % statuses.length]);
                incident.setUser(reporters.get((i + round) % reporters.size()));
                incidentRepository.save(incident);

                if (incident.getStatus() != IncidentStatus.ABIERTA) {
                    InterventionEntity intervention = new InterventionEntity();
                    intervention.setIncident(incident);
                    intervention.setUser(i % 2 == 0 ? v1 : v2);
                    intervention.setType(i % 3 == 0 ? "RONDA" : "AVISO");
                    intervention.setDescription("Se acude a la zona y se revisa la situación");
                    intervention.setStatus(incident.getStatus() == IncidentStatus.EN_CURSO
                            ? InterventionStatus.EN_CURSO : InterventionStatus.FINALIZADA);
                    interventionRepository.save(intervention);
                }

                // Repartimos las fechas en los últimos 30 días
                int daysAgo = round * 10 + random.nextInt(10);
                jdbc.update("update incidents set created_at = ?, updated_at = ? where id = ?",
                        LocalDateTime.now().minusDays(daysAgo).minusHours(random.nextInt(12)),
                        LocalDateTime.now().minusDays(Math.max(0, daysAgo - 1)),
                        incident.getId());
            }
        }

        // Turnos: semana pasada, hoy y próxima semana
        LocalDate today = LocalDate.now();
        StoreZone[] zones = {StoreZone.ENTRADA_PRINCIPAL, StoreZone.CAJAS, StoreZone.PARKING, StoreZone.ALMACEN};
        for (int d = -7; d <= 7; d++) {
            LocalDate day = today.plusDays(d);
            shift(v1, day.atTime(6, 0), day.atTime(14, 0), "MAÑANA", zones[(d + 7) % 4], d);
            shift(v2, day.atTime(14, 0), day.atTime(22, 0), "TARDE", zones[(d + 8) % 4], d);
            if (d % 2 == 0) {
                shift(supervisor, day.atTime(9, 0), day.atTime(17, 0), "PARTIDO", StoreZone.OFICINA_SEGURIDAD, d);
            }
        }

        log.info("Datos de demo cargados: 5 usuarios, {} incidencias, {} turnos",
                incidentRepository.count(), shiftRepository.count());
    }

    private UserEntity user(String username, String password, RoleName role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now().minusDays(40));
        return userRepository.save(user);
    }

    private void shift(UserEntity user, LocalDateTime start, LocalDateTime end, String type, StoreZone zone, int dayOffset) {
        ShiftEntity shift = new ShiftEntity();
        shift.setUser(user);
        shift.setStartTime(start);
        shift.setEndTime(end);
        shift.setShiftType(type);
        shift.setZone(zone);
        shift.setStatus(dayOffset < 0 ? ShiftStatus.FINALIZADO : dayOffset == 0 ? ShiftStatus.EN_CURSO : ShiftStatus.PROGRAMADO);
        shiftRepository.save(shift);
    }
}
