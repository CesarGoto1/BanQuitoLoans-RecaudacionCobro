package com.grupob.banquito.recaudacion;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularidadTest {

    @Test
    void verificaLaEstructuraModular() {
        ApplicationModules.of(RecaudacionApplication.class).verify();
    }
}
