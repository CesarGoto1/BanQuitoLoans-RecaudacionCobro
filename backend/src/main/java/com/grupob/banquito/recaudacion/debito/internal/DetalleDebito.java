package com.grupob.banquito.recaudacion.debito.internal;

import com.grupob.banquito.recaudacion.auditoria.RegistroAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "detallesDebito", schema = "recaudacion")
class DetalleDebito extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetalleDebito")
    private Integer id;

    @Column(name = "idIntento", nullable = false, updatable = false)
    private Integer idIntento;

    @Column(name = "numeroCuenta", nullable = false, updatable = false)
    private String numeroCuenta;

    @Column(name = "tipo", nullable = false, updatable = false)
    private String tipo;

    @Column(name = "montoCobrado", nullable = false, updatable = false)
    private BigDecimal montoCobrado;

    protected DetalleDebito() {
    }

    DetalleDebito(Integer idIntento, String numeroCuenta, String tipo, BigDecimal montoCobrado) {
        this.idIntento = idIntento;
        this.numeroCuenta = numeroCuenta;
        this.tipo = tipo;
        this.montoCobrado = montoCobrado;
    }

    Integer idIntento() {
        return idIntento;
    }

    String numeroCuenta() {
        return numeroCuenta;
    }

    String tipo() {
        return tipo;
    }

    BigDecimal montoCobrado() {
        return montoCobrado;
    }
}
