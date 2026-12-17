package com.grupob.banquito.recaudacion.cobros;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record SolicitudCobro(UUID idTransaccion, Integer idRegistro, String numeroOperacion, String cedulaCliente,
                             BigDecimal monto, LocalDateTime fechaHoraCobro, String canal, LocalDate fechaNegocio) {
}
