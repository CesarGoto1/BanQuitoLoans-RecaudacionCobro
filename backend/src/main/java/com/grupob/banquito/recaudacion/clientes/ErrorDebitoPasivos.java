package com.grupob.banquito.recaudacion.clientes;

public class ErrorDebitoPasivos extends RuntimeException {

    public enum Causa {
        NO_ENVIADO,
        RECHAZADO,
        INCIERTO
    }

    private final Causa causa;

    public ErrorDebitoPasivos(Causa causa, String mensaje, Throwable origen) {
        super(mensaje, origen);
        this.causa = causa;
    }

    public Causa causa() {
        return causa;
    }
}
