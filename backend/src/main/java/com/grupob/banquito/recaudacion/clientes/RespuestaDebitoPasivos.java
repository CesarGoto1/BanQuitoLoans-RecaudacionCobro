package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RespuestaDebitoPasivos(UUID uuidTransaccion, String estado, BigDecimal montoSolicitado,
                                     BigDecimal montoCobradoTotal, BigDecimal montoPendiente,
                                     List<CobroCuenta> desgloseCobros) {

    public record CobroCuenta(String cuenta, BigDecimal montoCobrado, String tipo) {
    }
}
