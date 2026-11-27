package ec.rmdetalles.ventas.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record DetalleVentaRequest(
        UUID productoId,
        @Size(max = 300) String descripcion,
        @NotNull @Positive Integer cantidad,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioUnitario) {}
