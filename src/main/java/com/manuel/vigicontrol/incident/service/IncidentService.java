package com.manuel.vigicontrol.incident.service;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.incident.dto.IncidentFilter;
import com.manuel.vigicontrol.incident.repository.IncidentSpecifications;
import org.springframework.data.domain.Pageable;
import java.util.Set;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.incident.dto.IncidentRequestDTO;
import com.manuel.vigicontrol.incident.dto.IncidentResponseDTO;
import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.incident.mapper.IncidentMapper;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.intervention.repository.InterventionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
@RequiredArgsConstructor
public class IncidentService {

    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "createdAt", "updatedAt", "status", "type", "zone");

    private final IncidentRepository incidentRepository;
    private final InterventionRepository interventionRepository;
    private final IncidentMapper incidentMapper;
    private final CurrentUserProvider currentUserProvider;

    /**
     * Crea una incidencia en estado ABIERTA asociada al usuario autenticado.
     */
    public IncidentResponseDTO createIncident(IncidentRequestDTO request) {
        IncidentEntity incident = incidentMapper.toEntity(request);
        incident.setUser(currentUserProvider.getCurrentUser());

        incidentRepository.save(incident);

        return incidentMapper.toIncidentResponseDTO(incident);
    }

    /**
     * Búsqueda paginada con filtros opcionales.
     */
    @Transactional(readOnly = true)
    public PageResponse<IncidentResponseDTO> searchIncidents(IncidentFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORTABLE_FIELDS);
        QueryUtils.checkDateRange(filter.from(), filter.to());

        return PageResponse.of(
                incidentRepository.findAll(IncidentSpecifications.from(filter), pageable),
                incidentMapper::toIncidentResponseDTO
        );
    }

    @Transactional(readOnly = true)
    public IncidentResponseDTO getIncidentById(Long id) {
        return incidentMapper.toIncidentResponseDTO(findIncident(id));
    }

    public IncidentResponseDTO updateIncident(Long id, IncidentRequestDTO request) {
        IncidentEntity incident = findIncident(id);

        if (incident.getStatus() == IncidentStatus.CERRADA) {
            throw new ConflictException("No se puede modificar una incidencia cerrada. Reábrela primero");
        }

        incident.setDescription(request.getDescription());
        incident.setPriority(request.getPriority());
        incident.setType(request.getType());
        incident.setZone(request.getZone());

        incidentRepository.save(incident);

        return incidentMapper.toIncidentResponseDTO(incident);
    }

    /**
     * Las incidencias con intervenciones no se borran (se cierran) para no perder el histórico.
     */
    public void deleteIncident(Long id) {
        IncidentEntity incident = findIncident(id);

        if (interventionRepository.existsByIncidentId(id)) {
            throw new ConflictException("La incidencia tiene intervenciones asociadas. Ciérrala en lugar de borrarla");
        }

        incidentRepository.delete(incident);
    }

    public IncidentResponseDTO updateStatus(Long id, IncidentStatus newStatus) {
        IncidentEntity incident = findIncident(id);
        IncidentStatus current = incident.getStatus();

        if (current == newStatus) {
            return incidentMapper.toIncidentResponseDTO(incident);
        }
        if (!current.canTransitionTo(newStatus)) {
            throw new ConflictException("No se puede pasar de " + current + " a " + newStatus
                    + ". Estados permitidos: " + current.allowedNext());
        }

        incident.setStatus(newStatus);
        incidentRepository.save(incident);

        return incidentMapper.toIncidentResponseDTO(incident);
    }

    private IncidentEntity findIncident(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Incidencia no encontrada"));
    }
}
