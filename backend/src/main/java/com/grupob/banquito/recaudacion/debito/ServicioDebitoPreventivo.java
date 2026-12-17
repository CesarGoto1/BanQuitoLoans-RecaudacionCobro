package com.grupob.banquito.recaudacion.debito;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ServicioDebitoPreventivo {

    ResumenDebito ejecutar(LocalDate fechaNegocio);

    ResumenDebito reintentar(LocalDate fechaNegocio);

    Page<OrdenCobroVista> listar(LocalDate fechaNegocio, String estado, Pageable paginacion);

    Optional<OrdenCobroVista> detalle(Integer idOrdenCobro);
}
