# Ticket automático y precios legibles — 28/11/2026

## Decisión y alcance

Por petición explícita del usuario, al confirmar y guardar una venta se abre automáticamente su ticket en la misma ventana. Esta decisión sustituye el flujo anterior que dejaba la vista previa solo bajo demanda. Se mantienen revisión y confirmación con dos pulsaciones separadas de Enter, validaciones de pagos y advertencias de stock.

La impresión sigue siendo voluntaria: Imprimir ticket abre el diálogo existente. Nueva venta o Esc vuelve al mismo formulario de venta, con carrito y pago limpios y foco en Buscar. Último ticket permanece disponible para recuperar el comprobante. El foco inicial de la vista previa se deja en su contenedor, evitando que el Enter de cobro active la impresión.

La venta y sus movimientos se guardan antes de abrir la vista previa. Si falla la apertura se informa que la venta está guardada y se conserva acceso por Último ticket e Historial; un fallo de impresión no debe tratarse como un cobro pendiente. No se cambió la lógica de impresión ni de transacciones.

## Claridad del ticket

Aplicados los prompts 60 y 80. Antes, una unidad mostraba precio unitario y subtotal idénticos, sin separación suficiente. Ahora una unidad muestra «1 und.» y su importe una sola vez, alineado a la derecha. Varias unidades conservan cantidad × precio y subtotal. Peso conserva gramos, precio por kg y subtotal. Nombre, número, fecha, total, desglose de medios, efectivo recibido y vuelto se conservan; no se altera ningún importe.

## Matriz y comprobaciones

| Acción o estado | Resultado | Evidencia |
| --- | --- | --- |
| Primer Enter | Revisa, sin guardar ni abrir ticket | Prueba JavaFX |
| Segundo Enter separado | Guarda una sola venta y abre el comprobante correspondiente | Prueba JavaFX y 20 ventas simuladas |
| Enter sostenido/repetido | No duplica ventas | Regresión y simulación |
| Esc en ticket | Vuelve al formulario limpio, sin imprimir | Prueba JavaFX |
| Nueva venta/regreso | Recupera formulario y foco de búsqueda, sin repetir venta | Simulación de jornada |
| Último ticket | Permite recuperar la vista previa | Prueba y simulación |
| Pago incompleto/fallo de escritura | No abre un ticket de una venta no guardada; conserva borrador | Regresión y simulación |
| Una unidad / varias / peso | Total correcto y descripción apropiada | Asunciones por cada venta simulada y capturas inspeccionadas |
| Impresión física | Pendiente con impresora del negocio | No ejecutada |

Suite completa con jornada habilitada: 100 pruebas, 99 satisfactorias y una foto opcional omitida. Simulación: 20 ventas, bruto 255.000 Gs; tres devoluciones por 12.000 Gs; neto 243.000 Gs, sin diferencias de pagos, vuelto o existencias. Las pruebas usan SQLite en target/final-data de una compilación aislada. No se modificaron datos reales ni se cerró la instancia abierta.

Durante implementación se corrigió una recuperación de foco demasiado general que interfería con F4 tras consultar el catálogo. El foco ahora se restaura específicamente al volver del ticket. Los montajes de prueba aislados se actualizaron para incluir el contexto de navegación real; las pruebas anteriores que exigían no abrir la vista previa se adaptaron a la nueva decisión.

Capturas inspeccionadas: apertura automática con una unidad, varias unidades, peso y dos productos. Evidencia en `gestor/target/automatic-ticket-review` y `gestor/target/ui-review/automatic-ticket-preview.png`.

## Archivos

- `gestor/src/main/java/pos/controller/NewSaleController.java`: apertura después del guardado y recuperación ante fallo de vista previa.
- `gestor/src/main/java/pos/App.java`: foco neutral en vista previa y búsqueda al regresar.
- `gestor/src/main/java/pos/controller/TicketPreviewController.java`: Esc y presentación de cantidades/importes.
- `gestor/src/test/java/pos/FxmlLoadingTest.java` y `ShiftSimulation.java`: navegación, formato y no duplicación.
- `README.md`, contexto e historial: política vigente. Prompt 60 generalizado para respetar la política de apertura acordada por cada proyecto.

JAR preparado en gestor/target/gestor-1.0.2.jar. Se verá al cerrar normalmente y volver a iniciar el sistema. No se reemplazan clases de una sesión abierta. Quedan impresión física, escala de Windows y comodidad con teclado del cajero por validar manualmente.
