package com.grupob.banquito.recaudacion.cobros;

import java.time.LocalDate;
import java.util.UUID;

public interface ServicioCobros {

    boolean existe(UUID idTransaccion);

    ResultadoCobro registrar(SolicitudCobro solicitud);

    int reintentarPendientes(LocalDate fechaNegocio);
}
