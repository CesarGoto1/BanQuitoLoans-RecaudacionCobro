package com.grupob.banquito.recaudacion.clientes;

import java.util.Optional;

public interface ServicioIdentidad {

    Optional<UsuarioIdentificado> validar(String cedula);
}
