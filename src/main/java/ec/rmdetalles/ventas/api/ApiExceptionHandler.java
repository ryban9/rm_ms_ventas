package ec.rmdetalles.ventas.api;

import ec.rmdetalles.ventas.service.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail notFound(ResourceNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "No encontrado", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "Solicitud no válida", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException e) {
        String d =
                e.getBindingResult().getFieldErrors().stream()
                        .map(x -> x.getField() + ": " + x.getDefaultMessage())
                        .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, "Error de validación", d);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail status(ResponseStatusException e) {
        return problem(
                HttpStatus.valueOf(e.getStatusCode().value()),
                "Venta no permitida",
                e.getReason() == null
                        ? "La operación de venta no puede aplicarse."
                        : e.getReason());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException e) {
        return problem(
                HttpStatus.CONFLICT,
                "Conflicto de datos",
                "La venta infringe una restricción de integridad o ya existe una venta para ese pedido.");
    }

    private ProblemDetail problem(HttpStatus s, String t, String d) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(s, d);
        p.setTitle(t);
        p.setType(URI.create("about:blank"));
        return p;
    }
}
