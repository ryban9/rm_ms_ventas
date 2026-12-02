package ec.rmdetalles.ventas.api;

import ec.rmdetalles.ventas.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ventas")
public class VentaController {
    private final VentaService service;

    public VentaController(VentaService service) {
        this.service = service;
    }

    @GetMapping
    public List<VentaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public VentaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @GetMapping("/opciones")
    public OpcionesVentaResponse opciones() { return service.opciones(); }
    @PostMapping("/cotizar")
    public CotizacionVentaResponse cotizar(@Valid @RequestBody VentaRequest request){return service.cotizar(request);}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VentaResponse registrar(@Valid @RequestBody VentaRequest request) {
        return service.registrar(request);
    }
    @PostMapping("/{id}/anular")
    public VentaResponse anular(@PathVariable UUID id,@Valid @RequestBody AnularVentaRequest request){return service.anular(id,request.motivo());}
    @PostMapping("/{id}/corregir")
    public VentaResponse corregir(@PathVariable UUID id,@Valid @RequestBody CorregirVentaRequest request){return service.corregir(id,request);}
}
