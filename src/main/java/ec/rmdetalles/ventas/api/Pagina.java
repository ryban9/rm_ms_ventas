package ec.rmdetalles.ventas.api;
import java.util.List;
import java.util.Map;
public record Pagina<T>(List<T> contenido,int numero,int tamano,long totalElementos,long totalPaginas,Map<String,Object> resumen) { }
