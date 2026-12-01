package com.duoc.visionsync.service;

import com.duoc.visionsync.model.dto.ExamenDto;
import com.duoc.visionsync.model.entity.Examen;
import com.duoc.visionsync.model.entity.Paciente;
import com.duoc.visionsync.model.enums.EstadoExamen;
import com.duoc.visionsync.model.enums.Ojo;
import com.duoc.visionsync.repository.ExamenRepository;
import com.duoc.visionsync.repository.PacienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamenServiceTest {

    @Mock
    private ExamenRepository examenRepository;

    @Mock
    private PacienteRepository pacienteRepository;

    @InjectMocks
    private ExamenService examenService;

    private Paciente paciente1;
    private Paciente paciente2;
    private Examen examenPaciente1;
    private Examen examenPaciente2;
    private Authentication authPaciente;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        paciente1 = Paciente.builder()
                .id(1L)
                .rut("11111111-1")
                .nombre("Paciente Uno")
                .fechaNacimiento(java.time.LocalDate.of(1980, 5, 15))
                .build();

        paciente2 = Paciente.builder()
                .id(2L)
                .rut("22222222-2")
                .nombre("Paciente Dos")
                .fechaNacimiento(java.time.LocalDate.of(1990, 8, 22))
                .build();

        examenPaciente1 = Examen.builder()
                .id(10L)
                .paciente(paciente1)
                .tipo("Agudeza Visual")
                .ojo(Ojo.AO)
                .profesional("Dr. Test")
                .sucursal("Sucursal Centro")
                .fechaHora(LocalDateTime.now())
                .estado(EstadoExamen.AUTORIZADO)
                .observaciones("OK")
                .build();

        examenPaciente2 = Examen.builder()
                .id(20L)
                .paciente(paciente2)
                .tipo("Tonometría")
                .ojo(Ojo.OD)
                .profesional("Dra. Test")
                .sucursal("Sucursal Norte")
                .fechaHora(LocalDateTime.now())
                .estado(EstadoExamen.AUTORIZADO)
                .observaciones("OK")
                .build();

        // Autenticación como PACIENTE con pacienteId = 1
        authPaciente = new UsernamePasswordAuthenticationToken(
                "paciente@visionsync.test",
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_PACIENTE"))
        );

        // Request compartido con pacienteId = 1
        request = new MockHttpServletRequest();
        request.setAttribute("pacienteId", 1L);
    }

    @Test
    void pacienteRecibe403AlPedirExamenDeOtroPaciente() {
        // Arrange
        when(examenRepository.findByIdWithPaciente(20L)).thenReturn(Optional.of(examenPaciente2));

        // Act & Assert
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> {
            examenService.buscarPorId(20L, authPaciente, request);
        });

        assertEquals("No tiene permiso para acceder a este recurso", ex.getMessage());
        verify(examenRepository).findByIdWithPaciente(20L);
    }

    @Test
    void pacienteObtieneSuExamen() {
        // Arrange
        when(examenRepository.findByIdWithPaciente(10L)).thenReturn(Optional.of(examenPaciente1));

        // Act
        Optional<ExamenDto.Response> resultado = examenService.buscarPorId(10L, authPaciente, request);

        // Assert
        assertTrue(resultado.isPresent());
        assertEquals(10L, resultado.get().getId());
        assertEquals(1L, resultado.get().getPacienteId());
        assertEquals("Agudeza Visual", resultado.get().getTipo());
        verify(examenRepository).findByIdWithPaciente(10L);
    }

    @Test
    void pacienteVeSoloSusExamenesEnListar() {
        // Arrange
        when(examenRepository.findByPacienteIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(examenPaciente1));

        // Act
        List<ExamenDto.Response> resultado = examenService.listar(null, null, null, null, authPaciente, request);

        // Assert
        assertEquals(1, resultado.size());
        assertEquals(10L, resultado.get(0).getId());
        assertEquals(1L, resultado.get(0).getPacienteId());
        verify(examenRepository).findByPacienteIdOrderByFechaHoraDesc(1L);
    }

    @Test
    void tecnologoVeTodosLosExamenesEnListar() {
        // Arrange
        Authentication authTecnologo = new UsernamePasswordAuthenticationToken(
                "tecnologo@visionsync.test",
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_TECNOLOGO"))
        );
        when(examenRepository.findWithFilters(null, null, null)).thenReturn(List.of(examenPaciente1, examenPaciente2));

        // Act
        List<ExamenDto.Response> resultado = examenService.listar(null, null, null, null, authTecnologo, request);

        // Assert
        assertEquals(2, resultado.size());
        verify(examenRepository).findWithFilters(null, null, null);
    }

    @Test
    void historialPacienteAccesoDenegadoParaOtroPaciente() {
        // Arrange
        when(examenRepository.findByPacienteIdOrderByFechaHoraDesc(2L)).thenReturn(List.of(examenPaciente2));

        // Act & Assert
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> {
            examenService.historialPaciente(2L, authPaciente, request);
        });

        assertEquals("No tiene permiso para acceder a este recurso", ex.getMessage());
    }

    @Test
    void historialPacienteAccesoPermitidoParaSuPaciente() {
        // Arrange
        when(examenRepository.findByPacienteIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(examenPaciente1));

        // Act
        List<ExamenDto.Response> resultado = examenService.historialPaciente(1L, authPaciente, request);

        // Assert
        assertEquals(1, resultado.size());
        assertEquals(10L, resultado.get(0).getId());
    }
}