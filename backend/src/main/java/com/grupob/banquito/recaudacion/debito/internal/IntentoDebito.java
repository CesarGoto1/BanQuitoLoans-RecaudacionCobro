package com.grupob.banquito.recaudacion.debito.internal;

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
@Table(name = "intentosDebito", schema = "recaudacion")
class IntentoDebito extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idIntentoDebito")
    private Integer id;

    @Column(name = "idOrden", nullable = false, updatable = false)
    private Integer idOrden;

    @Column(name = "secuencia", nullable = false, updatable = false)
    private Integer secuencia;

    @Column(name = "idempotenciaKey", nullable = false, updatable = false)
    private String idempotenciaKey;

    @Column(name = "idTransaccionCuentas")
    private UUID idTransaccionCuentas;

    @Column(name = "montoSolicitado", nullable = false, updatable = false)
    private BigDecimal montoSolicitado;

    @Column(name = "montoCobrado", nullable = false)
    private BigDecimal montoCobrado;

    @Column(name = "estado", nullable = false)
    private String estado;

    @Column(name = "solicitadoEn", nullable = false, updatable = false)
    private Instant solicitadoEn;

    @Column(name = "respondidoEn")
    private Instant respondidoEn;

    protected IntentoDebito() {
    }

    IntentoDebito(Integer idOrden, Integer secuencia, String idempotenciaKey, BigDecimal montoSolicitado) {
        this.idOrden = idOrden;
        this.secuencia = secuencia;
        this.idempotenciaKey = idempotenciaKey;
        this.montoSolicitado = montoSolicitado;
        this.montoCobrado = BigDecimal.ZERO;
        this.estado = "ENVIADO";
        this.solicitadoEn = Instant.now();
    }

    void responder(String estado, UUID idTransaccionCuentas, BigDecimal montoCobrado) {
        this.estado = estado;
        this.idTransaccionCuentas = idTransaccionCuentas;
        this.montoCobrado = montoCobrado;
        this.respondidoEn = Instant.now();
    }

    void fallar(String estado) {
        this.estado = estado;
        this.respondidoEn = Instant.now();
    }

    Integer id() {
        return id;
    }

    Integer idOrden() {
        return idOrden;
    }

    Integer secuencia() {
        return secuencia;
    }

    UUID idTransaccionCuentas() {
        return idTransaccionCuentas;
    }

    BigDecimal montoSolicitado() {
        return montoSolicitado;
    }

    BigDecimal montoCobrado() {
        return montoCobrado;
    }

    String estado() {
        return estado;
    }

    Instant solicitadoEn() {
        return solicitadoEn;
    }
}
