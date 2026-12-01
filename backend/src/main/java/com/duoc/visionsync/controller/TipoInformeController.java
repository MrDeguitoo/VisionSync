package com.duoc.visionsync.controller;

import com.duoc.visionsync.model.dto.TipoInformeDto;
import com.duoc.visionsync.service.TipoInformeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-informe")
@Tag(name = "Tipos de Informe")
@RequiredArgsConstructor
public class TipoInformeController {

    private final TipoInformeService tipoInformeService;

    @GetMapping
    @Operation(summary = "Listar tipos de informe", description = "Accesible para todos los roles autenticados")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','TECNOLOGO','MEDICO','PACIENTE')")
    public ResponseEntity<List<TipoInformeDto.Response>> listar() {
        return ResponseEntity.ok(tipoInformeService.listar());
    }

    @PostMapping
    @Operation(summary = "Crear tipo de informe", description = "Solo ADMINISTRADOR")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<TipoInformeDto.Response> crear(@Valid @RequestBody TipoInformeDto.Request request) {
        return ResponseEntity.status(201).body(tipoInformeService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar tipo de informe", description = "Solo ADMINISTRADOR")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<TipoInformeDto.Response> actualizar(@PathVariable Long id, @Valid @RequestBody TipoInformeDto.Request request) {
        return ResponseEntity.ok(tipoInformeService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar tipo de informe", description = "Solo ADMINISTRADOR")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        tipoInformeService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}