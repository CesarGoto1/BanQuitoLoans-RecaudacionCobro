package com.grupob.banquito.recaudacion.cobros;

import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;

public record ResultadoCobro(String estado, ResultadoAplicacion aplicacion) {
}
