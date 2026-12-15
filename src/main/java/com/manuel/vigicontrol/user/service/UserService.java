package com.manuel.vigicontrol.user.service;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.intervention.repository.InterventionRepository;
import com.manuel.vigicontrol.shift.repository.ShiftRepository;
import com.manuel.vigicontrol.user.dto.UserRequestDTO;
import com.manuel.vigicontrol.user.dto.UserResponseDTO;
import com.manuel.vigicontrol.user.dto.UserSummaryDTO;
import com.manuel.vigicontrol.user.dto.UserUpdateDTO;
import com.manuel.vigicontrol.user.entity.UserEntity;
import com.manuel.vigicontrol.user.enums.RoleName;
import com.manuel.vigicontrol.user.mapper.UserMapper;
import com.manuel.vigicontrol.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.user.dto.UserFilter;
import com.manuel.vigicontrol.user.repository.UserSpecifications;
import org.springframework.data.domain.Pageable;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "username", "role", "enabled", "createdAt");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final CurrentUserProvider currentUserProvider;
    private final IncidentRepository incidentRepository;
    private final ShiftRepository shiftRepository;
    private final InterventionRepository interventionRepository;

    /**
     * Crea un usuario con el rol indicado (VIGILANTE si no se indica).
     */
    public UserResponseDTO createUser(UserRequestDTO request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("El nombre de usuario ya está en uso");
        }

        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(true);
        user.setRole(request.getRoleName() != null ? request.getRoleName() : RoleName.ROLE_VIGILANTE);
        user.setComplaintsAccess(Boolean.TRUE.equals(request.getComplaintsAccess()));
        user.setCreatedAt(LocalDateTime.now());

        userRepository.save(user);

        return userMapper.toUserResponseDTO(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(Long id) {
        return userMapper.toUserResponseDTO(findUser(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponseDTO> searchUsers(UserFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORTABLE_FIELDS);

        return PageResponse.of(
                userRepository.findAll(UserSpecifications.from(filter), pageable),
                userMapper::toUserResponseDTO
        );
    }

    /**
     * Usuarios activos a los que se puede asignar un turno (vigilantes y supervisores).
     */
    @Transactional(readOnly = true)
    public java.util.List<UserSummaryDTO> getAssignableUsers() {
        return userRepository
                .findByEnabledTrueAndRoleInOrderByUsernameAsc(java.util.List.of(RoleName.ROLE_VIGILANTE, RoleName.ROLE_SUPERVISOR))
                .stream()
                .map(u -> new UserSummaryDTO(u.getId(), u.getUsername(), u.getRole().name()))
                .toList();
    }

    /**
     * Actualiza solo los campos enviados. Un admin no puede quitarse
     * a sí mismo el rol ADMIN ni desactivarse (evita quedarse sin acceso).
     */
    public UserResponseDTO updateUser(Long id, UserUpdateDTO request) {
        UserEntity user = findUser(id);
        boolean isSelf = user.getId().equals(currentUserProvider.getCurrentUser().getId());

        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new ConflictException("El nombre de usuario ya está en uso");
            }
            user.setUsername(request.getUsername());
        }

        if (request.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getRoleName() != null && request.getRoleName() != user.getRole()) {
            if (isSelf) {
                throw new ConflictException("No puedes cambiar tu propio rol");
            }
            user.setRole(request.getRoleName());
        }

        if (request.getEnabled() != null && request.getEnabled() != user.isEnabled()) {
            if (isSelf && !request.getEnabled()) {
                throw new ConflictException("No puedes desactivar tu propia cuenta");
            }
            user.setEnabled(request.getEnabled());
        }

        if (request.getComplaintsAccess() != null) {
            user.setComplaintsAccess(request.getComplaintsAccess());
        }

        userRepository.save(user);

        return userMapper.toUserResponseDTO(user);
    }

    /**
     * Solo se pueden borrar usuarios sin histórico. Si tienen incidencias,
     * turnos o intervenciones, se deben desactivar (enabled=false) para
     * conservar la trazabilidad.
     */
    public void deleteUser(Long id) {
        UserEntity user = findUser(id);

        if (user.getId().equals(currentUserProvider.getCurrentUser().getId())) {
            throw new ConflictException("No puedes borrar tu propia cuenta");
        }

        if (incidentRepository.existsByUserId(id)
                || shiftRepository.existsByUserId(id)
                || interventionRepository.existsByUserId(id)) {
            throw new ConflictException(
                    "El usuario tiene incidencias, turnos o intervenciones asociadas. Desactívalo en lugar de borrarlo");
        }

        // También aparece en préstamos, visitas, rondas, relevos... (tablas de V4).
        // En lugar de comprobarlas una a una, se deja que la base de datos lo impida.
        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(
                    "El usuario tiene registros asociados (préstamos, visitas, rondas...). Desactívalo en lugar de borrarlo");
        }
    }

    private UserEntity findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }
}
