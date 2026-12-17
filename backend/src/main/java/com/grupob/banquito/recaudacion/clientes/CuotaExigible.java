package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;

public record CuotaExigible(String numeroOperacion, String cedulaCliente, String cuentaPrincipal, BigDecimal montoExigible) {
}
