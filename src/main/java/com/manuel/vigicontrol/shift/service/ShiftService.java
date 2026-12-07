package com.manuel.vigicontrol.shift.service;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.exception.BadRequestException;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.shift.dto.ShiftRequestDTO;
import com.manuel.vigicontrol.shift.dto.ShiftResponseDTO;
import com.manuel.vigicontrol.shift.entity.ShiftEntity;
import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import com.manuel.vigicontrol.shift.mapper.ShiftMapper;
import com.manuel.vigicontrol.shift.repository.ShiftRepository;
import com.manuel.vigicontrol.user.entity.UserEntity;
import com.manuel.vigicontrol.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.shift.dto.ShiftFilter;
import com.manuel.vigicontrol.shift.repository.ShiftSpecifications;
import org.springframework.data.domain.Pageable;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class ShiftService {

    private static final long NEW_SHIFT = -1L;
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "startTime", "endTime", "createdAt", "status", "zone");

    private final ShiftRepository shiftRepository;
    private final ShiftMapper shiftMapper;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    /**
     * Crea un turno PROGRAMADO asignado al usuario indicado en userId.
     */
    public ShiftResponseDTO createShift(ShiftRequestDTO request) {
        UserEntity assignee = findAssignableUser(request.getUserId());
        checkNoOverlap(assignee.getId(), request, NEW_SHIFT);

        ShiftEntity shift = shiftMapper.toEntity(request);
        shift.setUser(assignee);

        shiftRepository.save(shift);
        return shiftMapper.toShiftResponseDTO(shift);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShiftResponseDTO> searchShifts(ShiftFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORTABLE_FIELDS);
        QueryUtils.checkDateRange(filter.from(), filter.to());

        return PageResponse.of(
                shiftRepository.findAll(ShiftSpecifications.from(filter), pageable),
                shiftMapper::toShiftResponseDTO
        );
    }

    /** Turnos del usuario autenticado (el filtro userId se ignora) */
    @Transactional(readOnly = true)
    public PageResponse<ShiftResponseDTO> searchMyShifts(ShiftFilter filter, Pageable pageable) {
        Long userId = currentUserProvider.getCurrentUser().getId();
        return searchShifts(filter.forUser(userId), pageable);
    }

    @Transactional(readOnly = true)
    public ShiftResponseDTO getShiftById(Long id) {
        return shiftMapper.toShiftResponseDTO(findShift(id));
    }

    /**
     * Solo se pueden editar turnos que aún están PROGRAMADOS.
     */
    public ShiftResponseDTO updateShift(Long id, ShiftRequestDTO request) {
        ShiftEntity shift = findShift(id);

        if (shift.getStatus() != ShiftStatus.PROGRAMADO) {
            throw new ConflictException("Solo se pueden modificar turnos en estado PROGRAMADO");
        }

        UserEntity assignee = shift.getUser().getId().equals(request.getUserId())
                ? shift.getUser()
                : findAssignableUser(request.getUserId());
        checkNoOverlap(assignee.getId(), request, shift.getId());

        shift.setUser(assignee);
        shift.setStartTime(request.getStartTime());
        shift.setEndTime(request.getEndTime());
        shift.setShiftType(request.getShiftType());
        shift.setZone(request.getZone());

        shiftRepository.save(shift);
        return shiftMapper.toShiftResponseDTO(shift);
    }

    public ShiftResponseDTO updateStatus(Long id, ShiftStatus newStatus) {
        ShiftEntity shift = findShift(id);
        ShiftStatus current = shift.getStatus();

        if (current == newStatus) {
            return shiftMapper.toShiftResponseDTO(shift);
        }
        if (current != null && !current.canTransitionTo(newStatus)) {
            throw new ConflictException("No se puede pasar de " + current + " a " + newStatus
                    + ". Estados permitidos: " + current.allowedNext());
        }

        shift.setStatus(newStatus);
        shiftRepository.save(shift);
        return shiftMapper.toShiftResponseDTO(shift);
    }

    public void deleteShift(Long id) {
        shiftRepository.delete(findShift(id));
    }

    private void checkNoOverlap(Long userId, ShiftRequestDTO request, Long excludeId) {
        if (shiftRepository.existsOverlapping(userId, request.getStartTime(), request.getEndTime(),
                excludeId, ShiftStatus.CANCELADO)) {
            throw new ConflictException("El usuario ya tiene un turno que se solapa con ese horario");
        }
    }

    private UserEntity findAssignableUser(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuario asignado no encontrado"));
        if (!user.isEnabled()) {
            throw new BadRequestException("No se puede asignar un turno a un usuario desactivado");
        }
        return user;
    }

    private ShiftEntity findShift(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Turno no encontrado"));
    }
}
