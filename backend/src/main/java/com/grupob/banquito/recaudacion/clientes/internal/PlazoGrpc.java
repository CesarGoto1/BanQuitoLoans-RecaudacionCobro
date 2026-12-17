package com.grupob.banquito.recaudacion.clientes.internal;

import java.util.concurrent.TimeUnit;
import io.grpc.stub.AbstractStub;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class PlazoGrpc {

    private final long segundos;

    PlazoGrpc(@Value("${recaudacion.grpc.plazo-segundos}") long segundos) {
        this.segundos = segundos;
    }

    <T extends AbstractStub<T>> T aplicar(T stub) {
        return stub.withDeadlineAfter(segundos, TimeUnit.SECONDS);
    }
}
