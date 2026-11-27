package ec.rmdetalles.ventas.api;

import ec.rmdetalles.ventas.domain.VentaDetalle;
import java.math.BigDecimal;
import java.util.UUID;

public record VentaDetalleResponse(
        UUID id,
        UUID productoId,
        String descripcion,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal totalLinea) {
    public static VentaDetalleResponse from(VentaDetalle d) {
        return new VentaDetalleResponse(
                d.getId(),
                d.getProductoId(),
                d.getDescripcion(),
                d.getCantidad(),
                d.getPrecioUnitario(),
                d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())));
    }
}
