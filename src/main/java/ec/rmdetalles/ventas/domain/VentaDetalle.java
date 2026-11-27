package ec.rmdetalles.ventas.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "venta_detalles", schema = "rm_detalles")
public class VentaDetalle {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(name = "venta_id", nullable = false, updatable = false)
    private UUID ventaId;

    @Column(name = "producto_id", updatable = false)
    private UUID productoId;

    @Column(nullable = false, length = 300, updatable = false)
    private String descripcion;

    @Column(nullable = false, updatable = false)
    private int cantidad;

    @Column(
            name = "precio_unitario",
            nullable = false,
            precision = 12,
            scale = 2,
            updatable = false)
    private BigDecimal precioUnitario;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    protected VentaDetalle() {}

    public VentaDetalle(
            UUID negocioId,
            UUID ventaId,
            UUID productoId,
            String descripcion,
            int cantidad,
            BigDecimal precioUnitario) {
        this.negocioId = negocioId;
        this.ventaId = ventaId;
        this.productoId = productoId;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProductoId() {
        return productoId;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }
}
