package ec.rmdetalles.ventas.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "metodos_pago", schema = "rm_detalles")
@IdClass(MetodoPagoId.class)
public class MetodoPago {
    @Id
    @Column(name = "negocio_id", nullable = false)
    private UUID negocioId;

    @Id
    @Column(nullable = false, length = 20)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false)
    private boolean activo;

    protected MetodoPago() {}

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }
}
