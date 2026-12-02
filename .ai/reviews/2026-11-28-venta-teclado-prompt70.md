# Venta por teclado y prompt 70 — 2026-11-28

## Alcance y resultado

Continuación del cobro rápido: completar la búsqueda, selección y carga de cantidades sin mouse. Se creó además, a petición del usuario, el prompt reutilizable 70-optimizacion-ventas-teclado.md para futuros proyectos. Ese prompt toma las reglas de cada negocio y no introduce por defecto moneda, stock, hardware o cobro conectado.

## Mapa de interacción

| Estado | Acción | Resultado y foco |
|---|---|---|
| Búsqueda | Escribir y Enter | Espera únicamente los resultados vigentes |
| Coincidencia única | Resultado de Enter | Selecciona producto y pasa a cantidad |
| Varios resultados | Flechas | Cambia selección conservando el foco en la tabla |
| Producto elegido | Enter en tabla | Foco en cantidad y texto seleccionado |
| Cantidad válida | Enter | Agrega una sola vez y vuelve a buscar |
| Cantidad inválida | Enter | No agrega; conserva dato y foco para corregir |
| Peso | Elegir producto | Exige gramos; no inventa una cantidad |
| Búsqueda vacía o fallida | Enter | Conserva búsqueda; error permite reintentar |
| Desde venta | Ctrl+F | Usa el atajo existente de búsqueda |
| Carrito vacío | F4 | Explica qué falta y deja foco en buscar |
| Cobro pendiente | F4 | Enfoca el campo incompleto, sin guardar |
| Cobro no efectivo válido | F4 | Foco en Revisar cobro |
| Revisión ya abierta | F4 | Mantiene la revisión, sin confirmar |
| Cobro válido | Dos Enter separados / Esc | Conserva el flujo anterior de confirmación y corrección |

El clic en una fila también lleva a cantidad; encabezados y scrollbar no provocan ese salto. El texto de ayuda queda junto a la búsqueda. No se añadió una ventana de trabajo.

## Búsquedas y seguridad

Se limpian resultados al cambiar la consulta y se muestra el estado de carga. Enter pendiente solo puede elegir resultados de la generación actual. Las tareas canceladas o reemplazadas no pisan datos nuevos; una respuesta tardía no cambia el foco si el cajero fue al cobro. Los errores presentan reintento y no seleccionan una fila vieja. Se mantiene la protección contra Enter sostenido y las validaciones de pagos y guardado.

## Validación

FxmlLoadingTest + IconLiteralTest: 32 pruebas satisfactorias, sin errores ni omitidas. Tras ampliar los casos, dos pruebas focalizadas satisfactorias para búsqueda tardía y recorrido completo. Es la misma versión del código de producción; solo se ampliaron las comprobaciones. No se repitió la suite completa de servicios/base porque no se modificaron sus reglas.

Los casos nuevos despachan eventos JavaFX: nombre → varias coincidencias → flechas → cantidad → carrito → F4 → revisión → confirmación única, peso y cantidad inválida, F4 con medios divididos pendientes, búsqueda lenta que termina después de otra, foco conservado en efectivo, error y reintento, consulta sin resultados. Se utilizaron servicios controlados con latches para reproducir respuestas tardías y datos de prueba en APPDATA aislado.

Captura renderizada e inspeccionada: gestor/target/ui-review/keyboard-sale-review.png. Compilación fuera de la sesión abierta, en LOCALAPPDATA/demo/build-workspace/sale-keyboard-20261128-103747. JAR preparado en gestor/target/gestor-1.0.2.jar. No se cerró la aplicación, no se escribieron ventas de prueba en la base del negocio y no se sustituyó target/classes de una sesión activa.

Pendiente: reinicio para usar el JAR nuevo y verificación de comodidad con teclado físico y escalado de Windows. No se midió tiempo real de atención ni reducción porcentual de clics; los eventos automatizados no certifican rendimiento con todas las computadoras o periféricos.

## Archivos creados o modificados

- .ai/prompts/70-optimizacion-ventas-teclado.md (nuevo y reutilizable)
- .ai/README.md (enlace y uso del prompt)
- gestor/src/main/java/pos/controller/NewSaleController.java
- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- README.md
- Este informe.
