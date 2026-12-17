package com.grupob.banquito.recaudacion.archivo;

import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import java.math.BigDecimal;
import java.util.UUID;

public record ResultadoRegistro(int posicion, UUID uuidTransaccion, String numeroOperacion, BigDecimal monto,
                                String estado, String codigoRechazo, ResultadoAplicacion aplicacion) {
}
