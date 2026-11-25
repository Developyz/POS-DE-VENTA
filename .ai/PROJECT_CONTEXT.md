# Contexto del proyecto

Este archivo reúne las decisiones funcionales, visuales y técnicas
de POS DE JAVA. Las reglas marcadas como propuestas deben confirmarse
antes de implementar el flujo correspondiente.

## Información general

- Proyecto: POS DE JAVA
- Nombre técnico actual de la aplicación: `demo`
- Título visible actual: `demo - POS`
- Nombre comercial definitivo: pendiente
- Proveedor: com.develo
- Versión objetivo: 1.0.2
- Idioma: español
- Plataforma inicial: Windows, en una sola computadora
- Moneda: guaraní paraguayo (PYG)
- Dominio: punto de venta para una tienda de alimentos y juguetes

## Alcance de la primera versión

La tienda vende postres, sándwiches, otros alimentos dulces y salados,
y juguetes. El sistema permite administrar el catálogo, registrar
ventas, imprimir tickets y gestionar devoluciones parciales.

El control de stock y la apertura, el cierre y el arqueo de caja
quedan fuera de la primera versión. El código de producto, el lector
de códigos de barras y la facturación quedan para una etapa posterior.

## Módulos

### Productos

- Crear, editar, buscar y desactivar productos.
- Registrar nombre, categoría, precio de venta y estado.
- Usar categorías como Postres, Salados y Juguetes.
- Buscar productos activos por nombre al armar una venta.

### Nueva venta

- Agregar productos al carrito y ajustar cantidades.
- Mostrar el precio unitario, el subtotal por línea y el total.
- Registrar el cobro en efectivo, por transferencia o con tarjeta.
- Permitir pagar con un solo medio o dividir el total entre dos.
- Mostrar el vuelto sobre la parte asignada a efectivo.
- Confirmar y guardar la venta antes de imprimir el ticket.

### Historial y devoluciones

- Buscar ventas por fecha o número de ticket.
- Consultar productos, cantidades, precios y pagos de cada venta.
- Abrir una venta y seleccionar qué productos y cantidades devolver.
- Registrar fecha, motivo, importe y medio de cada reembolso.
- Mantener la venta original y mostrar las devoluciones asociadas.
- Reimprimir el ticket desde el historial.

### Ticket interno

- Incluir nombre de la tienda, número de ticket, fecha y hora.
- Mostrar productos, cantidades, precios unitarios, subtotales y total.
- Mostrar el desglose por medio de pago y el vuelto cuando corresponda.
- Si falla la impresión, conservar la venta y permitir reintentar.
- Confirmar el tipo de impresora y el ancho de papel antes de definir
  el formato final.
 - Diseñar el ticket para una impresora térmica de 58 mm.
- Mostrar el peso y el precio por kilogramo en los productos
  vendidos por peso.
- Permitir vista previa y reimpresión desde el historial.
- Mientras no haya impresora, validar el diseño en la vista previa.
  Cuando se elija el modelo, probar el ancho imprimible real
  y la impresión en Windows.
- Si falla la impresión, conservar la venta y permitir reintentar.
- La facturación queda como ampliación futura.

### Configuración

- Configurar los datos de la tienda y las preferencias de impresión.
- Permitir crear y restaurar copias de respaldo de la información.
- Permitir elegir entre tema claro y oscuro.

## Reglas de negocio

- Una venta requiere al menos un producto y cantidades positivas.
- La suma de los importes aplicados debe ser igual al total de la venta.
- El efectivo entregado puede superar la parte pagada en efectivo.
  La diferencia es el vuelto y el importe aplicado a la venta permanece igual.
- Guardar la venta, sus detalles y sus pagos en una única transacción
  de base de datos.
- Conservar el nombre y el precio unitario aplicados en cada detalle
  de venta, aunque posteriormente se modifique el producto.
- La suma de cantidades devueltas por línea no puede superar la
  cantidad vendida. El importe se calcula con el precio original.
- Desactivar un producto lo retira de las ventas nuevas y conserva
  su información en el historial.
- Registrar los cobros en el POS. El procesamiento de transferencias
  y pagos con tarjeta se realiza por fuera de la aplicación.

## Entidades principales

