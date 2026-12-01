package com.duoc.visionsync.repository;

import com.duoc.visionsync.model.entity.TipoInforme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TipoInformeRepository extends JpaRepository<TipoInforme, Long> {
    Optional<TipoInforme> findByNombre(String nombre);
    boolean existsByNombre(String nombre);
}