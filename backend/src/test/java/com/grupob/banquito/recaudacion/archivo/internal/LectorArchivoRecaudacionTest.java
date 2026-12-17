package com.grupob.banquito.recaudacion.archivo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class LectorArchivoRecaudacionTest {

    private static final String DETALLE_1 =
            "D,1,11111111-1111-4111-8111-111111111111,OP-20261031-009102,1721000147,500.00,2026-10-31T09:00:00,WEB,ref1";
    private static final String DETALLE_2 =
            "D,2,22222222-2222-4222-8222-222222222222,OP-20261031-009103,1731000210,0.00,2026-10-31T09:01:00,VEN,ref2";
    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private final LectorArchivoRecaudacion lector = new LectorArchivoRecaudacion(new ValidadorRegistroRecaudacion());

    @Test
    void leeUnArchivoValidoYMarcaElRegistroConMontoInvalido() {
        ArchivoRecaudacionLeido archivo = lector.leer("REC_20261031_001.csv", archivo(DETALLE_1 + "\n" + DETALLE_2, "500.00"), FECHA);

        assertThat(archivo.registros()).hasSize(2);
        assertThat(archivo.registros().get(0).codigoRechazo()).isNull();
        assertThat(archivo.registros().get(0).monto()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(archivo.registros().get(1).codigoRechazo()).isEqualTo("REG-005");
    }

    @Test
    void rechazaUnNombreInvalido() {
        assertThatThrownBy(() -> lector.leer("recaudacion.csv", archivo(DETALLE_1, "500.00"), FECHA))
                .isInstanceOfSatisfying(ArchivoRecaudacionInvalidoException.class,
                        excepcion -> assertThat(excepcion.codigo()).isEqualTo("ARC-001"));
    }

    @Test
    void rechazaUnArchivoDeOtraFechaDeNegocio() {
        assertThatThrownBy(() -> lector.leer("REC_20261031_001.csv", archivo(DETALLE_1, "500.00"), FECHA.plusDays(1)))
                .isInstanceOfSatisfying(ArchivoRecaudacionInvalidoException.class,
                        excepcion -> assertThat(excepcion.codigo()).isEqualTo("ARC-007"));
    }

    @Test
    void rechazaUnHashAlterado() {
        byte[] contenido = archivo(DETALLE_1, "500.00");
        String texto = new String(contenido, StandardCharsets.UTF_8).replace("ref1", "ref9");

        assertThatThrownBy(() -> lector.leer("REC_20261031_001.csv", texto.getBytes(StandardCharsets.UTF_8), FECHA))
                .isInstanceOfSatisfying(ArchivoRecaudacionInvalidoException.class,
                        excepcion -> assertThat(excepcion.codigo()).isEqualTo("ARC-005"));
    }

    @Test
    void rechazaUnTotalDeControlQueNoCoincide() {
        assertThatThrownBy(() -> lector.leer("REC_20261031_001.csv", archivo(DETALLE_1, "999.00"), FECHA))
                .isInstanceOfSatisfying(ArchivoRecaudacionInvalidoException.class,
                        excepcion -> assertThat(excepcion.codigo()).isEqualTo("ARC-004"));
    }

    private byte[] archivo(String detalles, String total) {
        int cantidad = detalles.split("\n").length;
        String hash = hash(detalles);
        String contenido = "H,REC_20261031_001,2026-10-31,2026-10-31T10:00:00," + cantidad + "," + total + "\n"
                + detalles + "\nT," + cantidad + "," + total + "," + hash + "\n";
        return contenido.getBytes(StandardCharsets.UTF_8);
    }

    private String hash(String detalles) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(detalles.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception excepcion) {
            throw new IllegalStateException(excepcion);
        }
    }
}
