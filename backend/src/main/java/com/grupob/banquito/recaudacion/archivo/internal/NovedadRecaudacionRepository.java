package com.grupob.banquito.recaudacion.archivo.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface NovedadRecaudacionRepository extends JpaRepository<NovedadRecaudacion, Integer> {

    Optional<NovedadRecaudacion> findByIdArchivo(Integer idArchivo);
}
