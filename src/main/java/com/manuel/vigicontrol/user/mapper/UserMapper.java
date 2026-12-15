package com.manuel.vigicontrol.user.mapper;

import com.manuel.vigicontrol.user.dto.UserResponseDTO;
import com.manuel.vigicontrol.user.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponseDTO toUserResponseDTO(UserEntity user) {
        return new UserResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                user.isEnabled(),
                user.getCreatedAt(),
                user.isComplaintsAccess(),
                user.canAccessComplaints()
        );
    }
}
