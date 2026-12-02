# OCR: validación por fila y cancelación segura — 27/11/2026

## Cambios disponibles

- Estado de revisión por fila actualizado al editar nombre, categoría, modalidad, precio o selección. Las filas seleccionadas inválidas se resaltan y bloquean Guardar; el editor muestra el motivo completo.
- Coincidencias exactas por nombre/categoría/modalidad contra productos activos e inactivos. La comparación comparte identidad con el alta manual y la importación atómica. No se bloquean variantes legítimas de categoría o modalidad solo por compartir nombre.
- Repetidos entre las filas seleccionadas se señalan en todas las involucradas, con sus números. Desmarcar o corregir una fila vuelve a validar el conjunto. Filas no seleccionadas incompletas no bloquean las válidas seleccionadas.
- Reglas comunes para campos de producto: nombre de hasta 100 caracteres, categoría, modalidad e importe entero positivo dentro del límite long. La actividad de la categoría se comprueba contra la instantánea al editar y contra el catálogo actual antes de guardar.
- La edición valida en memoria, sin consultar SQLite por cada pulsación. Antes de guardar se toma otra instantánea y se devuelven los conflictos por fila; se conserva además la protección transaccional del repositorio frente a cambios entre validación y escritura.
- Cancelar lectura solicita interrupción y descarta su resultado. La revisión anterior no se reemplaza hasta que una nueva lectura termina correctamente. Una foto fallida conserva imagen, ruta, giro, nombre de archivo y correcciones previas.
- Si la llamada nativa OCR no sale inmediatamente al interrumpirla, se muestra Cancelando y se mantiene el estado ocupado hasta que el trabajador termina. No se libera la pantalla ni se inicia otra lectura durante ese período. No se promete cancelación instantánea del motor nativo.
- La escritura de productos no admite cancelación a medias. Al concluir vuelve al catálogo; los fallos conservan la revisión para corregir o reintentar.
- Se mantiene la ventana única y la separación entre costos del comprobante y precio de venta.

## Verificación

Maven offline verify: BUILD SUCCESS. 60 pruebas encontradas: 59 satisfactorias, ninguna fallida y una opcional de foto real omitida. APPDATA aislado en `gestor/target/receipt-validation-final-data`; no se alteraron datos del negocio.

Cobertura añadida:

1. Identidad exacta de productos inactivos y variantes de categoría/modalidad.
2. Duplicados dentro del lote y selección parcial.
3. Longitud de nombre, categoría inactiva, precio cero, decimal y desbordamiento.
4. Cambio de catálogo después de previsualizar, error localizado y ausencia de escritura parcial.
5. Actualización de errores y botón Guardar al corregir o desmarcar filas.
6. Cancelación con un trabajador que simula una llamada nativa no interrumpible inmediatamente: se conserva la revisión y no se aplica el resultado tardío.
7. Escritura protegida frente a la acción Cancelar lectura.
8. Reemplazo de foto fallido conservando metadatos y correcciones anteriores.

Se inspeccionó `gestor/target/ui-review/receipt-live-validation.png`: fila seleccionada inválida resaltada, mensaje de coincidencia visible en el editor y guardado bloqueado. Esta captura usa datos de prueba. No se ejecutó una nueva evaluación con tickets reales y variados ni se afirma que el motor reconozca mejor sus caracteres.

## Archivos

Creados:

- `gestor/src/main/java/pos/model/ProductIdentity.java`
- `gestor/src/main/java/pos/model/ReceiptCatalogSnapshot.java`
- `gestor/src/main/java/pos/model/ReceiptRowReview.java`
- `gestor/src/main/java/pos/service/ProductRules.java`
- `gestor/src/main/java/pos/service/ReceiptReviewException.java`
- `gestor/src/test/java/pos/service/ReceiptReviewTest.java`
- Este registro.

Modificados:

- `gestor/src/main/java/pos/controller/ReceiptImportController.java`
- `gestor/src/main/java/pos/service/ReceiptImportService.java`
- `gestor/src/main/java/pos/service/ProductService.java`
- `gestor/src/main/java/pos/service/LocalReceiptOcrService.java`
- `gestor/src/main/java/pos/repository/ProductRepository.java`
- `gestor/src/main/resources/pos/receipt-import.fxml`
- `gestor/src/main/resources/pos/styles.css`
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `gestor/src/test/java/pos/service/LocalReceiptOcrTest.java`
- `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`.

## Estado del prompt 60 y siguientes pasos

UX-13 y UX-15 ahora incluyen revisión previa por fila y comprobación al guardar. UX-16 avanza con cancelación del lector de tickets; siguen pendientes la cancelación de lecturas Excel y la medición global de operaciones lentas. Continúan las pruebas de teclado/DPI, respaldo/restauración e impresión física.

El código y el JAR están actualizados; las instancias ya abiertas requieren reinicio. No se generó instalador ni se cerró por la fuerza la aplicación del usuario.