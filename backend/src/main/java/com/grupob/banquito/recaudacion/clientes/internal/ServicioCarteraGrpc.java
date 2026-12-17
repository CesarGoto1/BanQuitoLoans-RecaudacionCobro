package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.CuotaExigible;
import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.SolicitudAplicacion;
import com.grupob.banquito.cartera.grpc.CarteraGrpcGrpc;
import com.grupob.banquito.cartera.grpc.PeticionAplicarCobro;
import com.grupob.banquito.cartera.grpc.PeticionListarCuotasExigibles;
import com.grupob.banquito.cartera.grpc.RespuestaAplicarCobro;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@Profile("!simulado")
class ServicioCarteraGrpc implements ServicioCartera {

    private final CarteraGrpcGrpc.CarteraGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioCarteraGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = CarteraGrpcGrpc.newBlockingStub(canales.createChannel("cartera"));
        this.plazo = plazo;
    }

    @Override
    public List<CuotaExigible> listarCuotasExigibles(LocalDate fechaNegocio) {
        try {
            return plazo.aplicar(stub).listarCuotasExigibles(PeticionListarCuotasExigibles.newBuilder()
                            .setFechaNegocio(fechaNegocio.toString()).build())
                    .getCuotasList().stream()
                    .map(cuota -> new CuotaExigible(cuota.getNumeroOperacion(), cuota.getCedulaCliente(),
                            cuota.getCuentaPrincipal(), new BigDecimal(cuota.getMontoExigible())))
                    .toList();
        } catch (StatusRuntimeException excepcion) {
            throw new ServicioNoDisponibleException("Gestión de Cartera", excepcion);
        }
    }

    @Override
    public ResultadoAplicacion aplicarCobro(SolicitudAplicacion solicitud) {
        try {
            RespuestaAplicarCobro respuesta = plazo.aplicar(stub).aplicarCobro(PeticionAplicarCobro.newBuilder()
                    .setUuidTransaccion(solicitud.uuidTransaccion().toString())
                    .setNumeroOperacion(solicitud.numeroOperacion())
                    .setCedulaCliente(solicitud.cedulaCliente() == null ? "" : solicitud.cedulaCliente())
                    .setMonto(solicitud.monto().toPlainString())
                    .setFechaHoraCobro(solicitud.fechaHoraCobro().toString())
                    .setCanal(solicitud.canal())
                    .setFechaNegocio(solicitud.fechaNegocio().toString())
                    .build());
            return new ResultadoAplicacion(respuesta.getAplicado(),
                    respuesta.getCodigoRechazo().isBlank() ? null : respuesta.getCodigoRechazo(),
                    monto(respuesta.getAplicadoSeguro()), monto(respuesta.getAplicadoMora()),
                    monto(respuesta.getAplicadoInteres()), monto(respuesta.getAplicadoCapital()),
                    monto(respuesta.getAplicadoAnticipado()), monto(respuesta.getExcedenteDevolver()));
        } catch (StatusRuntimeException excepcion) {
            throw new ServicioNoDisponibleException("Gestión de Cartera", excepcion);
        }
    }

    private BigDecimal monto(String texto) {
        return texto.isBlank() ? BigDecimal.ZERO : new BigDecimal(texto);
    }
}
