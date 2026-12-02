package ec.rmdetalles.ventas.service;

import ec.rmdetalles.ventas.api.*;
import ec.rmdetalles.ventas.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.*;

@Service
public class CotizacionVentaService {
    private static final BigDecimal CERO=new BigDecimal("0.00"),MAXIMO=new BigDecimal("9999999999.99");
    private final PromocionVentaRepository promociones;
    private final ValidacionVentaRepository validacion;
    public CotizacionVentaService(PromocionVentaRepository promociones,ValidacionVentaRepository validacion){this.promociones=promociones;this.validacion=validacion;}

    public CotizacionVentaResponse calcular(UUID negocio,VentaRequest datos,BigDecimal tarifa) {
        var reglas=promociones.vigentes(negocio);
        var activos=promociones.activos(negocio,datos.detalles().stream().map(DetalleVentaRequest::productoId).filter(Objects::nonNull).toList());
        var aplicadas=new ArrayList<PromocionAplicadaResponse>();
        BigDecimal subtotal=CERO,promocional=CERO;
        StringBuilder firma=new StringBuilder(negocio.toString());
        for(var linea:datos.detalles()) {
            if(linea.productoId()!=null&&!activos.contains(linea.productoId()))
                throw error("No encontramos un producto activo de este negocio.");
            if(linea.productoId()==null&&(linea.descripcion()==null||linea.descripcion().isBlank()))throw error("Describe los detalles sin producto.");
            BigDecimal importe=linea.precioUnitario().multiply(BigDecimal.valueOf(linea.cantidad())).setScale(2,RoundingMode.UNNECESSARY);
            subtotal=subtotal.add(importe);
            firma.append('|').append(linea.productoId()).append(':').append(linea.cantidad()).append(':').append(linea.precioUnitario().setScale(2,RoundingMode.UNNECESSARY).toPlainString());
            var mejor=reglas.stream().filter(r->r.tipo().equals("DESCUENTO_PRODUCTOS")&&linea.productoId()!=null&&r.productos().contains(linea.productoId())).findFirst();
            if(mejor.isPresent()) {
                var r=mejor.get();BigDecimal ahorro=importe.multiply(r.porcentaje()).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);
                if(ahorro.signum()>0){promocional=promocional.add(ahorro);aplicadas.add(new PromocionAplicadaResponse(r.id(),linea.productoId(),r.titulo(),r.tipo(),r.porcentaje(),ahorro));}
            }
        }
        BigDecimal manual=datos.descuento()==null?CERO:datos.descuento().setScale(2,RoundingMode.UNNECESSARY);
        BigDecimal descuento=manual.add(promocional);
        if(descuento.compareTo(subtotal)>0)throw error("La suma del descuento manual y las promociones supera el subtotal.");
        BigDecimal maximo;
        try{maximo=new BigDecimal(validacion.descuentoMaximo(negocio).orElseThrow());if(maximo.signum()<0||maximo.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException();}
        catch(RuntimeException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"Revisa el porcentaje máximo de descuento del negocio.");}
        if(subtotal.signum()>0&&descuento.multiply(new BigDecimal("100")).compareTo(subtotal.multiply(maximo))>0)
            throw error("El descuento manual y la promoción sumados superan el máximo permitido para este negocio.");
        BigDecimal neto=subtotal.subtract(descuento);
        String tipo=datos.tipoEntrega()==null?"RETIRO":datos.tipoEntrega();
        String ciudad=tipo.equals("DOMICILIO")?normalizar(datos.ciudadEntrega()):null;
        BigDecimal envioBase=datos.costoEnvio()==null?CERO:datos.costoEnvio().setScale(2,RoundingMode.UNNECESSARY);
        if(tipo.equals("RETIRO")&&envioBase.signum()!=0)throw error("Una venta con retiro no debe tener un costo de envío.");
        if(tipo.equals("DOMICILIO")&&(ciudad==null||ciudad.isBlank()))throw error("Indica la ciudad de entrega.");
        boolean gratis=false;
        if(tipo.equals("DOMICILIO")) {
            for(var r:reglas)if(r.tipo().equals("ENVIO_GRATIS")&&Objects.equals(ciudad,normalizar(r.ciudad()))&&neto.compareTo(r.minimo())>0) {
                gratis=true;aplicadas.add(new PromocionAplicadaResponse(r.id(),null,r.titulo(),r.tipo(),null,envioBase));break;
            }
        }
        BigDecimal envio=gratis?CERO:envioBase,total=neto.add(envio);
        if(subtotal.compareTo(MAXIMO)>0||total.compareTo(MAXIMO)>0)throw error("Los importes superan el límite de la venta.");
        boolean iva=Boolean.TRUE.equals(datos.aplicaIva());
        BigDecimal base=iva?total.divide(BigDecimal.ONE.add(tarifa.movePointLeft(2)),2,RoundingMode.HALF_UP):total;
        BigDecimal impuesto=total.subtract(base);
        firma.append('|').append(manual).append('|').append(descuento).append('|').append(tipo).append('|').append(ciudad)
            .append('|').append(envioBase).append('|').append(envio).append('|').append(total).append('|').append(tarifa).append('|').append(iva);
        for(var r:aplicadas)firma.append('|').append(r.promocionId()).append(':').append(r.porcentaje()).append(':').append(r.monto());
        return new CotizacionVentaResponse(subtotal,manual,promocional,descuento,neto,tipo,ciudad,envioBase,envio,gratis,total,iva,tarifa,base,impuesto,List.copyOf(aplicadas),huella(firma.toString()));
    }

    private String normalizar(String valor){return valor==null?null:Normalizer.normalize(valor.trim(),Normalizer.Form.NFD).replaceAll("\\p{M}+","").toUpperCase(Locale.ROOT);}
    private String huella(String valor){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
    private ResponseStatusException error(String mensaje){return new ResponseStatusException(HttpStatus.BAD_REQUEST,mensaje);}
}
