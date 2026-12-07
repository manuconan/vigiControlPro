package com.manuel.vigicontrol.shift.repository;

import com.manuel.vigicontrol.shift.dto.ShiftFilter;
import com.manuel.vigicontrol.shift.entity.ShiftEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.manuel.vigicontrol.common.QueryUtils.notEmpty;

public final class ShiftSpecifications {

    private ShiftSpecifications() {
    }

    public static Specification<ShiftEntity> from(ShiftFilter f) {
        List<Specification<ShiftEntity>> specs = new ArrayList<>();

        if (f.userId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("user").get("id"), f.userId()));
        }
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (f.from() != null) {
            specs.add((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("startTime"), f.from().atStartOfDay()));
        }
        if (f.to() != null) {
            specs.add((root, query, cb) ->
                    cb.lessThan(root.get("startTime"), f.to().plusDays(1).atStartOfDay()));
        }

        return Specification.allOf(specs);
    }
}
