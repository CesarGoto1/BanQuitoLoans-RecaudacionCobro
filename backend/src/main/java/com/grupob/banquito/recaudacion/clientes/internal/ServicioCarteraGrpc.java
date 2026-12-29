package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.gestioncartera.grpc.CuotaPorCobrar;
import com.grupob.banquito.gestioncartera.grpc.DetallePago;
import com.grupob.banquito.gestioncartera.grpc.GestionCarteraGrpcGrpc;
import com.grupob.banquito.gestioncartera.grpc.PeticionAplicarPago;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarCuotasPorCobrar;
import com.grupob.banquito.gestioncartera.grpc.RespuestaAplicarPago;
import com.grupob.banquito.recaudacion.clientes.CuotaExigible;
import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.SolicitudAplicacion;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.context.annotation.Profile;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@Profile("!simulado")
class ServicioCarteraGrpc implements ServicioCartera {

    private static final String CANAL_DEBITO = "DEB";
    private static final String ORIGEN_DEBITO = "DEBITO_AUTOMATICO";
    private static final String ORIGEN_BATCH = "RECAUDACION_BATCH";
    private static final String OPERACION_NO_EXISTE = "REG-003";
    private static final String TITULAR_NO_CORRESPONDE = "REG-004";
    private static final String OPERACION_NO_ADMITE_PAGO = "REG-006";
    private static final String SOBREPAGO = "REG-007";

    private final GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioCarteraGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = GestionCarteraGrpcGrpc.newBlockingStub(canales.createChannel("cartera"));
        this.plazo = plazo;
    }

    @Override
    public List<CuotaExigible> listarCuotasExigibles(LocalDate fechaNegocio) {
        try {
            List<CuotaPorCobrar> cuotas = plazo.aplicar(stub).listarCuotasPorCobrar(PeticionListarCuotasPorCobrar.newBuilder()
                    .setFecha(fechaNegocio.toString()).build()).getCuotasList();
            Map<String, CuotaExigible> porOperacion = new LinkedHashMap<>();
            for (CuotaPorCobrar cuota : cuotas) {
                BigDecimal valor = new BigDecimal(cuota.getValorPendiente());
                porOperacion.merge(cuota.getNumeroOperacion(),
                        new CuotaExigible(cuota.getNumeroOperacion(), cuota.getCedulaCliente(), cuota.getCuentaDestino(), valor),
                        (actual, nueva) -> new CuotaExigible(actual.numeroOperacion(), actual.cedulaCliente(),
                                actual.cuentaPrincipal(), actual.montoExigible().add(nueva.montoExigible())));
            }
            return List.copyOf(porOperacion.values());
        } catch (StatusRuntimeException excepcion) {
            throw new ServicioNoDisponibleException("Gestión de Cartera", excepcion);
        }
    }

    @Override
    public ResultadoAplicacion aplicarCobro(SolicitudAplicacion solicitud) {
        try {
            RespuestaAplicarPago respuesta = plazo.aplicar(stub).aplicarPago(PeticionAplicarPago.newBuilder()
                    .setUuidCobro(solicitud.uuidTransaccion().toString())
                    .setNumeroOperacion(solicitud.numeroOperacion())
                    .setCedulaCliente(solicitud.cedulaCliente() == null ? "" : solicitud.cedulaCliente())
                    .setMonto(solicitud.monto().toPlainString())
                    .setOrigenPago(CANAL_DEBITO.equals(solicitud.canal()) ? ORIGEN_DEBITO : ORIGEN_BATCH)
                    .setFechaPago(solicitud.fechaNegocio().toString())
                    .build());
            BigDecimal excedente = monto(respuesta.getExcedenteDevuelto());
            List<DetallePago> detalles = respuesta.getDetallesList();
            return new ResultadoAplicacion(true, excedente.signum() > 0 ? SOBREPAGO : null,
                    sumar(detalles, DetallePago::getAplicadoSeguro), sumar(detalles, DetallePago::getAplicadoMora),
                    sumar(detalles, DetallePago::getAplicadoInteres), sumar(detalles, DetallePago::getAplicadoCapital),
                    sumar(detalles, DetallePago::getAnticipado), excedente);
        } catch (StatusRuntimeException excepcion) {
            String codigo = codigoRechazo(excepcion.getStatus().getCode());
            if (codigo == null) {
                throw new ServicioNoDisponibleException("Gestión de Cartera", excepcion);
            }
            return new ResultadoAplicacion(false, codigo, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    private String codigoRechazo(Status.Code codigo) {
        return switch (codigo) {
            case NOT_FOUND -> OPERACION_NO_EXISTE;
            case PERMISSION_DENIED -> TITULAR_NO_CORRESPONDE;
            case FAILED_PRECONDITION -> OPERACION_NO_ADMITE_PAGO;
            default -> null;
        };
    }

    private BigDecimal sumar(List<DetallePago> detalles, Function<DetallePago, String> valor) {
        return detalles.stream().map(valor).map(this::monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal monto(String texto) {
        return texto.isBlank() ? BigDecimal.ZERO : new BigDecimal(texto);
    }
}
