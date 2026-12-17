package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;

public record ResultadoAplicacion(boolean aplicado, String codigoRechazo, BigDecimal aplicadoSeguro,
                                  BigDecimal aplicadoMora, BigDecimal aplicadoInteres, BigDecimal aplicadoCapital,
                                  BigDecimal aplicadoAnticipado, BigDecimal excedenteDevolver) {
}
