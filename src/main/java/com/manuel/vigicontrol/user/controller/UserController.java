package com.manuel.vigicontrol.user.controller;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.user.dto.UserFilter;
import com.manuel.vigicontrol.user.dto.UserRequestDTO;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import com.manuel.vigicontrol.user.dto.UserResponseDTO;
import com.manuel.vigicontrol.user.dto.UserSummaryDTO;
import com.manuel.vigicontrol.user.dto.UserUpdateDTO;
import com.manuel.vigicontrol.user.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


/**
 * Gestión de usuarios (solo ADMIN).
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    /**
     * Ejemplo: /users?role=ROLE_VIGILANTE&enabled=true&q=ana&sort=username,asc
     */
    @GetMapping
    public ResponseEntity<PageResponse<UserResponseDTO>> findAll(
            @ParameterObject UserFilter filter,
            @ParameterObject @PageableDefault(sort = "username") Pageable pageable) {
        return ResponseEntity.ok(userService.searchUsers(filter, pageable));
    }

    /**
     * Desplegable para asignar turnos: también lo necesitan los supervisores.
     */
    @GetMapping("/assignable")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<java.util.List<UserSummaryDTO>> assignable() {
        return ResponseEntity.ok(userService.getAssignableUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping
    public ResponseEntity<UserResponseDTO> create(@Valid @RequestBody UserRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> update(@PathVariable Long id,
                                                  @Valid @RequestBody UserUpdateDTO request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
