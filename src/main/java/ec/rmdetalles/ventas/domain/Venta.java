package ec.rmdetalles.ventas.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "ventas", schema = "rm_detalles")
public class Venta {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(name = "cliente_id", updatable = false)
    private UUID clienteId;

    @Column(name = "pedido_id", updatable = false)
    private UUID pedidoId;

    @Column(name = "registrado_por", updatable = false)
    private UUID registradoPor;

    @CreationTimestamp
    @Column(name = "fecha_venta", nullable = false, updatable = false)
    private OffsetDateTime fechaVenta;

    @Column(name = "metodo_pago", length = 20, updatable = false)
    private String metodoPago;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal descuento;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal total;
    @Column(name="descuento_manual",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal descuentoManual=BigDecimal.ZERO;
    @Column(name="descuento_promocional",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal descuentoPromocional=BigDecimal.ZERO;
    @Column(name="tipo_entrega",nullable=false,length=20,updatable=false)
    private String tipoEntrega="RETIRO";
    @Column(name="ciudad_entrega",length=120,updatable=false)
    private String ciudadEntrega;
    @Column(name="direccion_entrega",length=500,updatable=false)
    private String direccionEntrega;
    @Column(name="costo_envio_base",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal costoEnvioBase=BigDecimal.ZERO;
    @Column(name="costo_envio",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal costoEnvio=BigDecimal.ZERO;
    @Column(name="envio_gratis",nullable=false,updatable=false)
    private boolean envioGratis;

    @Column(name="aplica_iva",nullable=false,updatable=false)
    private boolean aplicaIva;
    @Column(name="tarifa_iva",nullable=false,precision=5,scale=2,updatable=false)
    private BigDecimal tarifaIva;
    @Column(name="base_imponible",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal baseImponible;
    @Column(name="importe_iva",nullable=false,precision=12,scale=2,updatable=false)
    private BigDecimal importeIva;
    @Column(nullable=false)
    private boolean anulada;
    @Column(name="anulada_en")
    private OffsetDateTime anuladaEn;
    @Column(name="anulada_por")
    private UUID anuladaPor;
    @Column(name="motivo_anulacion",length=500)
    private String motivoAnulacion;
    @Column(name="venta_origen_id")
    private UUID ventaOrigenId;

    @Column(columnDefinition = "text", updatable = false)
    private String observaciones;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    protected Venta() {}

    public Venta(
            UUID negocioId,
            UUID clienteId,
            UUID pedidoId,
            UUID usuarioId,
            String metodoPago,
            BigDecimal subtotal,
            BigDecimal descuento,
            BigDecimal total,
            String observaciones, boolean aplicaIva, BigDecimal tarifaIva,
            BigDecimal baseImponible, BigDecimal importeIva) {
        this.negocioId = negocioId;
        this.clienteId = clienteId;
        this.pedidoId = pedidoId;
        this.registradoPor = usuarioId;
        this.metodoPago = metodoPago;
        this.subtotal = subtotal;
        this.descuento = descuento;
        this.descuentoManual = descuento;
        this.total = total;
        this.observaciones = observaciones;
        this.aplicaIva=aplicaIva; this.tarifaIva=tarifaIva;
        this.baseImponible=baseImponible; this.importeIva=importeIva;
    }

    public UUID getId() {
        return id;
    }
    public void aplicarCondiciones(BigDecimal manual,BigDecimal promocional,String tipo,String ciudad,String direccion,
            BigDecimal envioBase,BigDecimal envio,boolean gratis){
        this.descuentoManual=manual;this.descuentoPromocional=promocional;
        this.tipoEntrega=tipo;this.ciudadEntrega=ciudad;
        this.direccionEntrega="DOMICILIO".equals(tipo)?direccion.trim():null;
        this.costoEnvioBase=envioBase;this.costoEnvio=envio;this.envioGratis=gratis;
    }
    public BigDecimal getDescuentoManual(){return descuentoManual;}
    public BigDecimal getDescuentoPromocional(){return descuentoPromocional;}
    public String getTipoEntrega(){return tipoEntrega;}
    public String getCiudadEntrega(){return ciudadEntrega;}
    public String getDireccionEntrega(){return direccionEntrega;}
    public BigDecimal getCostoEnvioBase(){return costoEnvioBase;}
    public BigDecimal getCostoEnvio(){return costoEnvio;}
    public boolean isEnvioGratis(){return envioGratis;}
    public boolean isAplicaIva(){return aplicaIva;}
    public boolean isAnulada(){return anulada;}
    public OffsetDateTime getAnuladaEn(){return anuladaEn;}
    public UUID getAnuladaPor(){return anuladaPor;}
    public String getMotivoAnulacion(){return motivoAnulacion;}
    public UUID getVentaOrigenId(){return ventaOrigenId;}
    public void anular(UUID usuario,String motivo){this.anulada=true;this.anuladaEn=OffsetDateTime.now();this.anuladaPor=usuario;this.motivoAnulacion=motivo;}
    public void vincularOrigen(UUID origen){this.ventaOrigenId=origen;}
    public BigDecimal getTarifaIva(){return tarifaIva;}
    public BigDecimal getBaseImponible(){return baseImponible;}
    public BigDecimal getImporteIva(){return importeIva;}

    public UUID getClienteId() {
        return clienteId;
    }

    public UUID getPedidoId() {
        return pedidoId;
    }

    public UUID getRegistradoPor() {
        return registradoPor;
    }

    public OffsetDateTime getFechaVenta() {
        return fechaVenta;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
}
