package com.manuel.vigicontrol.intervention.service;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.intervention.dto.InterventionRequestDTO;
import com.manuel.vigicontrol.intervention.dto.InterventionResponseDTO;
import com.manuel.vigicontrol.intervention.entity.InterventionEntity;
import com.manuel.vigicontrol.intervention.enums.InterventionStatus;
import com.manuel.vigicontrol.intervention.mapper.InterventionMapper;
import com.manuel.vigicontrol.intervention.repository.InterventionRepository;
import com.manuel.vigicontrol.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.intervention.dto.InterventionFilter;
import com.manuel.vigicontrol.intervention.repository.InterventionSpecifications;
import org.springframework.data.domain.Pageable;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class InterventionService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "createdAt", "updatedAt", "status");

    private final InterventionRepository interventionRepository;
    private final InterventionMapper interventionMapper;
    private final IncidentRepository incidentRepository;
    private final CurrentUserProvider currentUserProvider;

    /**
     * Cualquier rol puede registrar una intervención sobre una incidencia no cerrada.
     */
    public InterventionResponseDTO createIntervention(InterventionRequestDTO request) {
        IncidentEntity incident = findOpenIncident(request.getIncidentId());

        InterventionEntity intervention = interventionMapper.toEntity(request);
        intervention.setUser(currentUserProvider.getCurrentUser());
        intervention.setIncident(incident);

        interventionRepository.save(intervention);

        return interventionMapper.toInterventionResponseDTO(intervention);
    }

    @Transactional(readOnly = true)
    public PageResponse<InterventionResponseDTO> searchInterventions(InterventionFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORTABLE_FIELDS);
        QueryUtils.checkDateRange(filter.from(), filter.to());

        return PageResponse.of(
                interventionRepository.findAll(InterventionSpecifications.from(filter), pageable),
                interventionMapper::toInterventionResponseDTO
        );
    }

    @Transactional(readOnly = true)
    public InterventionResponseDTO getInterventionById(Long id) {
        return interventionMapper.toInterventionResponseDTO(findIntervention(id));
    }

    /**
     * La puede modificar su autor o un ADMIN/SUPERVISOR, mientras no esté finalizada/cancelada.
     */
    public InterventionResponseDTO updateIntervention(Long id, InterventionRequestDTO request) {
        InterventionEntity intervention = findIntervention(id);
        checkCanModify(intervention);

        if (intervention.getStatus().isFinal()) {
            throw new ConflictException("No se puede modificar una intervención " + intervention.getStatus());
        }

        intervention.setDescription(request.getDescription());
        intervention.setType(request.getType());

        if (!intervention.getIncident().getId().equals(request.getIncidentId())) {
            intervention.setIncident(findOpenIncident(request.getIncidentId()));
        }

        interventionRepository.save(intervention);

        return interventionMapper.toInterventionResponseDTO(intervention);
    }

    public InterventionResponseDTO updateStatus(Long id, InterventionStatus newStatus) {
        InterventionEntity intervention = findIntervention(id);
        checkCanModify(intervention);
        InterventionStatus current = intervention.getStatus();

        if (current == newStatus) {
            return interventionMapper.toInterventionResponseDTO(intervention);
        }
        if (!current.canTransitionTo(newStatus)) {
            throw new ConflictException("No se puede pasar de " + current + " a " + newStatus
                    + ". Estados permitidos: " + current.allowedNext());
        }

        intervention.setStatus(newStatus);
        interventionRepository.save(intervention);

        return interventionMapper.toInterventionResponseDTO(intervention);
    }

    public void deleteIntervention(Long id) {
        interventionRepository.delete(findIntervention(id));
    }

    private void checkCanModify(InterventionEntity intervention) {
        UserEntity current = currentUserProvider.getCurrentUser();
        boolean isAuthor = intervention.getUser().getId().equals(current.getId());

        if (!isAuthor && !currentUserProvider.isManager(current)) {
            throw new AccessDeniedException("Solo el autor o un supervisor pueden modificar esta intervención");
        }
    }

    private IncidentEntity findOpenIncident(Long incidentId) {
        IncidentEntity incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incidencia no encontrada"));

        if (incident.getStatus() == IncidentStatus.CERRADA) {
            throw new ConflictException("No se pueden registrar intervenciones en una incidencia cerrada");
        }
        return incident;
    }

    private InterventionEntity findIntervention(Long id) {
        return interventionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Intervención no encontrada"));
    }
}
