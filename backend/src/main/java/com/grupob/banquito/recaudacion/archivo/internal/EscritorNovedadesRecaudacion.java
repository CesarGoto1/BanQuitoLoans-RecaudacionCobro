package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.archivo.ResultadoArchivo;
import com.grupob.banquito.recaudacion.archivo.ResultadoRegistro;
import com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
class EscritorNovedadesRecaudacion {

    private static final Map<String, String> DESCRIPCIONES = Map.of(
            "REG-001", "Formato invalido",
            "REG-002", "Transaccion duplicada",
            "REG-003", "La operacion no existe",
            "REG-004", "La identificacion no corresponde al titular",
            "REG-005", "Monto invalido",
            "REG-006", "La operacion esta cancelada",
            "REG-007", "Sobrepago: el excedente se devuelve");

    void escribir(Path destino, ResultadoArchivo resultado, LocalDate fechaProceso) throws IOException {
        Files.createDirectories(destino.getParent());
        Path temporal = destino.resolveSibling(destino.getFileName() + ".tmp");
        Files.writeString(temporal, contenido(resultado, fechaProceso), StandardCharsets.UTF_8);
        Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
    }

    String contenido(ResultadoArchivo resultado, LocalDate fechaProceso) {
        String idArchivo = resultado.nombreArchivo().endsWith(".csv")
                ? resultado.nombreArchivo().substring(0, resultado.nombreArchivo().length() - 4)
                : resultado.nombreArchivo();
        StringBuilder salida = new StringBuilder();
        salida.append(String.join(",", "H", idArchivo, fechaProceso.toString(), resultado.estado(),
                texto(resultado.codigoError()))).append('\n');
        if (!"PROCESADO".equals(resultado.estado())) {
            return salida.toString();
        }
        List<ResultadoRegistro> registros = resultado.registros().stream()
                .sorted(Comparator.comparingInt(ResultadoRegistro::posicion))
                .toList();
        int aplicados = 0;
        int rechazados = 0;
        int duplicados = 0;
        BigDecimal montoTotal = BigDecimal.ZERO;
        BigDecimal montoAplicado = BigDecimal.ZERO;
        for (ResultadoRegistro registro : registros) {
            BigDecimal recibido = Objects.requireNonNullElse(registro.monto(), BigDecimal.ZERO);
            montoTotal = montoTotal.add(recibido);
            ResultadoAplicacion pago = "APLICADO".equals(registro.estado()) ? registro.aplicacion() : null;
            BigDecimal excedente = BigDecimal.ZERO;
            if (pago != null) {
                aplicados++;
                excedente = cero(pago.excedenteDevolver());
                montoAplicado = montoAplicado.add(recibido.subtract(excedente));
            } else if ("PENDIENTE".equals(registro.estado())) {
                aplicados++;
            } else if ("DUPLICADO".equals(registro.estado())) {
                duplicados++;
            } else {
                rechazados++;
                excedente = recibido;
            }
            salida.append(String.join(",", "D",
                    String.valueOf(registro.posicion()),
                    registro.uuidTransaccion() == null ? "" : registro.uuidTransaccion().toString(),
                    texto(registro.numeroOperacion()),
                    registro.estado(),
                    texto(registro.codigoRechazo()),
                    descripcion(registro),
                    monto(recibido),
                    monto(pago == null ? null : pago.aplicadoSeguro()),
                    monto(pago == null ? null : pago.aplicadoMora()),
                    monto(pago == null ? null : pago.aplicadoInteres()),
                    monto(pago == null ? null : pago.aplicadoCapital()),
                    monto(pago == null ? null : pago.aplicadoAnticipado()),
                    monto(excedente))).append('\n');
        }
        salida.append(String.join(",", "T",
                String.valueOf(registros.size()),
                String.valueOf(aplicados),
                String.valueOf(rechazados),
                String.valueOf(duplicados),
                monto(montoAplicado),
                monto(montoTotal.subtract(montoAplicado)))).append('\n');
        return salida.toString();
    }

    private String descripcion(ResultadoRegistro registro) {
        if ("PENDIENTE".equals(registro.estado())) {
            return "Pendiente de aplicar en Cartera";
        }
        String codigo = registro.codigoRechazo();
        return codigo == null ? "Pago aplicado" : DESCRIPCIONES.getOrDefault(codigo, codigo);
    }

    private String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private BigDecimal cero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private String monto(BigDecimal valor) {
        BigDecimal numero = cero(valor);
        return numero.scale() <= 2 ? numero.setScale(2, RoundingMode.UNNECESSARY).toPlainString() : numero.toPlainString();
    }
}
