package com.grupob.banquito.recaudacion.cobros.internal;

import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.SolicitudAplicacion;
import com.grupob.banquito.recaudacion.cobros.ResultadoCobro;
import com.grupob.banquito.recaudacion.cobros.ServicioCobros;
import com.grupob.banquito.recaudacion.cobros.SolicitudCobro;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ServicioCobrosImpl implements ServicioCobros {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ServicioCobrosImpl.class);

    private final CobroPorAplicarRepository cobros;
    private final ServicioCartera cartera;

    ServicioCobrosImpl(CobroPorAplicarRepository cobros, ServicioCartera cartera) {
        this.cobros = cobros;
        this.cartera = cartera;
    }

    @Override
    public boolean existe(UUID idTransaccion) {
        return cobros.existsByIdTransaccionCuentas(idTransaccion);
    }

    @Override
    public ResultadoCobro registrar(SolicitudCobro solicitud) {
        var existente = cobros.findByIdTransaccionCuentas(solicitud.idTransaccion());
        if (existente.isPresent()) {
            return new ResultadoCobro(existente.get().estado(), null);
        }
        CobroPorAplicar cobro = cobros.saveAndFlush(new CobroPorAplicar(solicitud.idTransaccion(),
                solicitud.idRegistro(), solicitud.numeroOperacion(), solicitud.monto()));
        return aplicar(cobro, new SolicitudAplicacion(solicitud.idTransaccion(), solicitud.numeroOperacion(),
                solicitud.cedulaCliente(), solicitud.monto(), solicitud.fechaHoraCobro(), solicitud.canal(),
                solicitud.fechaNegocio()));
    }

    @Override
    public int reintentarPendientes(LocalDate fechaNegocio) {
        int aplicados = 0;
        for (CobroPorAplicar cobro : cobros.findByEstadoOrderByConfirmadoEnAsc("PENDIENTE")) {
            ResultadoCobro resultado = aplicar(cobro, new SolicitudAplicacion(cobro.idTransaccionCuentas(),
                    cobro.numeroOperacion(), null, cobro.montoConfirmado(), LocalDateTime.now(), "DEB",
                    fechaNegocio));
            if (resultado.estado().equals("APLICADO")) {
                aplicados++;
            }
        }
        return aplicados;
    }

    private ResultadoCobro aplicar(CobroPorAplicar cobro, SolicitudAplicacion solicitud) {
        ResultadoAplicacion resultado;
        try {
            resultado = cartera.aplicarCobro(solicitud);
        } catch (ServicioNoDisponibleException excepcion) {
            REGISTRO.warn("El cobro {} quedó pendiente de aplicar: {}", solicitud.uuidTransaccion(), excepcion.getMessage());
            return new ResultadoCobro("PENDIENTE", null);
        }
        if (resultado.aplicado()) {
            cobro.marcarAplicado();
        } else {
            cobro.marcarConciliacion();
        }
        cobros.saveAndFlush(cobro);
        return new ResultadoCobro(cobro.estado(), resultado);
    }
}
