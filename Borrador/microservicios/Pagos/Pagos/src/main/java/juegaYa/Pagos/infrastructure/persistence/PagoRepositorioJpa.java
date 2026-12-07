package juegaYa.Pagos.infrastructure.persistence;

import juegaYa.Pagos.application.port.PagoRepositorio;
import juegaYa.Pagos.domain.model.Pago;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Adaptador: implementa el puerto PagoRepositorio con Spring Data JPA. */
@Repository
class PagoRepositorioJpa implements PagoRepositorio {

    private final PagoJpa jpa;

    PagoRepositorioJpa(PagoJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Pago guardar(Pago pago) {
        return jpa.save(pago);
    }

    @Override
    public Optional<Pago> buscarPorId(int id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Pago> buscarUltimoDePedido(int pedidoId) {
        return jpa.findFirstByPedidoIdOrderByIdDesc(pedidoId);
    }

    @Override
    public boolean existeCobroJti(String jti) {
        return jpa.existsByCobroJti(jti);
    }
}
