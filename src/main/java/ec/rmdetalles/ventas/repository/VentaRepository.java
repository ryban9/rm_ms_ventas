package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.domain.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentaRepository extends JpaRepository<Venta, UUID> {
    List<Venta> findByNegocioIdOrderByFechaVentaDesc(UUID negocioId);

    Optional<Venta> findByIdAndNegocioId(UUID id, UUID negocioId);

    boolean existsByNegocioIdAndPedidoId(UUID negocioId, UUID pedidoId);
}
