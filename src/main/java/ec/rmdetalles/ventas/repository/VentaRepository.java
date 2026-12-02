package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.domain.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VentaRepository extends JpaRepository<Venta, UUID> {
    List<Venta> findByNegocioIdOrderByFechaVentaDesc(UUID negocioId);

    Optional<Venta> findByIdAndNegocioId(UUID id, UUID negocioId);

    boolean existsByNegocioIdAndPedidoIdAndAnuladaFalse(UUID negocioId, UUID pedidoId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venta v where v.id=:id and v.negocioId=:negocio")
    Optional<Venta> bloquear(@Param("id") UUID id,@Param("negocio") UUID negocio);
}
