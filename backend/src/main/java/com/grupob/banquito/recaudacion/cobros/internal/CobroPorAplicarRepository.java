package com.grupob.banquito.recaudacion.cobros.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CobroPorAplicarRepository extends JpaRepository<CobroPorAplicar, Integer> {

    Optional<CobroPorAplicar> findByIdTransaccionCuentas(UUID idTransaccionCuentas);

    boolean existsByIdTransaccionCuentas(UUID idTransaccionCuentas);

    List<CobroPorAplicar> findByEstadoOrderByConfirmadoEnAsc(String estado);
}
