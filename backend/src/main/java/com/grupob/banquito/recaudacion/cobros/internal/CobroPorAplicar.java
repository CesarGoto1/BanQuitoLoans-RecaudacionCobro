package com.grupob.banquito.recaudacion.cobros.internal;

import com.grupob.banquito.recaudacion.auditoria.RegistroAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cobrosPorAplicar", schema = "recaudacion")
class CobroPorAplicar extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCobroPorAplicar")
    private Integer id;

    @Column(name = "idTransaccionCuentas", nullable = false, updatable = false)
    private UUID idTransaccionCuentas;

    @Column(name = "idArchivoRegistro")
    private Integer idArchivoRegistro;

    @Column(name = "numeroOperacion", nullable = false)
    private String numeroOperacion;

    @Column(name = "montoConfirmado", nullable = false)
    private BigDecimal montoConfirmado;

    @Column(name = "estado", nullable = false)
    private String estado;

    @Column(name = "confirmadoEn", nullable = false)
    private Instant confirmadoEn;

    @Column(name = "aplicadoEn")
    private Instant aplicadoEn;

    protected CobroPorAplicar() {
    }

    CobroPorAplicar(UUID idTransaccionCuentas, Integer idArchivoRegistro, String numeroOperacion, BigDecimal montoConfirmado) {
        this.idTransaccionCuentas = idTransaccionCuentas;
        this.idArchivoRegistro = idArchivoRegistro;
        this.numeroOperacion = numeroOperacion;
        this.montoConfirmado = montoConfirmado;
        this.estado = "PENDIENTE";
        this.confirmadoEn = Instant.now();
    }

    void marcarAplicado() {
        this.estado = "APLICADO";
        this.aplicadoEn = Instant.now();
    }

    void marcarConciliacion() {
        this.estado = "CONCILIACION";
    }

    UUID idTransaccionCuentas() {
        return idTransaccionCuentas;
    }

    String numeroOperacion() {
        return numeroOperacion;
    }

    BigDecimal montoConfirmado() {
        return montoConfirmado;
    }

    String estado() {
        return estado;
    }

    Instant confirmadoEn() {
        return confirmadoEn;
    }
}
