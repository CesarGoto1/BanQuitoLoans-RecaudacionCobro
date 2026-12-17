package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.CuotaExigible;
import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.SolicitudAplicacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("simulado")
class ServicioCarteraSimulado implements ServicioCartera {

    private final Map<String, CuotaExigible> operaciones = new ConcurrentHashMap<>();
    private final Map<String, BigDecimal> exigibles = new ConcurrentHashMap<>();
    private final Map<UUID, ResultadoAplicacion> aplicados = new ConcurrentHashMap<>();

    ServicioCarteraSimulado() {
        registrar("OP-20261031-009101", "1711000073", "2200000001", "300.00");
        registrar("OP-20261031-009102", "1721000147", "2200000002", "5000.00");
        registrar("OP-20261031-009103", "1731000210", "2200000003", "100.00");
    }

    private void registrar(String numero, String cedula, String cuenta, String exigible) {
        operaciones.put(numero, new CuotaExigible(numero, cedula, cuenta, new BigDecimal(exigible)));
        exigibles.put(numero, new BigDecimal(exigible));
    }

    @Override
    public List<CuotaExigible> listarCuotasExigibles(LocalDate fechaNegocio) {
        List<CuotaExigible> resultado = new ArrayList<>();
        operaciones.values().stream()
                .sorted((a, b) -> a.numeroOperacion().compareTo(b.numeroOperacion()))
                .forEach(operacion -> {
                    BigDecimal pendiente = exigibles.get(operacion.numeroOperacion());
                    if (pendiente.signum() > 0) {
                        resultado.add(new CuotaExigible(operacion.numeroOperacion(), operacion.cedulaCliente(),
                                operacion.cuentaPrincipal(), pendiente));
                    }
                });
        return resultado;
    }

    @Override
    public synchronized ResultadoAplicacion aplicarCobro(SolicitudAplicacion solicitud) {
        ResultadoAplicacion previo = aplicados.get(solicitud.uuidTransaccion());
        if (previo != null) {
            return previo;
        }
        CuotaExigible operacion = operaciones.get(solicitud.numeroOperacion());
        if (operacion == null) {
            return rechazo("REG-003");
        }
        if (solicitud.cedulaCliente() != null && !solicitud.cedulaCliente().isBlank()
                && !solicitud.cedulaCliente().equals(operacion.cedulaCliente())) {
            return rechazo("REG-004");
        }
        BigDecimal pendiente = exigibles.get(operacion.numeroOperacion());
        BigDecimal aplicado = solicitud.monto().min(pendiente);
        BigDecimal excedente = solicitud.monto().subtract(aplicado);
        exigibles.put(operacion.numeroOperacion(), pendiente.subtract(aplicado));
        BigDecimal cero = BigDecimal.ZERO.setScale(2);
        ResultadoAplicacion resultado = new ResultadoAplicacion(true, excedente.signum() > 0 ? "REG-007" : null,
                cero, cero, aplicado.multiply(new BigDecimal("0.1")).setScale(2, java.math.RoundingMode.HALF_UP),
                aplicado.subtract(aplicado.multiply(new BigDecimal("0.1")).setScale(2, java.math.RoundingMode.HALF_UP)),
                cero, excedente);
        aplicados.put(solicitud.uuidTransaccion(), resultado);
        return resultado;
    }

    private ResultadoAplicacion rechazo(String codigo) {
        BigDecimal cero = BigDecimal.ZERO.setScale(2);
        return new ResultadoAplicacion(false, codigo, cero, cero, cero, cero, cero, cero);
    }
}
