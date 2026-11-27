package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.domain.VentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, UUID> {
    List<VentaDetalle> findByNegocioIdAndVentaIdOrderByIdAsc(UUID negocioId, UUID ventaId);
}
