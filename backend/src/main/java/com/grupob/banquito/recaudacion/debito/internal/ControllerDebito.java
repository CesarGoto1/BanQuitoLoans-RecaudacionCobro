package com.grupob.banquito.recaudacion.debito.internal;

import com.grupob.banquito.recaudacion.clientes.ServicioFechaNegocio;
import com.grupob.banquito.recaudacion.debito.OrdenCobroVista;
import com.grupob.banquito.recaudacion.debito.ResumenDebito;
import com.grupob.banquito.recaudacion.debito.ServicioDebitoPreventivo;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analista/debitos-preventivos")
class ControllerDebito {

    private final ServicioDebitoPreventivo debitos;
    private final ServicioFechaNegocio fechaNegocio;

    ControllerDebito(ServicioDebitoPreventivo debitos, ServicioFechaNegocio fechaNegocio) {
        this.debitos = debitos;
        this.fechaNegocio = fechaNegocio;
    }

    @PostMapping
    ResumenDebito ejecutar() {
        return debitos.ejecutar(fechaNegocio.actual());
    }

    @PostMapping("/reintentos")
    ResumenDebito reintentar() {
        return debitos.reintentar(fechaNegocio.actual());
    }

    @GetMapping
    Page<OrdenCobroVista> listar(@RequestParam(required = false) LocalDate fecha,
                                 @RequestParam(required = false) String estado, Pageable paginacion) {
        return debitos.listar(fecha == null ? fechaNegocio.actual() : fecha, estado, paginacion);
    }

    @GetMapping("/{idOrdenCobro}")
    OrdenCobroVista detalle(@PathVariable Integer idOrdenCobro) {
        return debitos.detalle(idOrdenCobro).orElseThrow(() -> {
            ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                    "No existe la orden de cobro " + idOrdenCobro + ".");
            problema.setTitle("Orden de cobro no encontrada");
            return new ErrorResponseException(HttpStatus.NOT_FOUND, problema, null);
        });
    }
}
