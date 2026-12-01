package com.duoc.visionsync.controller;

import com.duoc.visionsync.model.dto.AuthDtos;
import com.duoc.visionsync.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Login de usuario", description = "Autentica al usuario y devuelve token JWT")
    public ResponseEntity<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/registro")
    @Operation(summary = "Registro de paciente", description = "Registra un nuevo paciente y devuelve token JWT")
    public ResponseEntity<AuthDtos.LoginResponse> registro(@Valid @RequestBody AuthDtos.RegistroRequest request) {
        return ResponseEntity.status(201).body(authService.registro(request));
    }

    @PostMapping("/recuperar")
    @Operation(summary = "Recuperar contraseña", description = "Genera código de 6 dígitos con expiración de 15 minutos")
    public ResponseEntity<AuthDtos.RecuperarResponse> recuperar(@Valid @RequestBody AuthDtos.RecuperarRequest request) {
        return ResponseEntity.ok(authService.recuperar(request));
    }

    @PostMapping("/restablecer")
    @Operation(summary = "Restablecer contraseña", description = "Valida código y actualiza la contraseña")
    public ResponseEntity<Void> restablecer(@Valid @RequestBody AuthDtos.RestablecerRequest request) {
        authService.restablecer(request);
        return ResponseEntity.ok().build();
    }
}