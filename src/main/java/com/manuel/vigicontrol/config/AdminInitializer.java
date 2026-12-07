package com.manuel.vigicontrol.config;

import com.manuel.vigicontrol.user.entity.UserEntity;
import com.manuel.vigicontrol.user.enums.RoleName;
import com.manuel.vigicontrol.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Crea el administrador inicial al arrancar si todavía no existe ningún ADMIN.
 * Credenciales: ADMIN_USERNAME / ADMIN_PASSWORD (o app.admin.* en local).
 */
@Slf4j
@Component
@Order(1) // antes que cualquier otro inicializador que necesite al admin
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(RoleName.ROLE_ADMIN)) {
            return;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No existe ningún ADMIN y ADMIN_PASSWORD no está configurado: no se crea el administrador inicial");
            return;
        }

        if (userRepository.existsByUsername(adminUsername)) {
            log.warn("No existe ningún ADMIN pero el usuario '{}' ya existe con otro rol: no se modifica", adminUsername);
            return;
        }

        UserEntity admin = new UserEntity();
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(RoleName.ROLE_ADMIN);
        admin.setEnabled(true);
        admin.setCreatedAt(LocalDateTime.now());
        userRepository.save(admin);

        log.info("Administrador inicial '{}' creado. Cambia su contraseña tras el primer acceso", adminUsername);
    }
}
