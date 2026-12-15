package com.manuel.vigicontrol.complaint;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Quién puede entrar en los casos de denuncias: el ADMIN y los usuarios a los que
 * el ADMIN les ha dado el permiso (users.complaints_access).
 * <p>
 * Se usa en los controladores con {@code @PreAuthorize("@complaintAccess.allowed()")}.
 * El permiso se lee de la base de datos en cada petición (no del token): si el ADMIN
 * se lo quita a alguien, deja de tener acceso al momento, sin esperar a que caduque su sesión.
 */
@Component("complaintAccess")
@RequiredArgsConstructor
public class ComplaintAccess {

    private final CurrentUserProvider currentUserProvider;

    public boolean allowed() {
        return currentUserProvider.getCurrentUser().canAccessComplaints();
    }
}
