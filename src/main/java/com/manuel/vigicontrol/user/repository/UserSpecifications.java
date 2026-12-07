package com.manuel.vigicontrol.user.repository;

import com.manuel.vigicontrol.user.dto.UserFilter;
import com.manuel.vigicontrol.user.entity.UserEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.manuel.vigicontrol.common.QueryUtils.containsPattern;
import static com.manuel.vigicontrol.common.QueryUtils.hasText;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<UserEntity> from(UserFilter f) {
        List<Specification<UserEntity>> specs = new ArrayList<>();

        if (f.role() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("role"), f.role()));
        }
        if (f.enabled() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("enabled"), f.enabled()));
        }
        if (hasText(f.q())) {
            specs.add((root, query, cb) ->
                    cb.like(cb.lower(root.get("username")), containsPattern(f.q()), '\\'));
        }

        return Specification.allOf(specs);
    }
}
