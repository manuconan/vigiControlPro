package com.manuel.vigicontrol.intervention.repository;

import com.manuel.vigicontrol.intervention.dto.InterventionFilter;
import com.manuel.vigicontrol.intervention.entity.InterventionEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.manuel.vigicontrol.common.QueryUtils.*;

public final class InterventionSpecifications {

    private InterventionSpecifications() {
    }

    public static Specification<InterventionEntity> from(InterventionFilter f) {
        List<Specification<InterventionEntity>> specs = new ArrayList<>();

        if (f.incidentId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("incident").get("id"), f.incidentId()));
        }
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (hasText(f.username())) {
            specs.add((root, query, cb) -> cb.equal(root.get("user").get("username"), f.username().trim()));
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
            specs.add((root, query, cb) ->
                    cb.lessThan(root.get("createdAt"), f.to().plusDays(1).atStartOfDay()));
        }

        return Specification.allOf(specs);
    }
}
