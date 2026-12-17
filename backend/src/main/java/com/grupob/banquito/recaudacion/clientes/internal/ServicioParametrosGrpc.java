package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.ServicioParametros;
import com.grupob.banquito.parametrizacion.grpc.ParametrizacionGrpcGrpc;
import com.grupob.banquito.parametrizacion.grpc.PeticionListarValoresParametro;
import com.grupob.banquito.parametrizacion.grpc.ValorParametro;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
class ServicioParametrosGrpc implements ServicioParametros {

    private final ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioParametrosGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = ParametrizacionGrpcGrpc.newBlockingStub(canales.createChannel("parametrizacion"));
        this.plazo = plazo;
    }

    @Override
    public Map<String, BigDecimal> valores(List<String> codigos, LocalDate fecha) {
        try {
            var respuesta = plazo.aplicar(stub).listarValoresParametro(PeticionListarValoresParametro.newBuilder()
                    .addAllCodigos(codigos)
                    .setFecha(fecha.toString())
                    .build());
            Map<String, BigDecimal> valores = new HashMap<>();
            for (ValorParametro valor : respuesta.getValoresParametroList()) {
                if (!valor.getValorNumerico().isBlank()) {
                    valores.put(valor.getCodigo(), new BigDecimal(valor.getValorNumerico()));
                }
            }
            return valores;
        } catch (StatusRuntimeException excepcion) {
            Status.Code codigo = excepcion.getStatus().getCode();
            if (codigo == Status.Code.NOT_FOUND || codigo == Status.Code.FAILED_PRECONDITION) {
                throw new ServicioNoDisponibleException("Parametrización", excepcion.getStatus().getDescription());
            }
            throw new ServicioNoDisponibleException("Parametrización", excepcion);
        }
    }
}
