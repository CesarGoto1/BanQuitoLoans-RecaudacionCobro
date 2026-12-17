package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.ServicioIdentidad;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.UsuarioIdentificado;
import com.grupob.banquito.identidadacceso.grpc.IdentidadAccesoGrpcGrpc;
import com.grupob.banquito.identidadacceso.grpc.PeticionValidarUsuario;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.Optional;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
class ServicioIdentidadGrpc implements ServicioIdentidad {

    private final IdentidadAccesoGrpcGrpc.IdentidadAccesoGrpcBlockingStub stub;
    private final PlazoGrpc plazo;

    ServicioIdentidadGrpc(GrpcChannelFactory canales, PlazoGrpc plazo) {
        this.stub = IdentidadAccesoGrpcGrpc.newBlockingStub(canales.createChannel("identidad"));
        this.plazo = plazo;
    }

    @Override
    public Optional<UsuarioIdentificado> validar(String cedula) {
        try {
            var respuesta = plazo.aplicar(stub).validarUsuario(PeticionValidarUsuario.newBuilder().setCedula(cedula).build());
            return Optional.of(new UsuarioIdentificado(respuesta.getCedula(), respuesta.getNombre(),
                    respuesta.getRol(), respuesta.getActivo()));
        } catch (StatusRuntimeException excepcion) {
            Status.Code codigo = excepcion.getStatus().getCode();
            if (codigo == Status.Code.NOT_FOUND || codigo == Status.Code.INVALID_ARGUMENT) {
                return Optional.empty();
            }
            throw new ServicioNoDisponibleException("Identidad y Acceso", excepcion);
        }
    }
}
