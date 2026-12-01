package com.duoc.visionsync.model.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tipos_informe")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TipoInforme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    private String descripcion;
}