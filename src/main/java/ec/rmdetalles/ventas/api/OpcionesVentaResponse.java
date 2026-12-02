package ec.rmdetalles.ventas.api;

import java.math.BigDecimal;
import java.util.List;

public record OpcionesVentaResponse(List<Metodo> metodosPago, BigDecimal descuentoMaximoPorcentaje, BigDecimal ivaPorcentaje) {
    public record Metodo(String codigo, String nombre) { }
}
