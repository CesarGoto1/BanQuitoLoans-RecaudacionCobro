package com.grupob.banquito.recaudacion.publicacion.internal;

import com.grupob.banquito.recaudacion.grpc.RespuestaEfectividadCobro;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class ConsultaEfectividadCobro {

    private final JdbcClient jdbc;

    ConsultaEfectividadCobro(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    RespuestaEfectividadCobro consultar(LocalDate desde, LocalDate hasta) {
        RespuestaEfectividadCobro.Builder respuesta = RespuestaEfectividadCobro.newBuilder()
                .setFechaDesde(desde.toString())
                .setFechaHasta(hasta.toString());
        jdbc.sql("""
                        select count(*) as total,
                               count(*) filter (where "estado" = 'COMPLETADA') as completadas,
                               count(*) filter (where "estado" = 'PARCIAL') as parciales,
                               count(*) filter (where "estado" = 'SIN_FONDOS') as sinfondos,
                               count(*) filter (where "estado" = 'FALLIDA') as fallidas,
                               coalesce(sum("montoSolicitado"), 0) as exigible,
                               coalesce(sum("montoCobrado"), 0) as cobrado
                        from "recaudacion"."ordenesCobro"
                        where "fechaNegocio" between :desde and :hasta
                        """)
                .param("desde", desde).param("hasta", hasta)
                .query((fila, n) -> respuesta
                        .setOrdenesDebito(fila.getInt("total"))
                        .setOrdenesCompletadas(fila.getInt("completadas"))
                        .setOrdenesParciales(fila.getInt("parciales"))
                        .setOrdenesSinFondos(fila.getInt("sinfondos"))
                        .setOrdenesFallidas(fila.getInt("fallidas"))
                        .setMontoExigibleDebito(texto(fila.getBigDecimal("exigible")))
                        .setMontoCobradoDebito(texto(fila.getBigDecimal("cobrado"))))
                .single();
        jdbc.sql("""
                        select count(r.*) as total,
                               count(r.*) filter (where r."estado" = 'ACEPTADO') as aceptados,
                               coalesce(sum(r."monto") filter (where r."estado" = 'ACEPTADO'), 0) as monto
                        from "recaudacion"."registrosRecaudacion" r
                        join "recaudacion"."archivosRecaudacion" a on a."idArchivo" = r."idArchivo"
                        where a."fechaNegocio" between :desde and :hasta
                        """)
                .param("desde", desde).param("hasta", hasta)
                .query((fila, n) -> respuesta
                        .setRegistrosRecaudacion(fila.getInt("total"))
                        .setRegistrosAceptados(fila.getInt("aceptados"))
                        .setMontoRecaudacion(texto(fila.getBigDecimal("monto"))))
                .single();
        return respuesta.build();
    }

    private static String texto(BigDecimal valor) {
        return valor == null ? "0.00" : valor.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
