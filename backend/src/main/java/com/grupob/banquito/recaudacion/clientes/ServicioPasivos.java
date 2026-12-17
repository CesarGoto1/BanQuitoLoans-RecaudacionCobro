package com.grupob.banquito.recaudacion.clientes;

import java.time.LocalDate;

public interface ServicioPasivos {

    RespuestaDebitoPasivos solicitarDebito(SolicitudDebitoPasivos solicitud);

    String obtenerArchivoRecaudacion(LocalDate fechaProceso);
}
