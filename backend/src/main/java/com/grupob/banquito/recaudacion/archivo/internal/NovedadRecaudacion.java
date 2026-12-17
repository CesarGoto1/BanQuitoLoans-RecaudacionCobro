package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.auditoria.RegistroAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "novedadesRecaudacion", schema = "recaudacion")
class NovedadRecaudacion extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idNovedad")
    private Integer id;

    @Column(name = "idArchivo", nullable = false, updatable = false)
    private Integer idArchivo;

    @Column(name = "totalRegistros", nullable = false, updatable = false)
    private Integer totalRegistros;

    @Column(name = "aceptados", nullable = false, updatable = false)
    private Integer aceptados;

    @Column(name = "rechazados", nullable = false, updatable = false)
    private Integer rechazados;

    @Column(name = "duplicados", nullable = false, updatable = false)
    private Integer duplicados;

    @Column(name = "montoTotal", nullable = false, updatable = false)
    private BigDecimal montoTotal;

    @Column(name = "generadoEn", nullable = false, updatable = false)
    private Instant generadoEn;

    protected NovedadRecaudacion() {
    }

    NovedadRecaudacion(Integer idArchivo, int aceptados, int rechazados, int duplicados, BigDecimal montoTotal) {
        this.idArchivo = idArchivo;
        this.totalRegistros = aceptados + rechazados + duplicados;
        this.aceptados = aceptados;
        this.rechazados = rechazados;
        this.duplicados = duplicados;
        this.montoTotal = montoTotal;
        this.generadoEn = Instant.now();
    }

    Integer idArchivo() {
        return idArchivo;
    }

    Integer aceptados() {
        return aceptados;
    }

    Integer rechazados() {
        return rechazados;
    }

    Integer duplicados() {
        return duplicados;
    }

    BigDecimal montoTotal() {
        return montoTotal;
    }
}
