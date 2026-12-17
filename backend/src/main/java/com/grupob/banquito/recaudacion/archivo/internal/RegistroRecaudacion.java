package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.auditoria.RegistroAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "registrosRecaudacion", schema = "recaudacion")
class RegistroRecaudacion extends RegistroAuditable {

    private static final int LARGO_LINEA = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRegistro")
    private Integer id;

    @Column(name = "idArchivo", nullable = false, updatable = false)
    private Integer idArchivo;

    @Column(name = "secuencial", nullable = false, updatable = false)
    private Integer secuencial;

    @Column(name = "uuidTransaccion", updatable = false)
    private UUID uuidTransaccion;

    @Column(name = "numeroOperacion", updatable = false)
    private String numeroOperacion;

    @Column(name = "monto", nullable = false, updatable = false)
    private BigDecimal monto;

    @Column(name = "estado", nullable = false)
    private String estado;

    @Column(name = "codigoError")
    private String codigoError;

    @Column(name = "lineaCruda", updatable = false, length = LARGO_LINEA)
    private String lineaCruda;

    protected RegistroRecaudacion() {
    }

    RegistroRecaudacion(Integer idArchivo, RegistroRecaudacionLeido leido, String estado, String codigoError) {
        this.idArchivo = idArchivo;
        this.secuencial = leido.posicion();
        this.uuidTransaccion = leido.uuidTransaccion();
        this.numeroOperacion = leido.numeroOperacion() == null || leido.numeroOperacion().length() > 20
                ? null : leido.numeroOperacion();
        this.monto = leido.monto() == null || leido.monto().signum() < 0 || leido.monto().scale() > 2
                || leido.monto().compareTo(new BigDecimal("99999999.99")) > 0 ? BigDecimal.ZERO : leido.monto();
        this.estado = estado;
        this.codigoError = codigoError;
        this.lineaCruda = leido.lineaOriginal().length() > LARGO_LINEA
                ? leido.lineaOriginal().substring(0, LARGO_LINEA) : leido.lineaOriginal();
    }

    void rechazar(String codigo) {
        this.estado = "RECHAZADO";
        this.codigoError = codigo;
    }

    Integer id() {
        return id;
    }
}
