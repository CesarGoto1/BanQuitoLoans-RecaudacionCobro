package com.grupob.banquito.recaudacion.archivo;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoArchivo(Integer idArchivo, String nombreArchivo, String estado, String codigoError,
                               int aceptados, int rechazados, int duplicados, BigDecimal montoTotal,
                               List<ResultadoRegistro> registros) {
}
