package ec.rmdetalles.ventas.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public record CorregirVentaRequest(@NotBlank @Size(max=500) String motivo,@NotNull @Valid VentaRequest venta) { }
