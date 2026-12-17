package com.grupob.banquito.recaudacion.clientes;

import java.time.LocalDate;
import java.util.List;

public interface ServicioCartera {

    List<CuotaExigible> listarCuotasExigibles(LocalDate fechaNegocio);

    ResultadoAplicacion aplicarCobro(SolicitudAplicacion solicitud);
}
