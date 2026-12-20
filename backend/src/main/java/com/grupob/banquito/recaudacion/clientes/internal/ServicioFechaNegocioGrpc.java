package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.contabilidadeod.grpc.ContabilidadEodGrpcGrpc;
import com.grupob.banquito.contabilidadeod.grpc.PeticionObtenerFechaNegocio;
import com.grupob.banquito.recaudacion.clientes.ServicioFechaNegocio;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import io.grpc.StatusRuntimeException;
import java.time.LocalDate;
import org.springframework.context.annotation.Profile;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@Profile("!simulado")
class ServicioFechaNegocioGrpc implements ServicioFechaNegocio {

    private final ContabilidadEodGrpcGrpc.ContabilidadEodGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioFechaNegocioGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = ContabilidadEodGrpcGrpc.newBlockingStub(canales.createChannel("contabilidad"));
        this.plazo = plazo;
    }

    @Override
    public LocalDate actual() {
        try {
            return LocalDate.parse(plazo.aplicar(stub).obtenerFechaNegocio(PeticionObtenerFechaNegocio.getDefaultInstance()).getFechaNegocio());
        } catch (StatusRuntimeException excepcion) {
            throw new ServicioNoDisponibleException("Contabilidad y EOD", excepcion);
        }
    }
}
