package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;

public record SolicitudDebitoPasivos(String numeroOperacion, String identificacionCliente, String cuentaPrincipal,
                                     BigDecimal montoSolicitado, boolean permitirDebitoParcial,
                                     boolean permitirBarridoMulticuenta) {
}
