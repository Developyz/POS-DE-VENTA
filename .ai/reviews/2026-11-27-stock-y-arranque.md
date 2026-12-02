# Stock básico y diagnóstico de botones — 2026-11-27

## Resultado

Ampliación autorizada por el usuario: existencias por unidades o gramos, conteo inicial, entradas y ajustes, con advertencia que permite seguir vendiendo cuando no alcanza. Los productos anteriores y los creados por Excel/OCR quedan Sin registrar hasta contar físicamente; no se usan compras antiguas como existencias actuales.

Disponible aparece en Productos y en la búsqueda de Nueva venta. Gestionar stock se abre en la ventana principal, exige motivo y muestra los últimos 100 movimientos. Las operaciones son conteo inicial, entrada, conteo físico que reemplaza el saldo, pérdida y devolución manual apta. Al crear manualmente un producto puede cargarse el conteo inicial opcional.

Las ventas descuentan solo al guardarse, dentro de la misma transacción que detalles y pagos. El carrito muestra una advertencia; al confirmar faltantes, Vender de todos modos permite saldo negativo y Cancelar conserva la venta. No se reserva stock al agregar al carrito.

Las devoluciones solicitan reingreso por cada línea apta para vender, antes de agregarla. Sin marcar solo hay reembolso. El stock desconocido permanece desconocido. La elección se conserva en el historial; los movimientos identifican la devolución cuando afectó existencias. No debe repetirse manualmente el mismo reingreso.

Editar precios no modifica existencias. Se bloquea reinterpretar unidades como gramos en un producto con stock registrado. Un conteo físico desactualizado no puede sobrescribir una entrada o venta reciente. Las entradas se calculan sobre el saldo actual de la transacción.

## Fallo de botones de la sesión abierta

Confirmado en gestor/target/verification-output/selection-preview.stderr.log: NullPointerException al llamar ProgressIndicator.setVisible porque this.progress era null en ProductWorkspaceController. La JVM antigua seguía ejecutándose desde target/classes mientras se actualizaron sus recursos FXML; conservaba el controlador anterior. jstack mostró el hilo JavaFX en el bucle normal, sin espera de un diálogo modal. No se detectó otra instancia Java del POS.

Se creó scripts/start-preview.ps1: copia JAR y dependencias a LOCALAPPDATA/demo/preview-builds por versión, inicia desde esa copia, comprueba otra instancia antes de abrir y copia la base cerrada antes de migrarla. Su sintaxis PowerShell fue comprobada. Compilar el proyecto ya no debe modificar los archivos usados por las sesiones iniciadas con ese script. No se cerró ni se reinició la sesión real porque había una venta pendiente y se solicitó saber si era de prueba.

## Verificación

mvn -o -f gestor/pom.xml verify: BUILD SUCCESS. 82 pruebas totales, 81 satisfactorias y 1 opcional de foto omitida. APPDATA aislado en gestor/target/stock-test-appdata. JAR actualizado generado.

12 pruebas de integración de stock: migración V3 a V4 sin inventar saldos ni alterar importes, diferencia entre desconocido y cero, conteo inicial único, entradas/pérdidas/conteos/devoluciones, agregación de faltantes, venta negativa, gramos, reintegros optativos, pago fallido, rollback de venta y reembolso ante fallo del movimiento, creación atómica, límites numéricos, edición sin cambio de stock y protección frente a conteos desactualizados.

21 pruebas JavaFX: incluidas carga FXML, interacción Gestionar stock en ventana única, guardar una entrada, mostrar Disponible, confirmación real de faltantes con Cancelar y Vender de todos modos, y límites de Guardar a 1180×720, 1024×640 y 900×560. Se mantiene una tolerancia de 1 px para el borde renderizado. Capturas inspeccionadas: target/ui-review/stock-entry-1024.png, products-stock.png y new-sale-stock-warning.png.

Pendiente: reiniciar la instancia real con autorización para descartar o conservar su carrito y verificar allí los botones. No se migró la base real durante las pruebas. Las capturas no certifican escalado de Windows 125/150 % ni precisión OCR con tickets nuevos. No se generó un MSI nuevo.

## Archivos creados o modificados en esta entrega

- src/main/resources/db/migration/V4__add_stock.sql
- src/main/java/pos/model/Product.java
- src/main/java/pos/model/StockOperation.java
- src/main/java/pos/model/StockAmounts.java
- src/main/java/pos/model/StockMovement.java
- src/main/java/pos/model/RefundDetail.java
- src/main/java/pos/model/RefundDetailHistory.java
- src/main/java/pos/repository/ProductRepository.java
- src/main/java/pos/repository/StockRepository.java
- src/main/java/pos/repository/SaleRepository.java
- src/main/java/pos/repository/RefundRepository.java
- src/main/java/pos/repository/SaleHistoryRepository.java
- src/main/java/pos/service/ProductService.java
- src/main/java/pos/service/StockService.java
- src/main/java/pos/controller/StockController.java
- src/main/java/pos/controller/ProductController.java
- src/main/java/pos/controller/ProductFormController.java
- src/main/java/pos/controller/NewSaleController.java
- src/main/java/pos/controller/SaleHistoryController.java
- src/main/resources/pos/stock.fxml
- src/main/resources/pos/products.fxml
- src/main/resources/pos/product-form.fxml
- src/main/resources/pos/new-sale.fxml
- src/main/resources/pos/history.fxml
- src/main/resources/pos/styles.css
- src/test/java/pos/database/StockIntegrationTest.java
- src/test/java/pos/FxmlLoadingTest.java
- scripts/start-preview.ps1

Las rutas anteriores son relativas a gestor/. También se actualizaron README.md, .ai/PROJECT_CONTEXT.md, .ai/DEVELOPMENT_HISTORY.md y .ai/prompts/50-preguntas-levantamientos.md. Se creó este informe. Se conservaron los cambios previos del proyecto.