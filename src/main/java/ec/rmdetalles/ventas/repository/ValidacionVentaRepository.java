package ec.rmdetalles.ventas.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import ec.rmdetalles.ventas.domain.Venta;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ValidacionVentaRepository extends JpaRepository<Venta, UUID> {
    @Query(value="SELECT nombres FROM rm_detalles.clientes WHERE id=:id AND negocio_id=:n",nativeQuery=true)
    Optional<String> clienteNombre(@Param("id") UUID clienteId,@Param("n") UUID negocioId);
    @Query(value="SELECT valor #>> '{}' FROM rm_detalles.configuraciones_negocio WHERE negocio_id=:n AND clave='ventas.iva_porcentaje'",nativeQuery=true)
    Optional<String> ivaPorcentaje(@Param("n") UUID negocioId);
    @Query(
            value =
                    "SELECT EXISTS(SELECT 1 FROM rm_detalles.clientes c WHERE c.id=:id AND c.negocio_id=:n AND c.activo=TRUE)",
            nativeQuery = true)
    boolean clienteActivo(@Param("id") UUID id, @Param("n") UUID negocioId);

    @Query(
            value =
                    "SELECT EXISTS(SELECT 1 FROM rm_detalles.pedidos p WHERE p.id=:id AND p.negocio_id=:n)",
            nativeQuery = true)
    boolean pedidoExiste(@Param("id") UUID id, @Param("n") UUID negocioId);

    @Query(
            value =
                    "SELECT EXISTS(SELECT 1 FROM rm_detalles.productos p WHERE p.id=:id AND p.negocio_id=:n AND p.activo=TRUE)",
            nativeQuery = true)
    boolean productoActivo(@Param("id") UUID id, @Param("n") UUID negocioId);

    @Query(
            value =
                    "SELECT p.controla_stock FROM rm_detalles.productos p WHERE p.id=:id AND p.negocio_id=:n AND p.activo=TRUE",
            nativeQuery = true)
    Optional<Boolean> productoControlaStock(@Param("id") UUID id, @Param("n") UUID negocioId);

    @Query(
            value =
                    "SELECT valor #>> '{}' FROM rm_detalles.configuraciones_negocio WHERE negocio_id=:n AND clave='ventas.descuento_maximo_porcentaje'",
            nativeQuery = true)
    Optional<String> descuentoMaximo(@Param("n") UUID negocioId);
}
