package ec.rmdetalles.ventas.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "ventas", schema = "rm_detalles")
public class Venta {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(name = "cliente_id", updatable = false)
    private UUID clienteId;

    @Column(name = "pedido_id", updatable = false)
    private UUID pedidoId;

    @Column(name = "registrado_por", updatable = false)
    private UUID registradoPor;

    @CreationTimestamp
    @Column(name = "fecha_venta", nullable = false, updatable = false)
    private OffsetDateTime fechaVenta;

    @Column(name = "metodo_pago", length = 20, updatable = false)
    private String metodoPago;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal descuento;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal total;

    @Column(columnDefinition = "text", updatable = false)
    private String observaciones;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    protected Venta() {}

    public Venta(
            UUID negocioId,
            UUID clienteId,
            UUID pedidoId,
            UUID usuarioId,
            String metodoPago,
            BigDecimal subtotal,
            BigDecimal descuento,
            BigDecimal total,
            String observaciones) {
        this.negocioId = negocioId;
        this.clienteId = clienteId;
        this.pedidoId = pedidoId;
        this.registradoPor = usuarioId;
        this.metodoPago = metodoPago;
        this.subtotal = subtotal;
        this.descuento = descuento;
        this.total = total;
        this.observaciones = observaciones;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClienteId() {
        return clienteId;
    }

    public UUID getPedidoId() {
        return pedidoId;
    }

    public UUID getRegistradoPor() {
        return registradoPor;
    }

    public OffsetDateTime getFechaVenta() {
        return fechaVenta;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
}
