package ec.rmdetalles.ventas.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record VentaRequest(
        UUID clienteId,
        UUID pedidoId,
        @Size(max = 20) String metodoPago,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal descuento,
        @Size(max = 5000) String observaciones,
        @NotEmpty List<@Valid DetalleVentaRequest> detalles) {}
