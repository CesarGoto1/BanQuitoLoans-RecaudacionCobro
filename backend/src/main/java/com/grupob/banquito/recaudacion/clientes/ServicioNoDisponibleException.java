package com.grupob.banquito.recaudacion.clientes;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ServicioNoDisponibleException extends ErrorResponseException {

    private static final org.slf4j.Logger REGISTRO = org.slf4j.LoggerFactory.getLogger(ServicioNoDisponibleException.class);

    public ServicioNoDisponibleException(String servicio, Throwable causa) {
        super(HttpStatus.SERVICE_UNAVAILABLE, crearProblema(
                "El servicio de " + servicio + " no está disponible en este momento. Intenta nuevamente en unos minutos."), causa);
        REGISTRO.warn("Fallo al consultar {}", servicio, causa);
    }

    public ServicioNoDisponibleException(String servicio, String detalle) {
        super(HttpStatus.SERVICE_UNAVAILABLE, crearProblema("No se pudo consultar " + servicio + ": " + detalle), null);
    }

    private static ProblemDetail crearProblema(String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, detalle);
        problema.setTitle("Servicio no disponible");
        return problema;
    }
}
