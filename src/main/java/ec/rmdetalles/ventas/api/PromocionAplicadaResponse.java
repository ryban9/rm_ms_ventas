package ec.rmdetalles.ventas.api;

import java.math.BigDecimal;
import java.util.UUID;

public record PromocionAplicadaResponse(UUID promocionId,UUID productoId,String titulo,String tipo,BigDecimal porcentaje,BigDecimal monto) { }
