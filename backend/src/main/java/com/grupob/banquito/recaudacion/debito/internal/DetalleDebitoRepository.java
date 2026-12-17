package com.grupob.banquito.recaudacion.debito.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface DetalleDebitoRepository extends JpaRepository<DetalleDebito, Integer> {

    List<DetalleDebito> findByIdIntento(Integer idIntento);
}
