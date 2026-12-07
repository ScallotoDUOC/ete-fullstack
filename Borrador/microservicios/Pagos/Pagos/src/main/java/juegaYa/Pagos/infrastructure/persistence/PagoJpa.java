package juegaYa.Pagos.infrastructure.persistence;

import juegaYa.Pagos.domain.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data JPA (base juegaya_pagos). Los nombres de método son consultas derivadas: dependen de los campos de Pago. */
interface PagoJpa extends JpaRepository<Pago, Integer> {
    Optional<Pago> findFirstByPedidoIdOrderByIdDesc(int pedidoId);
    boolean existsByCobroJti(String cobroJti);
}
