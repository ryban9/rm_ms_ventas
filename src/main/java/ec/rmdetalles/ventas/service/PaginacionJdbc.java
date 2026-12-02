package ec.rmdetalles.ventas.service;
import ec.rmdetalles.ventas.api.Pagina;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;

@Component
public class PaginacionJdbc {
    private final JdbcTemplate jdbc;
    public PaginacionJdbc(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public Filtro filtro(String from,String where,List<Object> valores,Map<String,String> consulta){return new Filtro(from,where,valores,consulta);}
    public class Filtro {
        private final String from; private String where;
        private final List<Object> valores; private final Map<String,String> consulta;
        private final int numero,tamano;
        Filtro(String from,String where,List<Object> valores,Map<String,String> consulta){
            this.from=from;this.where=where;this.valores=new ArrayList<>(valores);this.consulta=consulta;
            numero=entero("pagina",0,0,100000);tamano=entero("tamano",20,1,50);
            if(consulta.getOrDefault("q","").length()>160)throw error("La búsqueda admite hasta 160 caracteres.");
        }
        private int entero(String clave,int defecto,int min,int max){
            try{int valor=Integer.parseInt(consulta.getOrDefault(clave,String.valueOf(defecto)));if(valor<min||valor>max)throw new IllegalArgumentException();return valor;}
            catch(RuntimeException ex){throw error("Parámetro de paginación no válido: "+clave);}
        }
        public String valor(String clave){return consulta.getOrDefault(clave,"").trim();}
        public Filtro condicion(String sql,Object... parametros){where+=" AND ("+sql+")";valores.addAll(Arrays.asList(parametros));return this;}
        public Filtro texto(String... columnas){
            String q=valor("q");if(q.isEmpty())return this;
            List<String> partes=new ArrayList<>();for(String columna:columnas){partes.add("position(lower(?) in lower(coalesce("+columna+",'')))>0");valores.add(q);}
            where+=" AND ("+String.join(" OR ",partes)+")";return this;
        }
        public Filtro uuid(String parametro,String columna){
            if(valor(parametro).isEmpty())return this;
            try{return condicion(columna+"=?",UUID.fromString(valor(parametro)));}catch(IllegalArgumentException ex){throw error("Identificador no válido: "+parametro);}
        }
        public Filtro fechas(String columna){
            try{
                LocalDate desde=valor("desde").isEmpty()?null:LocalDate.parse(valor("desde"));
                LocalDate hasta=valor("hasta").isEmpty()?null:LocalDate.parse(valor("hasta"));
                if(desde!=null&&hasta!=null&&desde.isAfter(hasta))throw error("La fecha inicial debe ser anterior o igual a la final.");
                ZoneId zona=ZoneId.of("America/Guayaquil");
                if(desde!=null)condicion(columna+">=?",desde.atStartOfDay(zona).toOffsetDateTime());
                if(hasta!=null)condicion(columna+"<?",hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime());
                return this;
            }catch(java.time.DateTimeException ex){throw error("Usa fechas válidas con formato AAAA-MM-DD.");}
        }
        public <T> Pagina<T> pagina(String id,String orden,Function<UUID,T> convertir,String agregados){
            Long total=jdbc.queryForObject("SELECT count(*) "+from+" WHERE "+where,Long.class,valores.toArray());
            List<Object> parametros=new ArrayList<>(valores);parametros.add(tamano);parametros.add((long)numero*tamano);
            var ids=jdbc.queryForList("SELECT "+id+" "+from+" WHERE "+where+" ORDER BY "+orden+" LIMIT ? OFFSET ?",UUID.class,parametros.toArray());
            Map<String,Object> resumen=agregados==null?Map.of():jdbc.queryForMap("SELECT "+agregados+" "+from+" WHERE "+where,valores.toArray());
            long cantidad=total==null?0:total;
            return new Pagina<>(ids.stream().map(convertir).toList(),numero,tamano,cantidad,(cantidad+tamano-1)/tamano,resumen);
        }
    }
    private static ResponseStatusException error(String mensaje){return new ResponseStatusException(HttpStatus.BAD_REQUEST,mensaje);}
}
