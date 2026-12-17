package com.grupob.banquito.recaudacion.debito;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrdenCobroVista(Integer idOrdenCobro, String numeroOperacion, String cedulaCliente,
                              String numeroCuentaPrincipal, BigDecimal montoSolicitado, BigDecimal montoCobrado,
                              String estado, LocalDate fechaNegocio, Integer reintentoIntervaloMin,
                              Instant siguienteIntentoEn, List<IntentoVista> intentos) {

    public record IntentoVista(Integer secuencia, String estado, BigDecimal montoSolicitado, BigDecimal montoCobrado,
                               String idTransaccionCuentas, Instant solicitadoEn, List<DetalleVista> detalles) {
    }

    public record DetalleVista(String numeroCuenta, String tipo, BigDecimal montoCobrado) {
    }
}
