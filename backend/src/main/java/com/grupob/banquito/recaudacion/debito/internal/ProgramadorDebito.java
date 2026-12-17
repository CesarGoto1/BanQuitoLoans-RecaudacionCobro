package com.grupob.banquito.recaudacion.debito.internal;

import com.grupob.banquito.recaudacion.clientes.ServicioFechaNegocio;
import com.grupob.banquito.recaudacion.debito.ServicioDebitoPreventivo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ProgramadorDebito {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ProgramadorDebito.class);

    private final ServicioDebitoPreventivo debitos;
    private final ServicioFechaNegocio fechaNegocio;

    ProgramadorDebito(ServicioDebitoPreventivo debitos, ServicioFechaNegocio fechaNegocio) {
        this.debitos = debitos;
        this.fechaNegocio = fechaNegocio;
    }

    @Scheduled(cron = "${recaudacion.debito.programacion}")
    void ejecutarDiario() {
        try {
            debitos.ejecutar(fechaNegocio.actual());
        } catch (RuntimeException excepcion) {
            REGISTRO.error("Falló el débito preventivo programado", excepcion);
        }
    }

    @Scheduled(fixedDelayString = "${recaudacion.debito.reintentos-cada}", initialDelayString = "${recaudacion.debito.reintentos-cada}")
    void reintentar() {
        try {
            debitos.reintentar(fechaNegocio.actual());
        } catch (RuntimeException excepcion) {
            REGISTRO.error("Falló el reintento de débitos", excepcion);
        }
    }
}
