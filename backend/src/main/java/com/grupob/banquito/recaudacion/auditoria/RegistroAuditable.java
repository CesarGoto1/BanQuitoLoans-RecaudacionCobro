package com.grupob.banquito.recaudacion.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.Instant;

@MappedSuperclass
public abstract class RegistroAuditable {

    private static final String USUARIO_SISTEMA = "SISTEMA";

    @Column(name = "usuarioCreacion", nullable = false, updatable = false)
    private String usuarioCreacion;

    @Column(name = "fechaCreacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(name = "usuarioModificacion")
    private String usuarioModificacion;

    @Column(name = "fechaModificacion")
    private Instant fechaModificacion;

    @PrePersist
    void alCrear() {
        if (usuarioCreacion == null) {
            usuarioCreacion = USUARIO_SISTEMA;
        }
        fechaCreacion = Instant.now();
    }

    @PreUpdate
    void alModificar() {
        usuarioModificacion = USUARIO_SISTEMA;
        fechaModificacion = Instant.now();
    }

    public Instant fechaCreacion() {
        return fechaCreacion;
    }
}
