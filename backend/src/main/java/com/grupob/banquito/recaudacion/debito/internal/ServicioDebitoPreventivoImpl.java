package com.grupob.banquito.recaudacion.debito.internal;

import com.grupob.banquito.recaudacion.clientes.CuotaExigible;
import com.grupob.banquito.recaudacion.clientes.ErrorDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.RespuestaDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.ServicioParametros;
import com.grupob.banquito.recaudacion.clientes.ServicioPasivos;
import com.grupob.banquito.recaudacion.clientes.SolicitudDebitoPasivos;
import com.grupob.banquito.recaudacion.cobros.ServicioCobros;
import com.grupob.banquito.recaudacion.cobros.SolicitudCobro;
import com.grupob.banquito.recaudacion.debito.OrdenCobroVista;
import com.grupob.banquito.recaudacion.debito.ResumenDebito;
import com.grupob.banquito.recaudacion.debito.ServicioDebitoPreventivo;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
class ServicioDebitoPreventivoImpl implements ServicioDebitoPreventivo {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ServicioDebitoPreventivoImpl.class);
    private static final String PARAMETRO_REINTENTO = "PAR-21";

    private final ServicioCartera cartera;
    private final ServicioPasivos pasivos;
    private final ServicioParametros parametros;
    private final ServicioCobros cobros;
    private final OrdenCobroRepository ordenes;
    private final IntentoDebitoRepository intentos;
    private final DetalleDebitoRepository detalles;
    private final int reintentoPorDefecto;

    ServicioDebitoPreventivoImpl(ServicioCartera cartera, ServicioPasivos pasivos, ServicioParametros parametros,
                                 ServicioCobros cobros, OrdenCobroRepository ordenes, IntentoDebitoRepository intentos,
                                 DetalleDebitoRepository detalles,
                                 @Value("${recaudacion.debito.reintento-minutos-defecto}") int reintentoPorDefecto) {
        this.cartera = cartera;
        this.pasivos = pasivos;
        this.parametros = parametros;
        this.cobros = cobros;
        this.ordenes = ordenes;
        this.intentos = intentos;
        this.detalles = detalles;
        this.reintentoPorDefecto = reintentoPorDefecto;
    }

    @Override
    public ResumenDebito ejecutar(LocalDate fechaNegocio) {
        int intervalo = intervaloReintento(fechaNegocio);
        int creadas = 0;
        List<Integer> procesar = new ArrayList<>();
        for (CuotaExigible cuota : cartera.listarCuotasExigibles(fechaNegocio)) {
            if (cuota.montoExigible().signum() <= 0) {
                continue;
            }
            Optional<OrdenCobro> existente = ordenes.findByNumeroOperacionAndFechaNegocio(cuota.numeroOperacion(), fechaNegocio);
            if (existente.isPresent()) {
                continue;
            }
            try {
                OrdenCobro orden = ordenes.saveAndFlush(new OrdenCobro(cuota.numeroOperacion(), cuota.cedulaCliente(),
                        cuota.cuentaPrincipal(), cuota.montoExigible(), fechaNegocio, intervalo));
                procesar.add(orden.id());
                creadas++;
            } catch (DataIntegrityViolationException excepcion) {
                REGISTRO.info("La orden de {} ya existe para {}", cuota.numeroOperacion(), fechaNegocio);
            }
        }
        int procesadas = 0;
        for (Integer id : procesar) {
            procesarOrden(id, fechaNegocio);
            procesadas++;
        }
        return resumen(fechaNegocio, creadas, procesadas);
    }

    @Override
    public ResumenDebito reintentar(LocalDate fechaNegocio) {
        cobros.reintentarPendientes(fechaNegocio);
        int procesadas = 0;
        for (OrdenCobro orden : ordenes.vencidas(fechaNegocio, Instant.now())) {
            procesarOrden(orden.id(), fechaNegocio);
            procesadas++;
        }
        return resumen(fechaNegocio, 0, procesadas);
    }

    @Override
    public Page<OrdenCobroVista> listar(LocalDate fechaNegocio, String estado, Pageable paginacion) {
        return ordenes.buscar(fechaNegocio, estado == null || estado.isBlank() ? null : estado, paginacion)
                .map(orden -> vista(orden, false));
    }

    @Override
    public Optional<OrdenCobroVista> detalle(Integer idOrdenCobro) {
        return ordenes.findById(idOrdenCobro).map(orden -> vista(orden, true));
    }

    private void procesarOrden(Integer idOrden, LocalDate fechaNegocio) {
        OrdenCobro orden = ordenes.findById(idOrden).orElseThrow();
        if (!orden.abierta()) {
            return;
        }
        BigDecimal pendiente = orden.montoPendiente();
        int secuencia = (int) intentos.countByIdOrden(idOrden) + 1;
        String clave = "DEB-" + orden.numeroOperacion() + "-" + fechaNegocio + "-" + secuencia;
        IntentoDebito intento = intentos.saveAndFlush(new IntentoDebito(idOrden, secuencia, clave, pendiente));
        RespuestaDebitoPasivos respuesta;
        try {
            respuesta = pasivos.solicitarDebito(new SolicitudDebitoPasivos(orden.numeroOperacion(),
                    orden.cedulaCliente(), orden.numeroCuentaPrincipal(), pendiente, true, true, clave, fechaNegocio));
        } catch (ErrorDebitoPasivos error) {
            resolverError(orden, intento, error);
            return;
        }
        BigDecimal cobrado = respuesta.montoCobradoTotal() == null ? BigDecimal.ZERO : respuesta.montoCobradoTotal();
        intento.responder(estadoIntento(respuesta.estado()), respuesta.uuidTransaccion(), cobrado);
        intentos.saveAndFlush(intento);
        if (respuesta.desgloseCobros() != null) {
            for (RespuestaDebitoPasivos.CobroCuenta cobro : respuesta.desgloseCobros()) {
                if (cobro.montoCobrado() != null && cobro.montoCobrado().signum() > 0) {
                    detalles.save(new DetalleDebito(intento.id(), cobro.cuenta(),
                            "PRINCIPAL".equals(cobro.tipo()) ? "PRINCIPAL" : "SECUNDARIA", cobro.montoCobrado()));
                }
            }
        }
        orden.registrarCobro(cobrado);
        ordenes.saveAndFlush(orden);
        if (cobrado.signum() > 0) {
            cobros.registrar(new SolicitudCobro(respuesta.uuidTransaccion(), null, orden.numeroOperacion(),
                    orden.cedulaCliente(), cobrado, LocalDateTime.now(), "DEB", fechaNegocio));
        }
    }

    private void resolverError(OrdenCobro orden, IntentoDebito intento, ErrorDebitoPasivos error) {
        REGISTRO.warn("Débito de {} sin resultado confirmado: {}", orden.numeroOperacion(), error.getMessage());
        switch (error.causa()) {
            case NO_ENVIADO -> {
                intento.fallar("ERROR");
                orden.programarReintento();
            }
            case RECHAZADO -> {
                intento.fallar("ERROR");
                orden.marcarFallida();
            }
            case INCIERTO -> {
                intento.fallar("DESCONOCIDO");
                orden.marcarConciliacion();
            }
        }
        intentos.saveAndFlush(intento);
        ordenes.saveAndFlush(orden);
    }

    private String estadoIntento(String estadoPasivos) {
        return switch (estadoPasivos) {
            case "TOTAL", "PAGADA" -> "TOTAL";
            case "PARCIAL" -> "PARCIAL";
            case "SIN_FONDOS" -> "SIN_FONDOS";
            default -> "ERROR";
        };
    }

    private int intervaloReintento(LocalDate fechaNegocio) {
        try {
            BigDecimal valor = parametros.valor(PARAMETRO_REINTENTO, fechaNegocio);
            return valor == null || valor.intValue() <= 0 ? reintentoPorDefecto : valor.intValue();
        } catch (ServicioNoDisponibleException excepcion) {
            REGISTRO.warn("No se pudo leer {}; se usan {} minutos.", PARAMETRO_REINTENTO, reintentoPorDefecto);
            return reintentoPorDefecto;
        }
    }

    private ResumenDebito resumen(LocalDate fechaNegocio, int creadas, int procesadas) {
        int completadas = 0;
        int parciales = 0;
        int sinFondos = 0;
        int conciliacion = 0;
        int fallidas = 0;
        BigDecimal solicitado = BigDecimal.ZERO;
        BigDecimal cobrado = BigDecimal.ZERO;
        for (OrdenCobro orden : ordenes.buscar(fechaNegocio, null, Pageable.unpaged())) {
            solicitado = solicitado.add(orden.montoSolicitado());
            cobrado = cobrado.add(orden.montoCobrado());
            switch (orden.estado()) {
                case "COMPLETADA" -> completadas++;
                case "PARCIAL" -> parciales++;
                case "SIN_FONDOS" -> sinFondos++;
                case "EN_CONCILIACION" -> conciliacion++;
                case "FALLIDA" -> fallidas++;
                default -> {
                }
            }
        }
        return new ResumenDebito(fechaNegocio, creadas, procesadas, completadas, parciales, sinFondos, conciliacion,
                fallidas, solicitado, cobrado);
    }

    private OrdenCobroVista vista(OrdenCobro orden, boolean conIntentos) {
        List<OrdenCobroVista.IntentoVista> lista = conIntentos
                ? intentos.findByIdOrdenOrderBySecuencia(orden.id()).stream()
                .map(intento -> new OrdenCobroVista.IntentoVista(intento.secuencia(), intento.estado(),
                        intento.montoSolicitado(), intento.montoCobrado(),
                        intento.idTransaccionCuentas() == null ? null : intento.idTransaccionCuentas().toString(),
                        intento.solicitadoEn(),
                        detalles.findByIdIntento(intento.id()).stream()
                                .map(detalle -> new OrdenCobroVista.DetalleVista(detalle.numeroCuenta(), detalle.tipo(),
                                        detalle.montoCobrado()))
                                .toList()))
                .toList()
                : List.of();
        return new OrdenCobroVista(orden.id(), orden.numeroOperacion(), orden.cedulaCliente(),
                orden.numeroCuentaPrincipal(), orden.montoSolicitado(), orden.montoCobrado(), orden.estado(),
                orden.fechaNegocio(), orden.reintentoIntervaloMin(), orden.siguienteIntentoEn(), lista);
    }
}
