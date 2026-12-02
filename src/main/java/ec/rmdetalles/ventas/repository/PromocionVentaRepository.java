package ec.rmdetalles.ventas.repository;

import ec.rmdetalles.ventas.api.PromocionAplicadaResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;

@Repository
public class PromocionVentaRepository {
    public record Regla(UUID id,String titulo,String tipo,BigDecimal porcentaje,BigDecimal minimo,String ciudad,List<UUID> productos) { }
    private final JdbcTemplate jdbc;
    public PromocionVentaRepository(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public Set<UUID> activos(UUID negocio,Collection<UUID> productos){
        var ids=productos.stream().distinct().toList();if(ids.isEmpty())return Set.of();
        var parametros=new ArrayList<Object>();parametros.add(negocio);parametros.addAll(ids);
        return Set.copyOf(jdbc.queryForList("SELECT id FROM rm_detalles.productos WHERE negocio_id=? AND activo=TRUE AND id IN ("
            +String.join(",",Collections.nCopies(ids.size(),"?"))+")",UUID.class,parametros.toArray()));
    }

    public List<Regla> vigentes(UUID negocio) {
        return jdbc.query("""
            SELECT r.*,p.titulo,ARRAY(SELECT pp.producto_id FROM rm_detalles.promocion_venta_productos pp
              WHERE pp.negocio_id=r.negocio_id AND pp.promocion_id=r.promocion_id ORDER BY pp.producto_id) AS productos
            FROM rm_detalles.reglas_promocion_venta r
            JOIN rm_detalles.promociones_landing p ON p.id=r.promocion_id AND p.negocio_id=r.negocio_id
            LEFT JOIN rm_detalles.temporadas_landing t ON t.id=p.temporada_id AND t.negocio_id=p.negocio_id
            WHERE r.negocio_id=? AND r.activo=TRUE AND p.publicado=TRUE
              AND (p.permanente=TRUE OR (t.publicado=TRUE AND (now() AT TIME ZONE 'America/Guayaquil')::date BETWEEN t.desde AND t.hasta))
            ORDER BY r.porcentaje DESC NULLS LAST,r.promocion_id
            """,(rs,i)->new Regla(rs.getObject("promocion_id",UUID.class),rs.getString("titulo"),rs.getString("tipo"),
                rs.getBigDecimal("porcentaje"),rs.getBigDecimal("monto_minimo"),rs.getString("ciudad"),
                List.copyOf(Arrays.asList((UUID[])rs.getArray("productos").getArray()))),negocio);
    }

    public void guardar(UUID negocio,UUID venta,List<PromocionAplicadaResponse> aplicadas) {
        for(var p:aplicadas)jdbc.update("""
            INSERT INTO rm_detalles.venta_promociones_aplicadas(negocio_id,venta_id,promocion_id,producto_id,titulo,tipo,porcentaje,monto)
            VALUES(?,?,?,?,?,?,?,?)
            """,negocio,venta,p.promocionId(),p.productoId(),p.titulo(),p.tipo(),p.porcentaje(),p.monto());
    }

    public List<PromocionAplicadaResponse> aplicadas(UUID negocio,UUID venta) {
        return jdbc.query("SELECT * FROM rm_detalles.venta_promociones_aplicadas WHERE negocio_id=? AND venta_id=? ORDER BY creado_en,id",(rs,i)->
            new PromocionAplicadaResponse(rs.getObject("promocion_id",UUID.class),rs.getObject("producto_id",UUID.class),
                rs.getString("titulo"),rs.getString("tipo"),rs.getBigDecimal("porcentaje"),rs.getBigDecimal("monto")),negocio,venta);
    }
}
