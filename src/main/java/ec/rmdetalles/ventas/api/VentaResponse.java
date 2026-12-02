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
        List<VentaDetalleResponse> detalles,
        boolean aplicaIva, BigDecimal tarifaIva, BigDecimal baseImponible, BigDecimal importeIva,
        boolean anulada, OffsetDateTime anuladaEn, UUID anuladaPor, String motivoAnulacion, UUID ventaOrigenId, String clienteNombre,
        BigDecimal descuentoManual,BigDecimal descuentoPromocional,String tipoEntrega,String ciudadEntrega,String direccionEntrega,
        BigDecimal costoEnvioBase,BigDecimal costoEnvio,boolean envioGratis,List<PromocionAplicadaResponse> promociones) {
    public static VentaResponse from(Venta v, List<VentaDetalleResponse> d) { return from(v,d,null); }
    public static VentaResponse from(Venta v, List<VentaDetalleResponse> d, String clienteNombre) {
        return from(v,d,clienteNombre,List.of());
    }
    public static VentaResponse from(Venta v,List<VentaDetalleResponse> d,String clienteNombre,List<PromocionAplicadaResponse> promociones) {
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
                d, v.isAplicaIva(), v.getTarifaIva(), v.getBaseImponible(), v.getImporteIva(),
                v.isAnulada(),v.getAnuladaEn(),v.getAnuladaPor(),v.getMotivoAnulacion(),v.getVentaOrigenId(),clienteNombre,
                v.getDescuentoManual(),v.getDescuentoPromocional(),v.getTipoEntrega(),v.getCiudadEntrega(),v.getDireccionEntrega(),
                v.getCostoEnvioBase(),v.getCostoEnvio(),v.isEnvioGratis(),promociones);
    }
}
