package com.grupob.banquito.recaudacion.debito.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface IntentoDebitoRepository extends JpaRepository<IntentoDebito, Integer> {

    long countByIdOrden(Integer idOrden);

    List<IntentoDebito> findByIdOrdenOrderBySecuencia(Integer idOrden);
}
