package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolicitudDebitoPasivos(String numeroOperacion, String identificacionCliente, String cuentaPrincipal,
                                     BigDecimal montoSolicitado, boolean permitirDebitoParcial,
                                     boolean permitirBarridoMulticuenta, String idempotenciaKey,
                                     LocalDate fechaNegocio) {
}
