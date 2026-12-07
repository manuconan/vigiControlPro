package com.manuel.vigicontrol.incident.repository;

import com.manuel.vigicontrol.incident.dto.IncidentFilter;
import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.manuel.vigicontrol.common.QueryUtils.*;

/**
 * Traduce IncidentFilter a una consulta JPA dinámica (Criteria API).
 * Solo se añaden las condiciones de los filtros que vienen informados.
 */
public final class IncidentSpecifications {

    private IncidentSpecifications() {
    }

    public static Specification<IncidentEntity> from(IncidentFilter f) {
        List<Specification<IncidentEntity>> specs = new ArrayList<>();

        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (notEmpty(f.priority())) {
            specs.add((root, query, cb) -> root.get("priority").in(f.priority()));
        }
        if (f.type() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("type"), f.type()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (hasText(f.reportedBy())) {
            specs.add((root, query, cb) -> cb.equal(root.get("user").get("username"), f.reportedBy().trim()));
        }
        if (hasText(f.q())) {
            specs.add((root, query, cb) ->
                    cb.like(cb.lower(root.get("description")), containsPattern(f.q()), '\\'));
        }
        if (f.from() != null) {
            specs.add((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("createdAt"), f.from().atStartOfDay()));
        }
        if (f.to() != null) {
            // "hasta el día X incluido" = antes de las 00:00 del día siguiente
            specs.add((root, query, cb) ->
                    cb.lessThan(root.get("createdAt"), f.to().plusDays(1).atStartOfDay()));
        }

        return Specification.allOf(specs);
    }
}
