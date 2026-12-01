package com.duoc.visionsync.service;

import com.duoc.visionsync.model.dto.UsuarioDto;
import com.duoc.visionsync.model.entity.Usuario;
import com.duoc.visionsync.model.enums.Rol;
import com.duoc.visionsync.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Optional<UsuarioDto.MeResponse> getMe(Authentication auth) {
        String email = auth.getName();
        return usuarioRepository.findByEmail(email).map(this::toMeResponse);
    }

    @Transactional
    public UsuarioDto.MeResponse updateMe(Authentication auth, UsuarioDto.Request request) {
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (request.getNombre() != null) {
            usuario.setNombre(request.getNombre());
        }
        if (request.getEmail() != null && !request.getEmail().equals(usuario.getEmail())) {
            if (usuarioRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Email ya registrado");
            }
            usuario.setEmail(request.getEmail());
        }
        return toMeResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public void changePassword(Authentication auth, UsuarioDto.PasswordRequest request) {
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!passwordEncoder.matches(request.getActual(), usuario.getPasswordHash())) {
            throw new IllegalArgumentException("Contraseña actual incorrecta");
        }

        usuario.setPasswordHash(passwordEncoder.encode(request.getNueva()));
        usuarioRepository.save(usuario);
    }

    // ADMINISTRADOR endpoints
    @Transactional(readOnly = true)
    public List<UsuarioDto.Response> listar() {
        return usuarioRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<UsuarioDto.Response> buscarPorId(Long id) {
        return usuarioRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public UsuarioDto.Response crear(UsuarioDto.Request request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email ya registrado");
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .rol(request.getRol() != null ? request.getRol() : Rol.PACIENTE)
                .build();

        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioDto.Response actualizar(Long id, UsuarioDto.Request request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + id));

        if (request.getNombre() != null) {
            usuario.setNombre(request.getNombre());
        }
        if (request.getEmail() != null && !request.getEmail().equals(usuario.getEmail())) {
            if (usuarioRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Email ya registrado");
            }
            usuario.setEmail(request.getEmail());
        }
        if (request.getRol() != null) {
            usuario.setRol(request.getRol());
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new IllegalArgumentException("Usuario no encontrado: " + id);
        }
        usuarioRepository.deleteById(id);
    }

    private UsuarioDto.Response toResponse(Usuario u) {
        return UsuarioDto.Response.builder()
                .id(u.getId())
                .nombre(u.getNombre())
                .email(u.getEmail())
                .rol(u.getRol().name())
                .pacienteId(u.getPacienteId())
                .build();
    }

    private UsuarioDto.MeResponse toMeResponse(Usuario u) {
        return UsuarioDto.MeResponse.builder()
                .id(u.getId())
                .nombre(u.getNombre())
                .email(u.getEmail())
                .rol(u.getRol().name())
                .pacienteId(u.getPacienteId())
                .build();
    }
}