package com.grupob.banquito.recaudacion.clientes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ServicioParametros {

    Map<String, BigDecimal> valores(List<String> codigos, LocalDate fecha);

    default BigDecimal valor(String codigo, LocalDate fecha) {
        return valores(List.of(codigo), fecha).get(codigo);
    }
}
