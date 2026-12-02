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
    private final CotizacionVentaService cotizador;
    private final PromocionVentaRepository promociones;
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
            MovimientoProductoRepository mp,CotizacionVentaService cotizador,PromocionVentaRepository promociones) {
        this.cotizador=cotizador;this.promociones=promociones;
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
    public OpcionesVentaResponse opciones() {
        UUID negocio=NegocioContext.getRequired();
        BigDecimal maximo;
        try {
            maximo=new BigDecimal(validacion.descuentoMaximo(negocio).orElseThrow());
            if(maximo.signum()<0||maximo.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException();
        } catch(RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Revisa la configuración del descuento máximo de ventas para este negocio.");
        }
        return new OpcionesVentaResponse(metodos.findByNegocioIdAndActivoTrueOrderByNombreAsc(negocio).stream()
                .map(m->new OpcionesVentaResponse.Metodo(m.getCodigo(),m.getNombre())).toList(),maximo,
                validacion.ivaPorcentaje(negocio).isPresent()?tarifaIva(negocio):null);
    }

    private BigDecimal tarifaIva(UUID negocio) {
        try {
            BigDecimal tarifa=new BigDecimal(validacion.ivaPorcentaje(negocio).orElseThrow());
            if(tarifa.signum()<0||tarifa.compareTo(new BigDecimal("100"))>0||tarifa.stripTrailingZeros().scale()>2)throw new IllegalArgumentException();
            return tarifa.setScale(2);
        } catch(RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Configura un porcentaje de IVA válido en ventas.iva_porcentaje antes de desglosarlo.");
        }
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
    @Transactional(readOnly=true)
    public VentaResponse resumen(UUID id){
        UUID negocio=NegocioContext.getRequired();
        Venta venta=ventas.findByIdAndNegocioId(id,negocio).orElseThrow(()->new ResourceNotFoundException("No se encontró la venta."));
        return VentaResponse.from(venta,List.of(),nombreCliente(venta,negocio));
    }
    private String nombreCliente(Venta venta,UUID negocio){
        return venta.getClienteId()==null?null:validacion.clienteNombre(venta.getClienteId(),negocio).orElse(null);
    }

    @Transactional(readOnly=true)
    public CotizacionVentaResponse cotizar(VentaRequest r){
        UUID negocio=NegocioContext.getRequired();
        return cotizador.calcular(negocio,r,Boolean.TRUE.equals(r.aplicaIva())?tarifaIva(negocio):BigDecimal.ZERO.setScale(2));
    }

    public VentaResponse registrar(VentaRequest r) {
        UUID n = NegocioContext.getRequired();
        if (r.clienteId() != null && !validacion.clienteActivo(r.clienteId(), n))
            throw new ResourceNotFoundException(
                    "No se encontró un cliente activo en este negocio.");
        if (r.pedidoId() != null) {
            if (!validacion.pedidoExiste(r.pedidoId(), n))
                throw new ResourceNotFoundException("No se encontró el pedido en este negocio.");
            if (ventas.existsByNegocioIdAndPedidoIdAndAnuladaFalse(n, r.pedidoId()))
                throw new IllegalArgumentException("El pedido ya tiene una venta asociada.");
        }
        String metodo = limpiarCodigo(r.metodoPago());
        if (metodo != null && metodos.findByNegocioIdAndCodigoAndActivoTrue(n, metodo).isEmpty())
            throw new IllegalArgumentException(
                    "El método de pago no está activo para este negocio.");
        var cotizacion=cotizar(r);
        if(r.cotizacionHuella()!=null&&!r.cotizacionHuella().equals(cotizacion.huella()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Los importes o promociones cambiaron. Actualiza la cotización antes de guardar.");
        if(cotizacion.tipoEntrega().equals("DOMICILIO")){
            if(r.direccionEntrega()==null||r.direccionEntrega().isBlank())throw new IllegalArgumentException("Indica la dirección de entrega.");
            if(!cotizacion.envioGratis()&&r.costoEnvio()==null)throw new IllegalArgumentException("Ingresa la tarifa de entrega cuando no aplica envío gratis.");
        }
        BigDecimal subtotal = cotizacion.subtotal();
        List<VentaDetalle> nuevas = new ArrayList<>();
        for (DetalleVentaRequest d : r.detalles()) {
            String descripcion =
                    d.descripcion() == null || d.descripcion().isBlank()
                            ? null
                            : d.descripcion().trim();
            if (descripcion == null && d.productoId() == null)
                throw new IllegalArgumentException(
                        "La descripción es obligatoria cuando no se selecciona un producto.");
            if (descripcion == null) descripcion = "Producto " + d.productoId();
            BigDecimal precio = d.precioUnitario().setScale(2, RoundingMode.UNNECESSARY);

            nuevas.add(
                    new VentaDetalle(n, null, d.productoId(), descripcion, d.cantidad(), precio));
        }
        Venta venta=new Venta(n,r.clienteId(),r.pedidoId(),usuarioActual(),metodo,subtotal,cotizacion.descuento(),cotizacion.total(),
            limpiar(r.observaciones()),cotizacion.aplicaIva(),cotizacion.tarifaIva(),cotizacion.baseImponible(),cotizacion.importeIva());
        venta.aplicarCondiciones(cotizacion.descuentoManual(),cotizacion.descuentoPromocional(),cotizacion.tipoEntrega(),cotizacion.ciudadEntrega(),
            r.direccionEntrega(),cotizacion.costoEnvioBase(),cotizacion.costoEnvio(),cotizacion.envioGratis());
        ventas.saveAndFlush(venta);
        promociones.guardar(n,venta.getId(),cotizacion.promociones());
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
        for (DetalleVentaRequest linea : r.detalles().stream().filter(d->d.productoId()!=null)
                .sorted(Comparator.comparing(d->d.productoId().toString())).toList()) {
            if (linea.productoId() != null
                    && validacion.productoControlaStock(linea.productoId(), n).orElse(false))
                descontarStock(n, venta, linea, usuarioActual());
        }
        return respuesta(venta, n);
    }

    public VentaResponse anular(UUID id,String motivo) {
        UUID negocio=NegocioContext.getRequired();
        Venta venta=ventas.bloquear(id,negocio).orElseThrow(()->new ResourceNotFoundException("No se encontró la venta en este negocio."));
        anularInterno(venta,negocio,motivo);
        return respuesta(venta,negocio);
    }

    public VentaResponse corregir(UUID id,CorregirVentaRequest request) {
        UUID negocio=NegocioContext.getRequired();
        Venta original=ventas.bloquear(id,negocio).orElseThrow(()->new ResourceNotFoundException("No se encontró la venta en este negocio."));
        if(original.isAnulada())throw new ResponseStatusException(HttpStatus.CONFLICT,"La venta ya está anulada. Revisa su historial antes de continuar.");
        // Orden estable, compartido con registro y anulación, para bloquear los inventarios.
        Set<UUID> productos=new TreeSet<>(Comparator.comparing(UUID::toString));
        movimientosProducto.findByNegocioIdAndReferenciaTipoAndReferenciaId(negocio,"VENTA",id).forEach(m->productos.add(m.getProductoId()));
        request.venta().detalles().stream().filter(d->d.productoId()!=null)
                .filter(d->validacion.productoControlaStock(d.productoId(),negocio).orElse(false)).forEach(d->productos.add(d.productoId()));
        for(UUID producto:productos){inventarios.crearFilaSiFalta(negocio,producto);inventarios.bloquearPorNegocioYProducto(negocio,producto).orElseThrow();}
        anularInterno(original,negocio,request.motivo());
        ventas.flush();
        VentaResponse registrada=registrar(request.venta());
        Venta nueva=ventas.findByIdAndNegocioId(registrada.id(),negocio).orElseThrow();
        nueva.vincularOrigen(original.getId());ventas.saveAndFlush(nueva);
        return respuesta(nueva,negocio);
    }

    private void anularInterno(Venta venta,UUID negocio,String motivo) {
        if(venta.isAnulada())throw new ResponseStatusException(HttpStatus.CONFLICT,"La venta ya está anulada. El stock no se devolverá otra vez.");
        if(motivo==null||motivo.isBlank()||motivo.trim().length()>500)throw new IllegalArgumentException("Indica un motivo de hasta 500 caracteres.");
        UUID usuario=usuarioActual();
        if(usuario==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Inicia sesión para modificar la venta.");
        var movimientos=movimientosProducto.findByNegocioIdAndReferenciaTipoAndReferenciaId(negocio,"VENTA",venta.getId());
        Map<UUID,Long> cantidades=new TreeMap<>(Comparator.comparing(UUID::toString));
        for(var movimiento:movimientos){
            if(!"SALIDA".equals(movimiento.getTipoCodigo()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Revisa los movimientos originales de esta venta antes de anularla.");
            cantidades.merge(movimiento.getProductoId(),(long)movimiento.getCantidad(),Long::sum);
        }
        if(!cantidades.isEmpty()){
            var tipo=tiposMovimiento.findByNegocioIdAndCodigoAndActivoTrue(negocio,"ANULACION_VENTA")
                    .orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"Activa el tipo ANULACION_VENTA para devolver el stock."));
            if(tipo.getFactorStock()!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"ANULACION_VENTA debe sumar stock (factor +1).");
            for(var item:cantidades.entrySet()){
                inventarios.crearFilaSiFalta(negocio,item.getKey());
                var inventario=inventarios.bloquearPorNegocioYProducto(negocio,item.getKey()).orElseThrow();
                long nuevo=(long)inventario.getStockActual()+item.getValue();
                if(nuevo>Integer.MAX_VALUE||item.getValue()>Integer.MAX_VALUE)throw new ResponseStatusException(HttpStatus.CONFLICT,"La devolución supera el stock máximo permitido.");
                inventario.aplicarCambio(item.getValue().intValue());
                String detalle="Anulación de venta: "+motivo.trim();
                movimientosProducto.save(new MovimientoProducto(negocio,item.getKey(),"ANULACION_VENTA",item.getValue().intValue(),
                        detalle.substring(0,Math.min(240,detalle.length())),"ANULACION_VENTA",venta.getId(),usuario));
            }
        }
        venta.anular(usuario,motivo.trim());ventas.saveAndFlush(venta);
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
        return VentaResponse.from(v, ds,nombreCliente(v,n),promociones.aplicadas(n,v.getId()));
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
