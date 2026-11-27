package ec.rmdetalles.ventas.api;

import ec.rmdetalles.ventas.domain.Venta;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record VentaResponse(
        UUID id,
        UUID clienteId,
        UUID pedidoId,
        UUID registradoPor,
        OffsetDateTime fechaVenta,
        String metodoPago,
        BigDecimal subtotal,
        BigDecimal descuento,
        BigDecimal total,
        String observaciones,
        List<VentaDetalleResponse> detalles) {
    public static VentaResponse from(Venta v, List<VentaDetalleResponse> d) {
        return new VentaResponse(
                v.getId(),
                v.getClienteId(),
                v.getPedidoId(),
                v.getRegistradoPor(),
                v.getFechaVenta(),
                v.getMetodoPago(),
                v.getSubtotal(),
                v.getDescuento(),
                v.getTotal(),
                v.getObservaciones(),
                d);
    }
}
