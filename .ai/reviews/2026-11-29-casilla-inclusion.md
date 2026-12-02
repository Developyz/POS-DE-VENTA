# Inclusión de productos: casilla inequívoca — 29/11/2026

## Diagnóstico y corrección

Se revisó el caso con los cuatro especialistas. El azul sin marca junto a contador cero no demostraba inclusión ni un estado indeterminado. La prueba de la casilla real antes del cambio dio selected=true, indeterminate=false, editor=true y contador uno cuando se marcó. La fuente local de JavaFX y la revisión del diseñador mostraron que Modena puede heredar el color de la fila activa en la caja de una CheckBoxTableCell desmarcada.

Se conservó el enlace bidireccional existente a DraftRow.selected: no se sustituyó por una celda propia ni se alteraron reglas de importación. La casilla de tabla y la del editor usan ahora una clase específica: desmarcada blanca con borde; marcada azul con marca blanca y foco visible. La inclusión tiene dos estados. Seleccionar una fila abre sus datos sin incluirla automáticamente.

## Comprobación

La prueba existente se amplió para verificar casilla, propiedad del modelo, editor y contador; marcado/desmarcado desde tabla y editor, Espacio, cambio de producto y colores renderizados de caja y marca. Capturas inspeccionadas con fila activa desmarcada y fila incluida pendiente de completar.

47 pruebas JavaFX: 46 satisfactorias, una jornada opcional omitida y cero fallos/errores. Las validaciones siguen bloqueando Guardar si los productos incluidos no tienen datos completos. No se probó impresión ni se guardaron productos de esta comprobación en la base del negocio.

## Revisión de similares

- Diseño: confirmó herencia de color y delimitó el estilo al lector.
- Catálogo: revisó bindings y contador; Excel no usa este patrón y no se confirmó otro fallo de sincronización.
- Ventas: pago dividido usa la misma selectedProperty para vista y cálculo; no se encontró un caso parecido confirmado.
- Historial: reingreso y etiqueta del editor no mostraron doble inversión confirmada; no se modificaron esos flujos.

No se afirma ausencia global de errores. Reciclado de listas largas, reinterpretación después de incluir y clic físico en Windows quedan como comprobaciones adicionales; la evidencia automatizada usa eventos de controles y teclado, además de inspección de capturas.

## Entrega

Archivos: ReceiptImportController.java, receipt-import.fxml, styles.css y FxmlLoadingTest.java. Evidencia: gestor/target/receipt-checkbox-review. JAR actualizado en gestor/target/gestor-1.0.2.jar; debe reiniciarse normalmente para ver el cambio. No se forzó cierre de una sesión ni se tocaron datos reales.
