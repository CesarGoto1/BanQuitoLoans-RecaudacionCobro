package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.ServicioFechaNegocio;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.contabilidad.grpc.ContabilidadGrpcGrpc;
import com.grupob.banquito.contabilidad.grpc.PeticionObtenerFechaNegocio;
import io.grpc.StatusRuntimeException;
import java.time.LocalDate;
import org.springframework.context.annotation.Profile;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@Profile("!simulado")
class ServicioFechaNegocioGrpc implements ServicioFechaNegocio {

    private final ContabilidadGrpcGrpc.ContabilidadGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioFechaNegocioGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = ContabilidadGrpcGrpc.newBlockingStub(canales.createChannel("contabilidad"));
        this.plazo = plazo;
    }

    @Override
    public LocalDate actual() {
        try {
            return LocalDate.parse(plazo.aplicar(stub).obtenerFechaNegocio(PeticionObtenerFechaNegocio.getDefaultInstance()).getFecha());
        } catch (StatusRuntimeException excepcion) {
            throw new ServicioNoDisponibleException("Contabilidad y EOD", excepcion);
        }
    }
}
