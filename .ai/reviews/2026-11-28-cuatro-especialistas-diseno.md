# Cuatro especialistas y coordinación — legibilidad — 28/11/2026

## Equipo aplicado

El usuario solicitó cuatro especialistas más el coordinador. Se reunieron las cuatro revisiones en tandas; el coordinador integró cambios y verificaciones para evitar ediciones simultáneas de los mismos archivos.

| Especialista | Trabajo realizado |
| --- | --- |
| Diseño UX/UI — diseno_ux_ui | Revisó reglas y capturas; propuso agrupación, jerarquía y comportamiento compacto; inspeccionó y aprobó las capturas finales dentro del alcance descrito. |
| Ventas y cobro — ventas_usabilidad | Propuso Producto con nombre, cantidad y precio, y Subtotal separado; indicó validaciones de selección, Enter/F4 y regreso del ticket. |
| Catálogo e inventario — catalogo_usabilidad | Revisó estados vacíos, nombres completos y redundancias de modalidad; propuso conservar la unidad dentro del precio. |
| Historial y tickets — historial_usabilidad | Diagnosticó la regla CSS contradictoria y la compresión de dinero; propuso medir textos de datos ya cargados y conservar desplazamiento para cifras excepcionales. |
| Coordinación | Eligió la composición agrupada, implementó, ejecutó pruebas aisladas, inspeccionó resultados e integró el informe. |

Los agentes realizaron revisión de código/capturas; no tocaron la base real ni ejecutaron cobros. La implementación y las pruebas se centralizaron. No son procesos que queden trabajando indefinidamente.

## Cambios implementados

### Carrito

Dos columnas visuales: Producto y Subtotal. Producto conserva nombre completo y, debajo, cantidad/peso con precio por unidad o kilogramo. Se retiran las columnas visuales separadas que repetían esos datos; el modelo y sus cálculos no cambian. La fila se adapta a la altura del texto. El nombre seleccionado en búsqueda también conserva su altura preferida.

El importe reserva un ancho calculado con el texto formateado, fuente de selección y margen. Se alinea a la derecha. Se conserva selección clara al mover foco fuera de la tabla. La altura disponible de la tabla aumenta para mostrar una fila larga completa; el formulario de cobro sigue en su área desplazable y F4 lo revela.

### Historial

Se unifica la regla de ancho mínimo del panel de ventas a 350 px, eliminando el mínimo posterior de 260 que comprimía importes. Ticket y fecha comparten una celda de dos líneas; Total y Neto tienen columnas separadas con ancho reservado. La fecha sigue visible y se conservan sus filtros; ya no aparece un encabezado independiente de Fecha en la presentación agrupada.

Las tarjetas Total original/Reembolsado/Neto se redistribuyen con FlowPane cuando no caben en una fila. Ver ticket conserva el ancho de su etiqueta. Los importes excepcionales pueden necesitar desplazamiento horizontal dentro de la tabla en vez de convertirse en puntos suspensivos.

### Catálogo

Nombre y categoría admiten varias líneas. Precio reserva ancho para sus dígitos y unidad. Estado conserva un mínimo legible. La columna Modalidad se retira de la presentación por redundante: el precio ya indica por unidad o por kilogramo; el dato y la edición de modalidad permanecen.

El estado vacío usa la etiqueta existente, sin otro botón ni párrafo: No hay coincidencias / No hay productos activos / Todavía no hay productos, según búsqueda y filtro de inactivos. Los dos últimos son textos de orientación de sus estados; no implican otra consulta ni se muestran si hay filas.

### Reutilización

Nuevo componente `pos.ui.TableReadability`: celdas con texto envuelto y altura según contenido/fuente/ancho/padding, cálculo de ancho monetario y distribución flexible con respaldo horizontal. No utiliza tamaños absolutos para posicionar controles ni reduce la fuente para hacer caber datos.

## Matriz de acciones y evidencia

