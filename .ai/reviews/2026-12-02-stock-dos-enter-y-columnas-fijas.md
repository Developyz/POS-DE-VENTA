# Stock con dos Enter y orden fijo de columnas — 02/12/2026

## Cambios

Stock: Enter desde Cantidad, Motivo o Guardar valida y abre una confirmación. El aviso muestra producto, operación, cantidad, saldo previsto y motivo. Otro Enter, después de soltar la tecla, guarda una vez y vuelve al catálogo. Mantener Enter no acepta el aviso. Esc, Cancelar y Enter con Cancelar enfocado conservan el borrador. Campos obligatorios o inválidos bloquean el avance y reciben el foco. Un fallo de escritura conserva valores y requiere una nueva confirmación para reintentar. Los cambios durante la revisión invalidan la aceptación.

El mouse comparte la misma validación y confirmación. Enter en el selector de operación o en la tabla no guarda. El bloqueo de trabajo ocupado protege la confirmación/guardado. Se mantienen las reglas existentes de stock y la transacción saldo/movimiento; no se modifica la política de saldo negativo ni el costo/precio de venta.

Columnas: los cuatro especialistas revisaron ventas, catálogo/importaciones, historial/stock y diseño. Identificaron el arrastre para reordenar encabezados como causa de la captura. Se añadió reorderable=false en todas las columnas FXML, incluidas las ocultas. Se conservan ajuste de ancho, ordenación por encabezado, selección, casillas, menú contextual y desplazamiento.

| Área | Tablas | Columnas |
|---|---:|---:|
| Ventas: búsqueda, carrito, revisión | 3 | 11 |
| Productos | 1 | 6 |
| Excel | 1 | 6 |
| Ticket del proveedor | 1 | 6 |
| Historial y devoluciones | 4 | 18 |
| Stock | 1 | 5 |
| Total | 11 | 52 |

Categorías utiliza ListView y el ticket de venta utiliza VBox/HBox: no tienen encabezados de columnas que bloquear. Los especialistas no detectaron tablas o columnas creadas por código fuera de este inventario.

## Evidencia y alcance de pruebas

Antes de modificar se reprodujeron la ausencia de confirmación con Enter y el indicador azul al arrastrar Precio. Las regresiones comprueban también el estado durante el arrastre, no solo después de soltar. La prueba genérica carga todos los FXML y revisa recursivamente cada columna, incluidas las ocultas.

El flujo de stock pasó cuatro pruebas focalizadas y una suite completa de 131 casos antes de iniciar la tarea de columnas. Se inspeccionó la captura de la confirmación con producto/cantidad/saldo/motivo y botones legibles. La verificación conjunta final y el JAR se documentan a continuación al completar la entrega.

La aceptación final utiliza datos SQLite y APPDATA aislados bajo LOCALAPPDATA/demo/build-workspace/stock-enter-20261202-150801. No se fuerza el cierre de la sesión real. Los borradores siguen siendo de sesión; no se añade recuperación tras caída. Queda pendiente validación con el teclado físico y comodidad del cajero.

## Archivos

StockController.java y stock.fxml: teclas, validación y confirmación. new-sale.fxml, products.fxml, product-import.fxml, receipt-import.fxml, history.fxml y stock.fxml: columnas no reordenables. FxmlLoadingTest.java: regresiones de stock y tablas, más adaptación de la prueba de stock al aviso nuevo.


## Entrega verificada

Suite final: **133 pruebas correctas, cero fallos, cero errores y cero omitidas**, con jornada simulada y foto original del proveedor habilitadas. El registro confirma 11 tablas/52 columnas no reordenables; la simulación de arrastre comprueba isReordering=false durante el gesto y orden idéntico al soltar. Se inspeccionaron stock-confirm-enter.png y sale-fixed-column-order.png; las comprobaciones existentes con datos cargados siguen cubriendo importes, nombres largos, selección y ventana compacta.

Fuentes del proyecto y copia compilada coinciden byte a byte. JAR actualizado en gestor/target/gestor-1.0.2.jar; registros y capturas en gestor/target/stock-table-review/. La JVM abierta conserva su versión estable y el trabajo pendiente; los cambios se cargarán al reiniciar normalmente.
