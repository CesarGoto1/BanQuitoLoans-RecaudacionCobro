package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.auditoria.RegistroAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "archivosRecaudacion", schema = "recaudacion")
class ArchivoRecaudacion extends RegistroAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idArchivo")
    private Integer id;

    @Column(name = "nombreArchivo", nullable = false, updatable = false)
    private String nombreArchivo;

    @Column(name = "hashSha256", nullable = false, updatable = false)
    private String hashSha256;

    @Column(name = "fechaNegocio", nullable = false, updatable = false)
    private LocalDate fechaNegocio;

    @Column(name = "estadoArchivo", nullable = false)
    private String estadoArchivo;

    @Column(name = "recibidoEn", nullable = false, updatable = false)
    private Instant recibidoEn;

    @Column(name = "codigoError")
    private String codigoError;

    protected ArchivoRecaudacion() {
    }

    ArchivoRecaudacion(String nombreArchivo, String hashSha256, LocalDate fechaNegocio, String estadoArchivo,
                       String codigoError) {
        this.nombreArchivo = nombreArchivo;
        this.hashSha256 = hashSha256;
        this.fechaNegocio = fechaNegocio;
        this.estadoArchivo = estadoArchivo;
        this.codigoError = codigoError;
        this.recibidoEn = Instant.now();
    }

    void procesado() {
        this.estadoArchivo = "PROCESADO";
    }

    Integer id() {
        return id;
    }

    String nombreArchivo() {
        return nombreArchivo;
    }

    String estadoArchivo() {
        return estadoArchivo;
    }

    String codigoError() {
        return codigoError;
    }

    LocalDate fechaNegocio() {
        return fechaNegocio;
    }
}
