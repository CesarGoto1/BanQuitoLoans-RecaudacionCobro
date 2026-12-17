package com.grupob.banquito.recaudacion.debito;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumenDebito(LocalDate fechaNegocio, int ordenesCreadas, int ordenesProcesadas, int completadas,
                            int parciales, int sinFondos, int enConciliacion, int fallidas,
                            BigDecimal montoSolicitado, BigDecimal montoCobrado) {
}
