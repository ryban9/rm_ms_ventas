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
        @NotEmpty @Size(max=200) List<@Valid DetalleVentaRequest> detalles,
        Boolean aplicaIva,
        @Pattern(regexp="RETIRO|DOMICILIO") String tipoEntrega,
        @Size(max=120) String ciudadEntrega,
        @Size(max=500) String direccionEntrega,
        @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal costoEnvio,
        @Pattern(regexp="[a-f0-9]{64}") String cotizacionHuella) {}
