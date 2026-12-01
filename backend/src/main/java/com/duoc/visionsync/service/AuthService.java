package com.duoc.visionsync.service;

import com.duoc.visionsync.model.dto.AuthDtos;
import com.duoc.visionsync.model.entity.Paciente;
import com.duoc.visionsync.model.entity.Usuario;
import com.duoc.visionsync.model.enums.Rol;
import com.duoc.visionsync.repository.PacienteRepository;
import com.duoc.visionsync.repository.UsuarioRepository;
import com.duoc.visionsync.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Usuario no encontrado"));

        String token = jwtUtil.generateToken(
                usuario.getEmail(),
                usuario.getRol().name(),
                usuario.getNombre(),
                usuario.getPacienteId()
        );

        return AuthDtos.LoginResponse.builder()
                .token(token)
                .rol(usuario.getRol().name())
                .nombre(usuario.getNombre())
                .pacienteId(usuario.getPacienteId())
                .build();
    }

    @Transactional
    public AuthDtos.LoginResponse registro(AuthDtos.RegistroRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email ya registrado");
        }

        Paciente paciente = Paciente.builder()
                .rut(request.getRut())
                .nombre(request.getNombre())
                .fechaNacimiento(java.time.LocalDate.now()) // placeholder, se puede actualizar después
                .build();
        pacienteRepository.save(paciente);

        Usuario usuario = Usuario.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .nombre(request.getNombre())
                .rol(Rol.PACIENTE)
                .pacienteId(paciente.getId())
                .build();
        usuarioRepository.save(usuario);

        String token = jwtUtil.generateToken(
                usuario.getEmail(),
                usuario.getRol().name(),
                usuario.getNombre(),
                usuario.getPacienteId()
        );

        return AuthDtos.LoginResponse.builder()
                .token(token)
                .rol(usuario.getRol().name())
                .nombre(usuario.getNombre())
                .pacienteId(usuario.getPacienteId())
                .build();
    }

    @Transactional
    public AuthDtos.RecuperarResponse recuperar(AuthDtos.RecuperarRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        String codigo = String.format("%06d", new Random().nextInt(1_000_000));
        usuario.setResetCode(codigo);
        usuario.setResetCodeExpiry(LocalDateTime.now().plusMinutes(15));
        usuarioRepository.save(usuario);

        return new AuthDtos.RecuperarResponse(codigo, 15);
    }

    @Transactional
    public void restablecer(AuthDtos.RestablecerRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (usuario.getResetCode() == null || !usuario.getResetCode().equals(request.getCodigo())) {
            throw new IllegalArgumentException("Código inválido");
        }

        if (usuario.getResetCodeExpiry() == null || usuario.getResetCodeExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Código expirado");
        }

        usuario.setPasswordHash(passwordEncoder.encode(request.getNuevaPassword()));
        usuario.setResetCode(null);
        usuario.setResetCodeExpiry(null);
        usuarioRepository.save(usuario);
    }
}