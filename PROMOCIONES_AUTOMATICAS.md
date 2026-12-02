# Promociones y entrega en Ventas

La regla se administra en configuracion-service, dentro de **Temporadas y promociones → Editar → Aplicación automática en ventas**. Ventas consulta esa configuración y calcula los importes. El anuncio comercial y el precio anunciado no sustituyen a la regla numérica.

## Reglas acordadas

- Los descuentos promocional y manual se **suman**. Si el manual se ingresa como porcentaje, Angular lo convierte a dólares sobre el subtotal original de productos, como antes. La suma no puede superar el subtotal ni `ventas.descuento_maximo_porcentaje`.
- Si varias promociones de porcentaje coinciden en un producto, se elige la de mayor porcentaje, con identificador como desempate; no se suman entre sí. El manual sí se suma a la promoción elegida.
- Los porcentajes se calculan sobre el importe de cada línea (precio unitario por cantidad), con BigDecimal y redondeo HALF_UP a dos decimales.
- Se ingresa el precio unitario **sin descuentos** para evitar descontar dos veces un precio ya promocional.
- El envío gratis requiere entrega a domicilio, ciudad coincidente y total de productos **después de ambos descuentos** estrictamente superior al umbral. El costo del envío no ayuda a alcanzar ese umbral.
- En Quito, exactamente USD 30 no califica; USD 30,01 sí. La ciudad se normaliza sin distinguir mayúsculas/acentos, pero no se infiere a partir de una dirección ni de la provincia. El operador debe indicar el destino real.
- Cuando no aplica la promoción, se exige ingresar una tarifa de entrega; puede ser cero si el operador lo decide explícitamente. Cuando sí aplica, se cobra cero y se conserva la tarifa normal ingresada para el desglose.
- Retiro en el local no lleva tarifa de envío ni aplica promociones de entrega.
- Los precios y el costo de entrega ingresados son importes finales; el checkbox existente desglosa IVA incluido sobre el total. Sigue siendo un comprobante interno, sin emisión SRI.

Una regla solo aplica a anuncios publicados y reglas activas. Si es estacional, su temporada debe estar publicada y dentro de las fechas inclusivas de Ecuador. No depende de la prioridad visual del Hero: todas las reglas publicadas vigentes son candidatas. Los productos se asocian por UUID, siempre dentro del negocio; no se adivina elegibilidad por el nombre.

## Datos iniciales

`Supabase/012_promociones_automaticas_ventas.sql` incorpora las tablas de reglas/productos participantes y los snapshots de aplicaciones. Añade el desglose y la entrega a ventas. Los importes originales no se recalculan: el descuento anterior se registra como manual y el envío previo queda en cero.

Migración aplicada en Supabase el 1 de diciembre de 2026. Se verificaron sin cambios la cantidad de ventas y las sumas históricas de total y descuento. Para RMD quedaron activas las reglas:

- 5 % en FIR01 (Rosa roja individual), promoción de San Valentín.
- 5 % en RAFR01 (Ramos Eterno de flores rojas), su promoción de San Valentín.
- Entrega gratis en QUITO cuando los productos netos superen USD 30, promoción permanente.

La vigencia de San Valentín se conserva del 1 al 14 de febrero de 2027. No aplica antes o después. Su publicación y la de cada oferta siguen siendo necesarias. Para productos nuevos, hay que agregarlos a la regla desde el panel.

## API y vista previa

POST `/api/v1/ventas/cotizar`, autorizado para VENTAS_REGISTRAR o VENTAS_CORREGIR, usa VentaRequest y devuelve importes, promociones aplicadas y una huella. No crea ventas ni movimientos.

VentaRequest conserva los campos previos y agrega:

- `tipoEntrega`: RETIRO o DOMICILIO, RETIRO por defecto para clientes antiguos de la API.
- `ciudadEntrega`, `direccionEntrega`: datos explícitos de entrega. La dirección es obligatoria al registrar domicilio.
- `costoEnvio`: tarifa normal, antes de promociones; si no aplica envío gratis, no puede omitirse en domicilio.
- `cotizacionHuella`: opcional para compatibilidad; Angular la envía para comprobar que los importes confirmados siguen vigentes.

El backend siempre recalcula al guardar. Si la huella enviada no coincide, devuelve 409 para confirmar una cotización actualizada. No acepta totales calculados por el navegador. Los detalles se limitan a 200 por solicitud. La vista previa de Angular espera 350 ms y cancela consultas obsoletas.

Se guardan los importes y títulos de promociones aplicadas en la transacción de la venta y del stock. Cambiar una promoción después no cambia las ventas existentes. El detalle y el PDF leen estos snapshots. La anulación conserva los snapshots y devuelve existencias como antes. La corrección anula la original y registra una venta nueva con las reglas vigentes **hoy**, previa confirmación de sus importes.

Configuracion-service incorpora GET/PUT `/api/v1/configuracion/contenido/promociones/{id}/regla` y GET `/api/v1/configuracion/contenido/productos/pagina`, con CONFIGURACION_GESTIONAR. Quitar una regla no elimina snapshots históricos.

## Puesta en marcha y revisión

La migración debe estar aplicada antes de reiniciar ventas-service y configuracion-service con la nueva versión. Desplegar frontend y backend juntos; evitar registrar ventas con la versión anterior durante el cambio de esquema.

No se compilaron proyectos, ejecutaron pruebas ni iniciaron servicios por instrucción del usuario. Queda pendiente validar con los servicios actualizados: Quito con neto 30,00 y 30,01; otra ciudad; retiro; tarifa faltante; productos participantes/no participantes; fechas fuera/dentro de San Valentín; descuento manual acumulado y máximo; IVA incluido; correcciones/anulaciones; reglas y productos de otro negocio; modificación de regla entre cotización y registro; PDF y snapshots históricos.
