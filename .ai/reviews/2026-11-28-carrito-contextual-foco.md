# Carrito contextual y foco visible — 2026-11-28

## Alcance

Iteración de los prompts 60 (acciones y estados coherentes), 70 (operación con teclado) y 80 (revelación progresiva y poco texto). Se detectaron en código dos puntos concretos: controles de edición activos sin selección y foco de pago sin garantizar visibilidad dentro del scroll. Se corrigió además el tratamiento de límites monetarios del borrador al revisar la edición.

## Acciones y foco

| Estado | Acción | Resultado |
|---|---|---|
| Sin línea seleccionada | Intentar actualizar/quitar | Controles ocultos y deshabilitados; carrito intacto |
| Línea seleccionada | Enter | Campo de cantidad o gramos visible y con texto seleccionado |
| Edición inválida | Enter | Conserva la línea; enfoca el valor y muestra error local |
| Edición válida | Enter | Actualiza subtotal/total y vuelve al carrito |
| Valor sin confirmar | Esc | No aplica; limpia selección, cierra edición y retira su error |
| Línea seleccionada | Quitar | Elimina esa línea y no deja otra seleccionada automáticamente |
| Pago dividido fuera de vista | F4 | Enfoca y revela el control pendiente |
| Revisión de cobro | Esc | Conserva pagos y muestra el campo de corrección dentro del viewport |
| Dato demasiado grande | Agregar/actualizar | Rechaza antes de modificar líneas o total |
| Precio de catálogo desbordado | Revisar cobro | No guarda ni sustituye parcialmente el borrador |

ScrollFocus es un componente de UI reutilizable: solicita foco, selecciona el texto cuando corresponde y ajusta el desplazamiento. La segunda comprobación tras el layout solo ocurre si el control sigue enfocado, para no seguir al usuario cuando ya cambió de tarea.

Se conservaron la confirmación de dos Enter separados, los bloqueos monetarios, la advertencia de stock y la prevención de duplicados. No se añadieron mensajes permanentes; los atajos del carrito se incluyen únicamente en la ayuda opcional. El cambio de precios informa en una sola región y el contador usa línea/líneas.

## Verificación

mvn -o verify en copia aislada: BUILD SUCCESS. 99 pruebas totales, 98 correctas y una foto opcional omitida. Los cuatro casos nuevos cubren geometría real de controles JavaFX en ventana 900×560, edición/cancelación, botones sin selección, eliminación sin selección residual, desbordamiento individual y agregado y actualización de precios sin modificación parcial.

Después se ampliaron los casos de Esc con campo vacío y retirada de errores y se verificaron edición/cambio de precios: dos pruebas focalizadas satisfactorias. package generó el JAR final. git diff --check no reportó errores de espacios; permanece un aviso de finales de línea previo del pom.

Se inspeccionaron split-payment-visible-compact.png y cart-contextual-actions.png. En la ventana compacta, el campo de efectivo del segundo medio y su valor completo quedan dentro del viewport, con total y vuelto visibles. Las pruebas no certifican escalado real de Windows 125/150 %, periféricos o rendimiento humano. No se midieron tiempos ni porcentajes de ahorro.

Compilación: LOCALAPPDATA/demo/build-workspace/cart-focus-20261128-134050, con APPDATA de pruebas en su target/test-data. No se modificaron datos reales ni recursos de la instancia abierta; no se cerró la aplicación. JAR preparado en gestor/target/gestor-1.0.2.jar; requiere reinicio. No se generó un instalador nuevo.

## Archivos creados o modificados

- gestor/src/main/java/pos/ui/ScrollFocus.java (nuevo)
- gestor/src/main/java/pos/controller/NewSaleController.java
- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- README.md
- Este informe.
