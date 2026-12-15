package com.manuel.vigicontrol.user.entity;

import com.manuel.vigicontrol.user.enums.RoleName;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RoleName role;

    @Column(nullable = false)
    private boolean enabled;

    private LocalDateTime createdAt;

    /** Puede ver y registrar casos de denuncias (el ADMIN siempre puede) */
    @Column(nullable = false)
    private boolean complaintsAccess;

    public boolean canAccessComplaints() {
        return enabled && (role == RoleName.ROLE_ADMIN || complaintsAccess);
    }
}
