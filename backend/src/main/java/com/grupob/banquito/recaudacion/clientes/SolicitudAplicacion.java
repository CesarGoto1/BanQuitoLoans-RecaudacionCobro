package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record SolicitudAplicacion(UUID uuidTransaccion, String numeroOperacion, String cedulaCliente,
                                  BigDecimal monto, LocalDateTime fechaHoraCobro, String canal,
                                  LocalDate fechaNegocio) {
}
