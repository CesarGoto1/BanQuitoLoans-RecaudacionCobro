package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.archivo.ResultadoArchivo;
import com.grupob.banquito.recaudacion.archivo.ServicioArchivoRecaudacion;
import com.grupob.banquito.recaudacion.clientes.ServicioFechaNegocio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analista/archivos-recaudacion")
class ControllerArchivoRecaudacion {

    private final ServicioArchivoRecaudacion servicio;
    private final ServicioFechaNegocio fechaNegocio;

    ControllerArchivoRecaudacion(ServicioArchivoRecaudacion servicio, ServicioFechaNegocio fechaNegocio) {
        this.servicio = servicio;
        this.fechaNegocio = fechaNegocio;
    }

    @PostMapping
    ResultadoArchivo solicitarYProcesar() {
        return servicio.solicitarYProcesar(fechaNegocio.actual());
    }

    @PostMapping(value = "/carga", consumes = {MediaType.TEXT_PLAIN_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    ResultadoArchivo cargar(@RequestParam String nombre, @RequestBody byte[] contenido) {
        return servicio.procesar(nombre, contenido, fechaNegocio.actual());
    }

    @GetMapping
    Page<ResultadoArchivo> listar(Pageable paginacion) {
        return servicio.listar(paginacion);
    }

    @GetMapping(value = "/{idArchivo}/novedades", produces = MediaType.TEXT_PLAIN_VALUE)
    String novedades(@PathVariable Integer idArchivo) {
        return servicio.novedades(idArchivo).orElseThrow(() -> {
            ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                    "No hay novedades para el archivo " + idArchivo + ".");
            problema.setTitle("Novedades no encontradas");
            return new ErrorResponseException(HttpStatus.NOT_FOUND, problema, null);
        });
    }
}
