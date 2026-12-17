package com.grupob.banquito.recaudacion.debito.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OrdenCobroRepository extends JpaRepository<OrdenCobro, Integer> {

    Optional<OrdenCobro> findByNumeroOperacionAndFechaNegocio(String numeroOperacion, LocalDate fechaNegocio);

    @Query("""
            select o from OrdenCobro o
            where o.fechaNegocio = :fecha and o.estado in ('PENDIENTE','PARCIAL','SIN_FONDOS')
              and o.siguienteIntentoEn <= :ahora
            order by o.siguienteIntentoEn, o.id
            """)
    List<OrdenCobro> vencidas(@Param("fecha") LocalDate fecha, @Param("ahora") Instant ahora);

    @Query("""
            select o from OrdenCobro o
            where o.fechaNegocio = :fecha and (:estado is null or o.estado = :estado)
            """)
    Page<OrdenCobro> buscar(@Param("fecha") LocalDate fecha, @Param("estado") String estado, Pageable paginacion);
}