| Tarea | Conservación y resultado | Evidencia |
| --- | --- | --- |
| Agregar/editar/quitar producto | Modelo y handlers intactos; cantidad y precio se leen junto al nombre | Regresión JavaFX, captura y jornada |
| Seleccionar y pasar a otro campo | Selección azul con texto blanco, nombre y detalle completos | Aserción de color, límites de fila y viewport; capturas |
| Cobrar | Dos Enter separados, validaciones y F4 intactos; ticket automático tras guardar | 20 ventas simuladas y regresión |
| Buscar/seleccionar venta | Ticket/fecha agrupados; dinero sin elisión en casos probados | Medición de texto real contra ancho de celda y capturas |
| Ver ticket / salir | Botón completo; apertura y retorno conservados | Regresión y captura |
| Productos e inactivos | Etiquetas de estado coherentes, precio/unidad y Estado legibles | Prueba de textos/búsqueda y captura cargada |
| Devolver | Operaciones, importes y casilla por producto sin cambio | Jornada con tres devoluciones y pruebas existentes |

## Verificación

- Suite completa durante esta ronda: 108 pruebas, 107 satisfactorias y una fotografía opcional omitida; cero errores y fallos.
- Tras los ajustes visuales finales: **47 pruebas JavaFX satisfactorias**, incluida jornada simulada y generación del JAR final.
- Jornada final: 20 ventas, bruto 255.000 Gs, tres devoluciones por 12.000 Gs y neto 243.000 Gs; pagos, vuelto y stock conciliados.
- Nuevas comprobaciones: anchos monetarios respecto al texto renderizado, fuente real de celda, nombre y detalle dentro de la fila y viewport, selección fuera de foco y capturas a 1180 × 720 y 900 × 560.
- El diseñador inspeccionó las capturas finales; el coordinador también las revisó. Se detectó y corrigió un recorte vertical que las primeras pruebas de cellData/altura de Label no capturaban.
- Base aislada final en target/visual-final-data de la compilación bajo LOCALAPPDATA/demo/build-workspace/four-specialists-20261128-162515. Datos del negocio intactos. Sin impresión física ni mediciones de productividad/contraste.

Evidencia: `gestor/target/four-specialists-review/four-cart-1180.png`, `four-cart-900.png`, `four-history-1180.png`, `four-history-900.png`, `four-products-900.png` y conciliación. Los casos monetarios capturados incluyen 5.000.000 Gs y nombres largos cercanos al límite permitido. No se garantiza desde esas capturas la legibilidad simultánea de cifras de cualquier longitud: hay respaldo horizontal.

## Pendientes explícitos

1. Tablas del detalle derecho de Historial: nombre, precio y subtotal siguen comprimidos en compacto. No están corregidas por esta ronda.
2. Lista de búsqueda de Nueva venta: algunos precios siguen recortados a 900. El carrito y total muestran el importe completo de los casos probados.
3. Una fila larga del carrito puede desplazar Cobro fuera del viewport inicial; F4/ScrollFocus conserva el acceso y está probado. No se afirma que todos los campos se vean simultáneamente sin desplazar.
4. Protección de cantidad/reingreso de devolución todavía sin Agregar y foco específico de sus errores, ya identificados en la ronda anterior.
5. Sesión con teclado físico, escala habitual de Windows e impresora real. La prueba de estados vacíos no sustituye verificar manualmente un catálogo realmente sin registros o solo con inactivos.

## Archivos

- Nuevo: `gestor/src/main/java/pos/ui/TableReadability.java`.
- Controladores: NewSaleController, ProductController, SaleHistoryController.
- Vistas: new-sale.fxml, products.fxml, history.fxml; estilos compartidos styles.css.
- Pruebas: FxmlLoadingTest; adaptación de búsqueda de una línea en ShiftSimulation a la presentación agrupada.
- Informe, contexto, historial y enlace en README.

JAR actualizado en gestor/target/gestor-1.0.2.jar. Debe iniciarse mediante el lanzador de copia estable después de cerrar normalmente la sesión anterior; no se forzó cierre ni se reemplazaron recursos dentro de una JVM abierta.
