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
import java.time.LocalDate;

@Entity
@Table(name = "ordenesCobro", schema = "recaudacion")
class OrdenCobro extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idOrdenCobro")
    private Integer id;

    @Column(name = "numeroOperacion", nullable = false, updatable = false)
    private String numeroOperacion;

    @Column(name = "cedulaCliente", nullable = false, updatable = false)
    private String cedulaCliente;

    @Column(name = "numeroCuentaPrincipal", nullable = false, updatable = false)
    private String numeroCuentaPrincipal;

    @Column(name = "montoSolicitado", nullable = false, updatable = false)
    private BigDecimal montoSolicitado;

    @Column(name = "montoCobrado", nullable = false)
    private BigDecimal montoCobrado;

    @Column(name = "estado", nullable = false)
    private String estado;

    @Column(name = "fechaNegocio", nullable = false, updatable = false)
    private LocalDate fechaNegocio;

    @Column(name = "reintentoIntervaloMin", nullable = false)
    private Integer reintentoIntervaloMin;

    @Column(name = "siguienteIntentoEn")
    private Instant siguienteIntentoEn;

    @Column(name = "creadoEn", nullable = false, updatable = false)
    private Instant creadoEn;

    protected OrdenCobro() {
    }

    OrdenCobro(String numeroOperacion, String cedulaCliente, String numeroCuentaPrincipal, BigDecimal montoSolicitado,
               LocalDate fechaNegocio, Integer reintentoIntervaloMin) {
        this.numeroOperacion = numeroOperacion;
        this.cedulaCliente = cedulaCliente;
        this.numeroCuentaPrincipal = numeroCuentaPrincipal;
        this.montoSolicitado = montoSolicitado;
        this.montoCobrado = BigDecimal.ZERO;
        this.estado = "PENDIENTE";
        this.fechaNegocio = fechaNegocio;
        this.reintentoIntervaloMin = reintentoIntervaloMin;
        this.siguienteIntentoEn = Instant.now();
        this.creadoEn = Instant.now();
    }

    boolean abierta() {
        return estado.equals("PENDIENTE") || estado.equals("PARCIAL") || estado.equals("SIN_FONDOS");
    }

    BigDecimal montoPendiente() {
        return montoSolicitado.subtract(montoCobrado);
    }

    void registrarCobro(BigDecimal monto) {
        this.montoCobrado = montoCobrado.add(monto);
        if (montoCobrado.compareTo(montoSolicitado) >= 0) {
            this.estado = "COMPLETADA";
            this.siguienteIntentoEn = null;
        } else {
            this.estado = monto.signum() > 0 ? "PARCIAL" : "SIN_FONDOS";
            programarReintento();
        }
    }

    void programarReintento() {
        this.siguienteIntentoEn = Instant.now().plusSeconds(reintentoIntervaloMin * 60L);
    }

    void marcarFallida() {
        this.estado = "FALLIDA";
        this.siguienteIntentoEn = null;
    }

    void marcarConciliacion() {
        this.estado = "EN_CONCILIACION";
        this.siguienteIntentoEn = null;
    }

    Integer id() {
        return id;
    }

    String numeroOperacion() {
        return numeroOperacion;
    }

    String cedulaCliente() {
        return cedulaCliente;
    }

    String numeroCuentaPrincipal() {
        return numeroCuentaPrincipal;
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

    LocalDate fechaNegocio() {
        return fechaNegocio;
    }

    Integer reintentoIntervaloMin() {
        return reintentoIntervaloMin;
    }

    Instant siguienteIntentoEn() {
        return siguienteIntentoEn;
    }
}
