package com.grupob.banquito.recaudacion.archivo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CamposCsvTest {

    @Test
    void separaCamposSimplesYEntreComillas() {
        assertThat(CamposCsv.leer("a,\"b,c\",\"d\"\"e\",")).containsExactly("a", "b,c", "d\"e", "");
    }

    @Test
    void rechazaComillasSinCerrar() {
        assertThatThrownBy(() -> CamposCsv.leer("a,\"b")).isInstanceOf(IllegalArgumentException.class);
    }
}
