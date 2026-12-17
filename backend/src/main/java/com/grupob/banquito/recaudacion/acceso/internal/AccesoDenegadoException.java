package com.grupob.banquito.recaudacion.acceso.internal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class AccesoDenegadoException extends ErrorResponseException {

    public AccesoDenegadoException(HttpStatus estado, String titulo, String detalle) {
        super(estado, crearProblema(estado, titulo, detalle), null);
    }

    private static ProblemDetail crearProblema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
