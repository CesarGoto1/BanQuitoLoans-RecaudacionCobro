package com.grupob.banquito.recaudacion.publicacion.internal;

import com.grupob.banquito.recaudacion.grpc.PeticionPeriodoCobro;
import com.grupob.banquito.recaudacion.grpc.RespuestaEfectividadCobro;
import com.grupob.banquito.recaudacion.archivo.ResultadoArchivo;
import com.grupob.banquito.recaudacion.archivo.ServicioArchivoRecaudacion;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.debito.ResumenDebito;
import com.grupob.banquito.recaudacion.debito.ServicioDebitoPreventivo;
import com.grupob.banquito.recaudacion.grpc.PeticionFechaNegocio;
import com.grupob.banquito.recaudacion.grpc.RecaudacionGrpcGrpc;
import com.grupob.banquito.recaudacion.grpc.RespuestaDebitoPreventivo;
import com.grupob.banquito.recaudacion.grpc.RespuestaRecaudacionDia;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class RecaudacionGrpcController extends RecaudacionGrpcGrpc.RecaudacionGrpcImplBase {

    private final ServicioArchivoRecaudacion archivos;
    private final ServicioDebitoPreventivo debitos;
    private final ConsultaEfectividadCobro efectividad;

    public RecaudacionGrpcController(ServicioArchivoRecaudacion archivos, ServicioDebitoPreventivo debitos,
            ConsultaEfectividadCobro efectividad) {
        this.archivos = archivos;
        this.debitos = debitos;
        this.efectividad = efectividad;
    }

    @Override
    public void consultarEfectividadCobro(PeticionPeriodoCobro peticion, StreamObserver<RespuestaEfectividadCobro> observador) {
        try {
            LocalDate desde = LocalDate.parse(peticion.getFechaDesde());
            LocalDate hasta = LocalDate.parse(peticion.getFechaHasta());
            if (hasta.isBefore(desde)) {
                throw new DateTimeParseException("rango", peticion.getFechaHasta(), 0);
            }
            observador.onNext(efectividad.consultar(desde, hasta));
            observador.onCompleted();
        } catch (DateTimeParseException excepcion) {
            observador.onError(Status.INVALID_ARGUMENT.withDescription("El periodo no es válido.").asRuntimeException());
        }
    }

    @Override
    public void procesarRecaudacionDia(PeticionFechaNegocio peticion, StreamObserver<RespuestaRecaudacionDia> observador) {
        try {
            ResultadoArchivo resultado = archivos.solicitarYProcesar(LocalDate.parse(peticion.getFechaNegocio()));
            observador.onNext(RespuestaRecaudacionDia.newBuilder()
                    .setNombreArchivo(resultado.nombreArchivo())
                    .setEstado(resultado.estado())
                    .setCodigoError(resultado.codigoError() == null ? "" : resultado.codigoError())
                    .setAceptados(resultado.aceptados())
                    .setRechazados(resultado.rechazados())
                    .setDuplicados(resultado.duplicados())
                    .setMontoTotal(resultado.montoTotal().toPlainString())
                    .build());
            observador.onCompleted();
        } catch (DateTimeParseException excepcion) {
            observador.onError(Status.INVALID_ARGUMENT.withDescription("La fecha de negocio no es válida.").asRuntimeException());
        } catch (ServicioNoDisponibleException excepcion) {
            observador.onError(Status.UNAVAILABLE.withDescription(excepcion.getBody().getDetail()).asRuntimeException());
        }
    }

    @Override
    public void ejecutarDebitoPreventivo(PeticionFechaNegocio peticion, StreamObserver<RespuestaDebitoPreventivo> observador) {
        try {
            ResumenDebito resumen = debitos.ejecutar(LocalDate.parse(peticion.getFechaNegocio()));
            observador.onNext(RespuestaDebitoPreventivo.newBuilder()
                    .setFechaNegocio(resumen.fechaNegocio().toString())
                    .setOrdenesCreadas(resumen.ordenesCreadas())
                    .setCompletadas(resumen.completadas())
                    .setParciales(resumen.parciales())
                    .setSinFondos(resumen.sinFondos())
                    .setEnConciliacion(resumen.enConciliacion())
                    .setFallidas(resumen.fallidas())
                    .setMontoSolicitado(resumen.montoSolicitado().toPlainString())
                    .setMontoCobrado(resumen.montoCobrado().toPlainString())
                    .build());
            observador.onCompleted();
        } catch (DateTimeParseException excepcion) {
            observador.onError(Status.INVALID_ARGUMENT.withDescription("La fecha de negocio no es válida.").asRuntimeException());
        } catch (ServicioNoDisponibleException excepcion) {
            observador.onError(Status.UNAVAILABLE.withDescription(excepcion.getBody().getDetail()).asRuntimeException());
        }
    }
}
