package com.manuel.vigicontrol.common;

import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.user.entity.UserEntity;
import com.manuel.vigicontrol.user.enums.RoleName;
import com.manuel.vigicontrol.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Punto único para obtener el usuario autenticado
 * (antes se repetía SecurityContextHolder en cada servicio).
 */
@Component
@RequiredArgsConstructor
public class CurrentUserProvider {

    private final UserRepository userRepository;

    public UserEntity getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new NotFoundException("Usuario no autenticado");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    /** ADMIN o SUPERVISOR */
    public boolean isManager(UserEntity user) {
        return user.getRole() == RoleName.ROLE_ADMIN || user.getRole() == RoleName.ROLE_SUPERVISOR;
    }
}
