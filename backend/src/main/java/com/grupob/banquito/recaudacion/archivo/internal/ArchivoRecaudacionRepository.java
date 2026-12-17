package com.grupob.banquito.recaudacion.archivo.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ArchivoRecaudacionRepository extends JpaRepository<ArchivoRecaudacion, Integer> {

    boolean existsByNombreArchivoAndHashSha256AndEstadoArchivo(String nombreArchivo, String hashSha256, String estadoArchivo);

    Optional<ArchivoRecaudacion> findFirstByNombreArchivoAndEstadoArchivoOrderByIdDesc(String nombreArchivo, String estadoArchivo);
}
