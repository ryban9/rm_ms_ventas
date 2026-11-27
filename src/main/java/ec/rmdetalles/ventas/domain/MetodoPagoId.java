package ec.rmdetalles.ventas.domain;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class MetodoPagoId implements Serializable {
    private UUID negocioId;
    private String codigo;

    public MetodoPagoId() {}

    public MetodoPagoId(UUID n, String c) {
        negocioId = n;
        codigo = c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MetodoPagoId x)) return false;
        return Objects.equals(negocioId, x.negocioId) && Objects.equals(codigo, x.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(negocioId, codigo);
    }
}
