# Selección visible y vuelto — 2026-11-27

## Comportamiento

La selección en productos disponibles y carrito usa fondo azul fuerte, texto blanco en negrita y borde lateral. Se mantiene diferenciada cuando el foco pasa a Cantidad o Cobro. El nombre completo del producto seleccionado aparece sobre Cantidad.

El vuelto se muestra en un recuadro fijo junto al total, fuera del scroll. Se calcula mientras se escribe el efectivo. Enter actualiza el resultado y pasa el foco al recuadro; no guarda ni confirma la venta. Verde para vuelto o importe exacto; naranja para efectivo insuficiente, siempre acompañado de una etiqueta explícita. Sin importe aparece una instrucción; si el pago dividido es inválido se pide corregirlo. Se calcula solo sobre la parte en efectivo, tanto como primer medio como segundo, y se oculta al no usar efectivo o vaciar el carrito.

Se ajustaron altura del carrito y separaciones para conservar visible el campo de efectivo en la captura habitual de 1180×720. Los avisos de stock permanecen en el contenido del carrito y la confirmación de faltantes sigue vigente. En tamaños menores y pago dividido se conserva el desplazamiento.

## Evidencia

23 pruebas satisfactorias: FxmlLoadingTest (22) e IconLiteralTest (1). Incluyen selección CSS, nombre completo, 53.000 total / 55.000 recibido / 2.000 vuelto, faltante, importe exacto, efectivo vacío, división inválida, efectivo como primero y segundo medio, ocultar el resultado sin efectivo y Enter sin registrar venta. Se comprobaron límites del recuadro y botón de confirmar a 1180×720, 1024×640 y 900×560.

Captura final renderizada e inspeccionada: gestor/target/ui-review/sale-selected-and-change.png.

Compilación aislada bajo LOCALAPPDATA/demo/build-workspace/sale-change-20261127-222015. Se usó APPDATA de prueba y no se reemplazó target/classes de la sesión abierta. El JAR verificado se copió a gestor/target/gestor-1.0.2.jar para el lanzador estable. No se cerró la ventana existente ni se descartó su carrito. Es necesario reiniciar para ver los cambios; no se afirma validación interactiva de esa sesión ni de escalado real de Windows.

## Archivos

- gestor/src/main/java/pos/controller/NewSaleController.java
- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/main/resources/pos/styles.css
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/prompts/60-auditoria-usabilidad-interaccion.md
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- Este informe.