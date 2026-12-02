package ec.rmdetalles.ventas.api;

import ec.rmdetalles.ventas.service.VentaPdfService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.UUID;

@RestController
public class VentaPdfController {
    private final VentaPdfService pdf;
    public VentaPdfController(VentaPdfService pdf){this.pdf=pdf;}
    @GetMapping(value="/api/v1/ventas/{id}/pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> obtener(@PathVariable UUID id)throws IOException{
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\"venta-"+id+".pdf\"")
                .body(pdf.generar(id));
    }
}
