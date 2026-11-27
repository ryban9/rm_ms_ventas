package ec.rmdetalles.ventas.service;

import ec.rmdetalles.ventas.api.*;
import ec.rmdetalles.ventas.config.NegocioContext;
import ec.rmdetalles.ventas.domain.*;
import ec.rmdetalles.ventas.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
@Transactional
public class VentaService {
    private final VentaRepository ventas;
    private final VentaDetalleRepository detalles;
    private final MetodoPagoRepository metodos;
    private final ValidacionVentaRepository validacion;
    private final InventarioProductoRepository inventarios;
    private final TipoMovimientoProductoRepository tiposMovimiento;
    private final MovimientoProductoRepository movimientosProducto;

    public VentaService(
            VentaRepository v,
            VentaDetalleRepository d,
            MetodoPagoRepository m,
            ValidacionVentaRepository x,
            InventarioProductoRepository i,
            TipoMovimientoProductoRepository t,
            MovimientoProductoRepository mp) {
        ventas = v;
        detalles = d;
        metodos = m;
        validacion = x;
        inventarios = i;
        tiposMovimiento = t;
        movimientosProducto = mp;
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> listar() {
        UUID n = NegocioContext.getRequired();
        return ventas.findByNegocioIdOrderByFechaVentaDesc(n).stream()
                .map(v -> respuesta(v, n))
                .toList();
    }

    @Transactional(readOnly = true)
    public VentaResponse obtener(UUID id) {
        UUID n = NegocioContext.getRequired();
        return respuesta(
                ventas.findByIdAndNegocioId(id, n)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "No se encontró la venta en este negocio.")),
                n);
    }

    public VentaResponse registrar(VentaRequest r) {
        UUID n = NegocioContext.getRequired();
        if (r.clienteId() != null && !validacion.clienteActivo(r.clienteId(), n))
            throw new ResourceNotFoundException(
                    "No se encontró un cliente activo en este negocio.");
        if (r.pedidoId() != null) {
            if (!validacion.pedidoExiste(r.pedidoId(), n))
                throw new ResourceNotFoundException("No se encontró el pedido en este negocio.");
            if (ventas.existsByNegocioIdAndPedidoId(n, r.pedidoId()))
                throw new IllegalArgumentException("El pedido ya tiene una venta asociada.");
        }
        String metodo = limpiarCodigo(r.metodoPago());
        if (metodo != null && metodos.findByNegocioIdAndCodigoAndActivoTrue(n, metodo).isEmpty())
            throw new IllegalArgumentException(
                    "El método de pago no está activo para este negocio.");
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
        List<VentaDetalle> nuevas = new ArrayList<>();
        for (DetalleVentaRequest d : r.detalles()) {
            if (d.productoId() != null && !validacion.productoActivo(d.productoId(), n))
                throw new ResourceNotFoundException(
                        "No se encontró un producto activo en este negocio.");
            String descripcion =
                    d.descripcion() == null || d.descripcion().isBlank()
                            ? null
                            : d.descripcion().trim();
            if (descripcion == null && d.productoId() == null)
                throw new IllegalArgumentException(
                        "La descripción es obligatoria cuando no se selecciona un producto.");
            if (descripcion == null) descripcion = "Producto " + d.productoId();
            BigDecimal precio = d.precioUnitario().setScale(2, RoundingMode.UNNECESSARY);
            subtotal = subtotal.add(precio.multiply(BigDecimal.valueOf(d.cantidad())));
            nuevas.add(
                    new VentaDetalle(n, null, d.productoId(), descripcion, d.cantidad(), precio));
        }
        subtotal = subtotal.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal descuento =
                (r.descuento() == null ? BigDecimal.ZERO : r.descuento())
                        .setScale(2, RoundingMode.UNNECESSARY);
        if (descuento.compareTo(subtotal) > 0)
            throw new IllegalArgumentException("El descuento no puede superar el subtotal.");
        BigDecimal maximo;
        try {
            maximo =
                    new BigDecimal(
                            validacion
                                    .descuentoMaximo(n)
                                    .orElseThrow(
                                            () ->
                                                    new IllegalStateException(
                                                            "Falta configurar ventas.descuento_maximo_porcentaje para este negocio.")));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("La configuración de descuento máximo no es válida.");
        }
        if (maximo.signum() < 0 || maximo.compareTo(new BigDecimal("100")) > 0)
            throw new IllegalStateException(
                    "La configuración de descuento máximo debe estar entre 0 y 100.");
        BigDecimal porcentaje =
                subtotal.signum() == 0
                        ? (descuento.signum() == 0 ? BigDecimal.ZERO : new BigDecimal("100"))
                        : descuento
                                .multiply(new BigDecimal("100"))
                                .divide(subtotal, 6, RoundingMode.HALF_UP);
        if (porcentaje.compareTo(maximo) > 0)
            throw new IllegalArgumentException(
                    "El descuento supera el máximo permitido para este negocio.");
        Venta venta =
                ventas.saveAndFlush(
                        new Venta(
                                n,
                                r.clienteId(),
                                r.pedidoId(),
                                usuarioActual(),
                                metodo,
                                subtotal,
                                descuento,
                                subtotal.subtract(descuento),
                                limpiar(r.observaciones())));
        List<VentaDetalle> conVenta =
                nuevas.stream()
                        .map(
                                d ->
                                        new VentaDetalle(
                                                n,
                                                venta.getId(),
                                                d.getProductoId(),
                                                d.getDescripcion(),
                                                d.getCantidad(),
                                                d.getPrecioUnitario()))
                        .toList();
        detalles.saveAll(conVenta);
        for (DetalleVentaRequest linea : r.detalles()) {
            if (linea.productoId() != null
                    && validacion.productoControlaStock(linea.productoId(), n).orElse(false))
                descontarStock(n, venta, linea, usuarioActual());
        }
        return respuesta(venta, n);
    }

    private void descontarStock(
            UUID negocioId, Venta venta, DetalleVentaRequest linea, UUID usuarioId) {
        String codigo = "SALIDA";
        var tipo =
                tiposMovimiento
                        .findByNegocioIdAndCodigoAndActivoTrue(negocioId, codigo)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "No hay un tipo SALIDA activo para este negocio."));
        if (tipo.getFactorStock() != -1)
            throw new IllegalStateException(
                    "El tipo SALIDA debe tener factor de stock -1 para registrar ventas.");
        inventarios.crearFilaSiFalta(negocioId, linea.productoId());
        InventarioProducto inventario =
                inventarios
                        .bloquearPorNegocioYProducto(negocioId, linea.productoId())
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "No se pudo preparar el stock del producto."));
        long nuevo = (long) inventario.getStockActual() - linea.cantidad();
        if (nuevo < 0)
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente para el producto " + linea.productoId() + ".");
        inventario.aplicarCambio(-linea.cantidad());
        movimientosProducto.save(
                new MovimientoProducto(
                        negocioId,
                        linea.productoId(),
                        codigo,
                        linea.cantidad(),
                        "Venta registrada",
                        "VENTA",
                        venta.getId(),
                        usuarioId));
    }

    private VentaResponse respuesta(Venta v, UUID n) {
        List<VentaDetalleResponse> ds =
                detalles.findByNegocioIdAndVentaIdOrderByIdAsc(n, v.getId()).stream()
                        .map(VentaDetalleResponse::from)
                        .toList();
        return VentaResponse.from(v, ds);
    }

    private UUID usuarioActual() {
        var a = SecurityContextHolder.getContext().getAuthentication();
        if (a instanceof JwtAuthenticationToken j) {
            try {
                return UUID.fromString(j.getToken().getSubject());
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    private String limpiarCodigo(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private String limpiar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
