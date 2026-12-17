package com.grupob.banquito.recaudacion.clientes;

public record UsuarioIdentificado(String cedula, String nombre, String rol, boolean activo) {
}