- Producto y Categoría.
- Venta y Detalle de venta.
- Pago de venta. Cada registro guarda un medio y su importe.
- Devolución y Detalle de devolución.
- Configuración de la tienda.

## Diseño visual

- Priorizar la rapidez para buscar, agregar y cobrar productos.
- Mantener el total y la acción de cobro visibles en Nueva venta.
- Navegación principal: Nueva venta, Productos, Historial y Configuración.
- Usar JavaFX, FXML, CSS e iconos Ikonli.

## Decisiones técnicas

- Arquitectura: MVC + capa de servicios + repositorios DAO.
- Persistencia: SQLite mediante JDBC, con migraciones Flyway.
- Archivo de base de datos: `%APPDATA%\demo\pos_tienda.db` en Windows.
- Paquete base actual: `pos`.
- Empaquetado: jlink + jpackage.
- Actualizaciones: canal estable mediante GitHub Releases.
- La verificación de actualizaciones debe ejecutarse sin bloquear
  la aplicación. Las ventas y el historial funcionan sin Internet.

## Estado actual de implementación

- Versión actual: 1.0.2. El MSI se generó y el inicio de la interfaz fue
  verificado.
- Las vistas están en `gestor/src/main/resources/pos/`; la aplicación carga
  `primary.fxml` al iniciar.
- Los controladores de pantalla están en el paquete `pos`, mientras que
  `pos/controller/` contiene `AppController`, actualmente sin referencias.
- Los paquetes de negocio y persistencia son `model`, `service`, `repository`
  y `database`.
- Las migraciones Flyway están en `gestor/src/main/resources/db/migration/`.
- La suite verificada en esta versión tiene 16 pruebas.
- El nombre técnico aún es `demo`; cambiarlo requiere actualizar nombre de
  paquete, rutas de datos, configuración de jpackage y documentación.

El historial y los pendientes conocidos se registran en
`DEVELOPMENT_HISTORY.md`.



  ## Productos y unidades de venta

- Cada producto se configura para venderse por unidad o por peso.
- Los productos por unidad tienen precio unitario y aceptan
  cantidades enteras positivas.
- Los productos por peso tienen precio por kilogramo. El vendedor
  ingresa manualmente el peso en gramos al cargar la venta.
- El detalle de venta conserva la modalidad, la cantidad o el peso,
  el precio aplicado y el subtotal cobrado.
- Para productos por peso, calcular el subtotal multiplicando
  el precio por kilogramo por los gramos y dividiendo entre 1.000.
  Redondear el resultado al guaraní más cercano, con los empates
  hacia arriba.

## Devoluciones parciales y reembolsos

- Desde el historial, abrir la venta original y seleccionar
  los productos y la cantidad o el peso que se devuelve.
- Calcular el importe a partir del precio original de la línea.
  Tener en cuenta las devoluciones anteriores para evitar que
  las cantidades, los pesos o los importes superen lo vendido.
- Si se devuelve lo que queda de una línea, reembolsar su saldo
  pendiente para compensar diferencias de redondeo.
- Permitir un medio por reembolso: efectivo o transferencia,
  según lo acordado con el cliente. Los medios de la venta
  original se conservan en el historial.
- Registrar el reembolso después de entregar el efectivo
  o confirmar la transferencia. Guardar la venta asociada,
  la fecha y hora, el motivo, el importe y el medio utilizado.
  Para transferencia, permitir una referencia opcional.
- Guardar la devolución, sus detalles y el reembolso juntos
  en una única transacción de base de datos.
- Mostrar el total original, el total reembolsado y el importe
  neto de la venta en el historial.

## Ticket interno

- Diseñar el ticket para una impresora térmica de 58 mm.
- Mostrar el peso y el precio por kilogramo en los productos
  vendidos por peso.
- Permitir vista previa y reimpresión desde el historial.
- Mientras no haya impresora, validar el diseño en la vista previa.
  Cuando se elija el modelo, probar el ancho imprimible real
  y la impresión en Windows.
- Si falla la impresión, conservar la venta y permitir reintentar.
- La facturación queda como ampliación futura.

# Notas especiales

Priorizar experiencia de usuario, rapidez de captura de movimientos y claridad visual.

La aplicación debe sentirse moderna y cercana a una aplicación comercial lista para distribución.
