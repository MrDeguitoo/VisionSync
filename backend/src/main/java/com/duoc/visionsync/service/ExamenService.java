package com.duoc.visionsync.service;

import com.duoc.visionsync.model.dto.ExamenDto;
import com.duoc.visionsync.model.entity.Examen;
import com.duoc.visionsync.model.entity.Paciente;
import com.duoc.visionsync.model.entity.TipoInforme;
import com.duoc.visionsync.model.enums.EstadoExamen;
import com.duoc.visionsync.repository.ExamenRepository;
import com.duoc.visionsync.repository.PacienteRepository;
import com.duoc.visionsync.repository.TipoInformeRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ExamenService {

    private final ExamenRepository examenRepository;
    private final PacienteRepository pacienteRepository;
    private final TipoInformeRepository tipoInformeRepository;

    @Transactional(readOnly = true)
    public List<ExamenDto.Response> listar(String texto, String tipo, String estado, String actualizadoDesde, Authentication auth, HttpServletRequest request) {
        Long pacienteId = getPacienteIdFromAuth(request);
        String rol = auth != null ? auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "") : null;

        EstadoExamen estadoEnum = estado != null ? EstadoExamen.valueOf(estado) : null;

        List<Examen> examenes;
        if (actualizadoDesde != null) {
            LocalDateTime desde = LocalDateTime.parse(actualizadoDesde);
            examenes = examenRepository.findActualizadosDesde(desde);
            // Filtrar por paciente si es PACIENTE
            if ("PACIENTE".equals(rol) && pacienteId != null) {
                examenes = examenes.stream()
                        .filter(e -> e.getPaciente().getId().equals(pacienteId))
                        .toList();
            }
        } else if ("PACIENTE".equals(rol) && pacienteId != null) {
            examenes = examenRepository.findByPacienteIdOrderByFechaHoraDesc(pacienteId);
        } else {
            examenes = examenRepository.findWithFilters(texto, tipo, estadoEnum);
        }

        return examenes.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ExamenDto.Response> buscarPorId(Long id, Authentication auth, HttpServletRequest request) {
        return examenRepository.findByIdWithPaciente(id)
                .map(e -> {
                    checkPacienteAccess(e, auth, request);
                    return toResponse(e);
                });
    }

    @Transactional(readOnly = true)
    public List<ExamenDto.Response> historialPaciente(Long pacienteId, Authentication auth, HttpServletRequest request) {
        checkPacienteAccess(pacienteId, auth, request);
        return examenRepository.findByPacienteIdOrderByFechaHoraDesc(pacienteId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ExamenDto.Response crear(ExamenDto.Request request) {
        Paciente paciente = pacienteRepository.findById(request.getPacienteId())
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado: " + request.getPacienteId()));

        TipoInforme tipoInforme = null;
        if (request.getTipoInformeId() != null) {
            tipoInforme = tipoInformeRepository.findById(request.getTipoInformeId())
                    .orElseThrow(() -> new IllegalArgumentException("Tipo de informe no encontrado: " + request.getTipoInformeId()));
        }

        Examen examen = Examen.builder()
                .paciente(paciente)
                .tipo(request.getTipo())
                .tipoInforme(tipoInforme)
                .ojo(request.getOjo() != null ? com.duoc.visionsync.model.enums.Ojo.valueOf(request.getOjo()) : null)
                .profesional(request.getProfesional())
                .sucursal(request.getSucursal())
                .fechaHora(request.getFechaHora() != null ? request.getFechaHora() : LocalDateTime.now())
                .estado(EstadoExamen.PENDIENTE)
                .observaciones(request.getObservaciones() != null ? request.getObservaciones() : "")
                .datosInforme(request.getDatosInforme())
                .resultadoResumen(request.getResultadoResumen())
                .build();

        return toResponse(examenRepository.save(examen));
    }

    @Transactional
    public ExamenDto.Response actualizar(Long id, ExamenDto.Request request, Authentication auth) {
        Examen examen = examenRepository.findByIdWithPaciente(id)
                .orElseThrow(() -> new IllegalArgumentException("Examen no encontrado: " + id));

        String rol = auth != null ? auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "") : null;
        String email = auth != null ? auth.getName() : null;

        EstadoExamen estadoAnterior = examen.getEstado();

        if ("TECNOLOGO".equals(rol)) {
            // Tecnólogo puede editar todo
            if (request.getPacienteId() != null) {
                Paciente paciente = pacienteRepository.findById(request.getPacienteId())
                        .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado: " + request.getPacienteId()));
                examen.setPaciente(paciente);
            }
            if (request.getTipo() != null) examen.setTipo(request.getTipo());
            if (request.getTipoInformeId() != null) {
                TipoInforme tipoInforme = tipoInformeRepository.findById(request.getTipoInformeId())
                        .orElseThrow(() -> new IllegalArgumentException("Tipo de informe no encontrado: " + request.getTipoInformeId()));
                examen.setTipoInforme(tipoInforme);
            }
            if (request.getOjo() != null) examen.setOjo(com.duoc.visionsync.model.enums.Ojo.valueOf(request.getOjo()));
            if (request.getProfesional() != null) examen.setProfesional(request.getProfesional());
            if (request.getSucursal() != null) examen.setSucursal(request.getSucursal());
            if (request.getFechaHora() != null) examen.setFechaHora(request.getFechaHora());
        }

        // Médico y Tecnólogo pueden cambiar estado y observaciones
        if (request.getEstado() != null) examen.setEstado(EstadoExamen.valueOf(request.getEstado()));
        if (request.getObservaciones() != null) examen.setObservaciones(request.getObservaciones());

        // Nuevos campos para Médico y Tecnólogo
        if (request.getDatosInforme() != null) examen.setDatosInforme(request.getDatosInforme());
        if (request.getResultadoResumen() != null) examen.setResultadoResumen(request.getResultadoResumen());

        // Si cambia el estado, registrar actualizadoPor
        if (!estadoAnterior.equals(examen.getEstado()) && email != null) {
            examen.setActualizadoPor(email);
        }

        return toResponse(examenRepository.save(examen));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!examenRepository.existsById(id)) {
            throw new IllegalArgumentException("Examen no encontrado: " + id);
        }
        examenRepository.deleteById(id);
    }

    @Transactional
    public ExamenDto.Response vincularDocumento(Long examenId, Long documentoId) {
        Examen examen = examenRepository.findByIdWithPaciente(examenId)
                .orElseThrow(() -> new IllegalArgumentException("Examen no encontrado: " + examenId));
        examen.setDocumentoId(documentoId);
        return toResponse(examenRepository.save(examen));
    }

    private ExamenDto.Response toResponse(Examen e) {
        ExamenDto.TipoInformeResumen tipoInformeResumen = null;
        if (e.getTipoInforme() != null) {
            tipoInformeResumen = ExamenDto.TipoInformeResumen.builder()
                    .id(e.getTipoInforme().getId())
                    .nombre(e.getTipoInforme().getNombre())
                    .build();
        }

        return ExamenDto.Response.builder()
                .id(e.getId())
                .pacienteId(e.getPaciente().getId())
                .pacienteNombre(e.getPaciente().getNombre())
                .pacienteRut(e.getPaciente().getRut())
                .tipo(e.getTipo())
                .tipoInforme(tipoInformeResumen)
                .ojo(e.getOjo() != null ? e.getOjo().name() : null)
                .profesional(e.getProfesional())
                .sucursal(e.getSucursal())
                .fechaHora(e.getFechaHora())
                .estado(e.getEstado().name())
                .observaciones(e.getObservaciones())
                .datosInforme(e.getDatosInforme())
                .resultadoResumen(e.getResultadoResumen())
                .documentoId(e.getDocumentoId())
                .actualizadoEn(e.getActualizadoEn())
                .actualizadoPor(e.getActualizadoPor())
                .build();
    }

    private Long getPacienteIdFromAuth(HttpServletRequest request) {
        if (request == null) return null;
        return (Long) request.getAttribute("pacienteId");
    }

    private String getRolFromAuth(Authentication auth) {
        if (auth == null) return null;
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }

    private void checkPacienteAccess(Long targetPacienteId, Authentication auth, HttpServletRequest request) {
        String rol = getRolFromAuth(auth);
        Long authPacienteId = getPacienteIdFromAuth(request);

        if ("PACIENTE".equals(rol)) {
            if (authPacienteId == null || !authPacienteId.equals(targetPacienteId)) {
                throw new org.springframework.security.access.AccessDeniedException("No tiene permiso para acceder a este recurso");
            }
        }
    }

    private void checkPacienteAccess(Examen examen, Authentication auth, HttpServletRequest request) {
        checkPacienteAccess(examen.getPaciente().getId(), auth, request);
    }
}