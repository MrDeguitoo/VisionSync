package com.duoc.visionsync.service;

import com.duoc.visionsync.model.dto.TipoInformeDto;
import com.duoc.visionsync.model.entity.TipoInforme;
import com.duoc.visionsync.repository.TipoInformeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TipoInformeService {

    private final TipoInformeRepository tipoInformeRepository;

    @Transactional(readOnly = true)
    public List<TipoInformeDto.Response> listar() {
        return tipoInformeRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TipoInformeDto.Response> buscarPorId(Long id) {
        return tipoInformeRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public TipoInformeDto.Response crear(TipoInformeDto.Request request) {
        if (tipoInformeRepository.existsByNombre(request.getNombre())) {
            throw new IllegalArgumentException("Ya existe un tipo de informe con ese nombre");
        }
        TipoInforme tipo = TipoInforme.builder()
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .build();
        return toResponse(tipoInformeRepository.save(tipo));
    }

    @Transactional
    public TipoInformeDto.Response actualizar(Long id, TipoInformeDto.Request request) {
        TipoInforme tipo = tipoInformeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tipo de informe no encontrado: " + id));

        if (tipoInformeRepository.existsByNombre(request.getNombre())) {
            Optional<TipoInforme> existing = tipoInformeRepository.findByNombre(request.getNombre());
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                throw new IllegalArgumentException("Ya existe un tipo de informe con ese nombre");
            }
        }

        tipo.setNombre(request.getNombre());
        tipo.setDescripcion(request.getDescripcion());
        return toResponse(tipoInformeRepository.save(tipo));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!tipoInformeRepository.existsById(id)) {
            throw new IllegalArgumentException("Tipo de informe no encontrado: " + id);
        }
        tipoInformeRepository.deleteById(id);
    }

    private TipoInformeDto.Response toResponse(TipoInforme t) {
        return TipoInformeDto.Response.builder()
                .id(t.getId())
                .nombre(t.getNombre())
                .descripcion(t.getDescripcion())
                .build();
    }
}