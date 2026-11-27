package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, MetodoPagoId> {
    List<MetodoPago> findByNegocioIdAndActivoTrueOrderByNombreAsc(UUID negocioId);

    Optional<MetodoPago> findByNegocioIdAndCodigoAndActivoTrue(UUID negocioId, String codigo);
}
