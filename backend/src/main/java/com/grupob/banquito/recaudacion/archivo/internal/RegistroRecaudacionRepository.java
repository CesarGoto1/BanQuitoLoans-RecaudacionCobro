package com.grupob.banquito.recaudacion.archivo.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RegistroRecaudacionRepository extends JpaRepository<RegistroRecaudacion, Integer> {

    List<RegistroRecaudacion> findByIdArchivoOrderBySecuencial(Integer idArchivo);
}
