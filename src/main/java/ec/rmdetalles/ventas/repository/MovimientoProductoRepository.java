package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.domain.MovimientoProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MovimientoProductoRepository extends JpaRepository<MovimientoProducto, UUID> {
    List<MovimientoProducto> findByNegocioIdAndReferenciaTipoAndReferenciaId(UUID negocioId,String referenciaTipo,UUID referenciaId);
    List<MovimientoProducto> findByNegocioIdAndProductoIdOrderByCreadoEnDesc(
            UUID negocioId, UUID productoId);
}
