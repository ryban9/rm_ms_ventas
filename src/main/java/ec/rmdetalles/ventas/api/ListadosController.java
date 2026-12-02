package ec.rmdetalles.ventas.api;
import ec.rmdetalles.ventas.config.NegocioContext;
import ec.rmdetalles.ventas.service.PaginacionJdbc;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import ec.rmdetalles.ventas.service.VentaService;
@RestController
@Transactional(readOnly=true)
public class ListadosController {
private final PaginacionJdbc paginas;private final VentaService ventas;
public ListadosController(PaginacionJdbc paginas,VentaService ventas){this.paginas=paginas;this.ventas=ventas;}

@GetMapping("/api/v1/ventas/pagina")
public Pagina<VentaResponse> ventas(@RequestParam Map<String,String> consulta){
 var f=paginas.filtro("FROM rm_detalles.ventas v LEFT JOIN rm_detalles.clientes c ON c.id=v.cliente_id AND c.negocio_id=v.negocio_id","v.negocio_id=?",List.of(NegocioContext.getRequired()),consulta)
 .texto("v.id::text","v.pedido_id::text","c.nombres","v.observaciones").fechas("v.fecha_venta");
 if(f.valor("estado").equals("vigentes"))f.condicion("v.anulada=FALSE");if(f.valor("estado").equals("anuladas"))f.condicion("v.anulada=TRUE");
 if(!f.valor("pago").isEmpty()&&!f.valor("pago").equals("todos"))f.condicion("v.metodo_pago=?",f.valor("pago"));
 return f.pagina("v.id","v.fecha_venta DESC,v.id DESC",ventas::resumen,
 "coalesce(sum(v.total) FILTER(WHERE v.anulada=FALSE),0) AS \"totalVigente\"");
}
}
