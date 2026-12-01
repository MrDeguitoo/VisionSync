package com.duoc.visionsync.controller;

import com.duoc.visionsync.model.dto.UsuarioDto;
import com.duoc.visionsync.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/me")
    @Operation(summary = "Obtener perfil del usuario autenticado")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','TECNOLOGO','MEDICO','PACIENTE')")
    public ResponseEntity<UsuarioDto.MeResponse> getMe(Authentication auth) {
        return usuarioService.getMe(auth)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/me")
    @Operation(summary = "Actualizar perfil del usuario autenticado (nombre, email)")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','TECNOLOGO','MEDICO','PACIENTE')")
    public ResponseEntity<UsuarioDto.MeResponse> updateMe(Authentication auth, @Valid @RequestBody UsuarioDto.Request request) {
        return ResponseEntity.ok(usuarioService.updateMe(auth, request));
    }

    @PutMapping("/me/password")
    @Operation(summary = "Cambiar contraseña del usuario autenticado")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','TECNOLOGO','MEDICO','PACIENTE')")
    public ResponseEntity<Void> changePassword(Authentication auth, @Valid @RequestBody UsuarioDto.PasswordRequest request) {
        usuarioService.changePassword(auth, request);
        return ResponseEntity.noContent().build();
    }

    // ADMINISTRADOR endpoints
    @GetMapping
    @Operation(summary = "Listar todos los usuarios (solo ADMINISTRADOR)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<UsuarioDto.Response>> listar() {
        return ResponseEntity.ok(usuarioService.listar());
    }

    @PostMapping
    @Operation(summary = "Crear usuario (solo ADMINISTRADOR)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<UsuarioDto.Response> crear(@Valid @RequestBody UsuarioDto.Request request) {
        return ResponseEntity.status(201).body(usuarioService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar usuario (solo ADMINISTRADOR)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<UsuarioDto.Response> actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioDto.Request request) {
        return ResponseEntity.ok(usuarioService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar usuario (solo ADMINISTRADOR)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}