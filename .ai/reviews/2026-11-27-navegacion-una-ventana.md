# Navegación de catálogo en una sola ventana — 27/11/2026

El usuario identificó una revisión de ticket superpuesta al catálogo y parcialmente fuera del escritorio. Se sustituyeron las ventanas de trabajo de tickets, Excel y alta/edición de productos por páginas dentro del área central del programa.

## Comportamiento

- Cabecera y menú permanecen visibles. La tarea reemplaza temporalmente el catálogo; no se abre otro Stage.
- Volver al catálogo restaura su contenido, filtros y selección. Guardar refresca resultados y comunica el resultado en el catálogo.
- Volver o navegar a otro módulo solicita confirmación si hay correcciones pendientes. Cerrar la ventana principal también protege ese trabajo.
- Lecturas y escrituras en curso muestran indicador y bloquean la salida hasta que se resuelva su resultado. No se agregó cancelación de tareas en este cambio.
- El formulario de producto mantiene foco, Enter/Escape y validación. El OCR permite desplazarse por el editor y deja Guardar dentro del área visible.
- Los selectores de archivo y confirmaciones puntuales permanecen como diálogos habituales.

Esta decisión reemplaza el uso de diálogos de trabajo descrito en el registro anterior. No cambia el motor OCR ni afirma una mejora en su precisión.

## Verificación

Maven offline verify: BUILD SUCCESS. 52 pruebas encontradas: 51 satisfactorias, ninguna fallida y una opcional de foto real omitida. Datos aislados en `gestor/target/single-window-final-data`.

La prueba `catalogueTasksUseOneWindowAndProtectPendingWork` verifica número constante de ventanas al abrir los tres flujos, retorno al mismo catálogo, protección de correcciones al volver y cerrar la aplicación, y que Guardar queda dentro de la ventana. Se mantiene la prueba de carga de todas las vistas, incluyendo el nuevo contenedor.

Se inspeccionaron las capturas `gestor/target/ui-review/receipt-single-window.png` y `product-form-single-window.png`. También se generó `excel-single-window.png`. No se probaron todas las escalas de Windows ni se realizó una nueva lectura de ticket real en este cambio.

## Archivos

Creados:

- `gestor/src/main/java/pos/controller/ProductWorkspaceController.java`
- `gestor/src/main/resources/pos/product-workspace.fxml`
- Este registro.

Modificados:

- `gestor/src/main/java/pos/App.java`
- `gestor/src/main/java/pos/ui/WorkspaceScreen.java`
- `ProductController`, `ProductFormController`, `ProductImportController` y `ReceiptImportController` en `gestor/src/main/java/pos/controller/`.
- `product-form.fxml`, `product-import.fxml`, `receipt-import.fxml` y `styles.css` en `gestor/src/main/resources/pos/`.
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `.ai/prompts/60-auditoria-usabilidad-interaccion.md`, `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`.

## Puesta en uso y pendientes

El código y el JAR generado están actualizados. La instancia que ya estaba abierta necesita reiniciarse; no se cerró por la fuerza para evitar perder trabajo. El instalador anterior requiere nuevo empaquetado.

Continúan pendientes la prevalidación completa por fila del OCR, cancelación segura de lecturas, pruebas globales de teclado/DPI y respaldo/restauración. No se modificaron datos del negocio.
