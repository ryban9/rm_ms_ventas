# ventas-service

Servicio Spring Boot multiempresa para registrar ventas directas o asociadas a un pedido, guardar el detalle y consultar ventas. Usa el esquema existente `rm_detalles`; no crea ni modifica tablas.

## Requisitos

- Java 21 y Maven
- PostgreSQL/Supabase con `estructura_multiempresa_limpia.sql` aplicado
- Variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SUPABASE_ISSUER_URI`, `SUPABASE_JWK_SET_URI`
- Permisos `VENTAS_CONSULTAR` para GET y `VENTAS_REGISTRAR` para POST
- Configuración por negocio `ventas.descuento_maximo_porcentaje`, administrada e inicializada desde `configuracion-service`.

Puerto local: `8087`. Cada llamada requiere `Authorization: Bearer <access_token>` y `X-Negocio-Codigo` con el negocio actual. Los orígenes web deben estar habilitados en `frontends_negocio`.

## Endpoints

| Método | Ruta | Uso |
|---|---|---|
| GET | `/api/v1/ventas` | Listado de ventas del negocio |
| GET | `/api/v1/ventas/{id}` | Consultar una venta y sus líneas |
| POST | `/api/v1/ventas` | Registrar venta directa o vinculada a pedido |

Los métodos de pago y el límite de descuento se inicializan con `configuracion-service/src/main/resources/db/seed_ventas_defaults.sql`, que inserta los valores faltantes para los negocios activos.

El servidor calcula subtotal y total a partir de las líneas; valida cliente, pedido, productos y método de pago contra el negocio actual. El descuento es un importe monetario y se valida contra `ventas.descuento_maximo_porcentaje`. Para líneas asociadas a productos con `controla_stock=true`, descuenta stock con movimiento `SALIDA` y referencia a la venta, dentro de la misma transacción local de la base compartida. Si el stock no alcanza, devuelve 409 y no registra la venta. Las líneas personalizadas sin `productoId` no descuentan stock.

### Ejemplo de solicitud

```json
{
  "clienteId": "UUID_DEL_CLIENTE",
  "pedidoId": null,
  "metodoPago": "EFECTIVO",
  "descuento": 0,
  "observaciones": "Venta de prueba",
  "detalles": [
    {
      "productoId": "UUID_DEL_PRODUCTO",
      "descripcion": "Ramo de prueba",
      "cantidad": 2,
      "precioUnitario": 15.00
    }
  ]
}
```

`clienteId`, `pedidoId`, `metodoPago` y `productoId` pueden ser nulos cuando no correspondan; cada línea debe incluir descripción si no tiene producto asociado. El flujo de stock comparte la base de datos para mantener consistencia transaccional con la venta; por eso ventas escribe también en las tablas `inventario_productos` y `movimientos_productos`. Esta decisión mantiene el MVP consistente en el esquema actual, aunque una evolución hacia bases aisladas por servicio requerirá cambiarlo por integración vía API/eventos con compensación.
