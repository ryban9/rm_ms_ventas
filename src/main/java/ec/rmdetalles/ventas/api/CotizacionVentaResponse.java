package ec.rmdetalles.ventas.api;

import java.math.BigDecimal;
import java.util.List;

public record CotizacionVentaResponse(BigDecimal subtotal,BigDecimal descuentoManual,BigDecimal descuentoPromocional,
        BigDecimal descuento,BigDecimal totalProductos,String tipoEntrega,String ciudadEntrega,
        BigDecimal costoEnvioBase,BigDecimal costoEnvio,boolean envioGratis,
        BigDecimal total,boolean aplicaIva,BigDecimal tarifaIva,BigDecimal baseImponible,BigDecimal importeIva,
        List<PromocionAplicadaResponse> promociones,String huella) { }
