package com.grupob.banquito.recaudacion.acceso.internal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AccesoRolInterceptor implements HandlerInterceptor {

    private static final String CABECERA_IDENTIFICACION = "X-Identificacion";
    private static final String CABECERA_ROL = "X-Rol";
    private static final String PREFIJO_ANALISTA = "/api/analista/";

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object manejador) {
        String identificacion = peticion.getHeader(CABECERA_IDENTIFICACION);
        RolUsuario rol = leerRol(peticion.getHeader(CABECERA_ROL));
        if (identificacion == null || !identificacion.trim().matches("[0-9]{10}") || rol == null) {
            throw new AccesoDenegadoException(HttpStatus.UNAUTHORIZED, "Sesión no válida",
                    "Debe iniciar sesión con una identificación de 10 dígitos y un rol válido.");
        }
        if (peticion.getRequestURI().startsWith(PREFIJO_ANALISTA) && rol != RolUsuario.ANALISTA) {
            throw new AccesoDenegadoException(HttpStatus.FORBIDDEN, "Acceso no permitido",
                    "Solo un analista puede usar este servicio.");
        }
        return true;
    }

    private RolUsuario leerRol(String rol) {
        if (rol == null) {
            return null;
        }
        return Arrays.stream(RolUsuario.values())
                .filter(valor -> valor.name().equalsIgnoreCase(rol.trim()))
                .findFirst()
                .orElse(null);
    }
}
