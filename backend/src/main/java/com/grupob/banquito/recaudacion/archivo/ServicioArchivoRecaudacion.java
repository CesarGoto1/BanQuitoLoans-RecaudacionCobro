package com.grupob.banquito.recaudacion.archivo;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ServicioArchivoRecaudacion {

    ResultadoArchivo procesar(String nombreArchivo, byte[] contenido, LocalDate fechaNegocio);

    ResultadoArchivo solicitarYProcesar(LocalDate fechaNegocio);

    Page<ResultadoArchivo> listar(Pageable paginacion);

    Optional<String> novedades(Integer idArchivo);
}
