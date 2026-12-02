# Cobro rápido con dos Enter — 2026-11-27

## Comportamiento implementado

Primer Enter en el efectivo o importe dividido abre una revisión inline únicamente con pago válido. El mismo flujo se inicia con Revisar cobro. Se muestran productos, cantidades, pagos, total y vuelto. Segundo Enter requiere soltar la tecla antes y confirma la revisión vigente. Esc conserva los datos y permite corregir.

Falta de efectivo, importe dividido vacío/cero/mayor o igual al total y medios repetidos impiden avanzar; se informa el problema y se enfoca el control pendiente. El botón también permanece deshabilitado si el cobro no es válido. Cambios de carrito o pago anulan la revisión; cambios de catálogo o advertencias de stock antes de guardar obligan a revisar otra vez.

No existe ruta de UI que guarde sin revisión. Se consume la repetición de Enter y se protege el guardado; después de finalizar el carrito está vacío, por lo que eventos repetidos no crean otra venta. Un fallo real de persistencia mantiene carrito e importes y exige revisión nueva antes de reintentar. La validación se comparte con SaleService sin escribir durante la revisión; la transacción de venta, pagos y stock se conserva en el repositorio.

La advertencia de stock se integra en la revisión con la acción explícita Vender con faltante (Enter). El segundo Enter acepta esa advertencia y puede dejar saldo negativo, conforme a la decisión anterior del usuario. No se abre una ventana de trabajo adicional.

La venta confirmada deja Nueva venta abierta y el foco en búsqueda, actualiza productos/stock y ofrece Ver / imprimir último ticket. No abre ni imprime automáticamente cada comprobante. La aplicación abierta no fue cerrada ni actualizada en caliente.

## Validación

Suite completa aislada: mvn -o verify satisfactorio, 89 pruebas totales, 88 correctas y una prueba de foto opcional omitida. Tras reforzar la ruta de confirmación y el refresco de existencias se ejecutó package con FxmlLoadingTest e IconLiteralTest: 29 pruebas correctas.

Los casos nuevos envían KEY_PRESSED y KEY_RELEASED a controles JavaFX: primer Enter sin escritura, repeticiones sin liberación, segundo Enter con una sola venta, Esc, pago vacío/insuficiente, división incompleta o repetida, efectivo como primero y segundo medio, cambios de datos entre pulsaciones, cambio de precio, fallo SQLite y reintento, tarjeta sin efectivo y aceptación de stock negativo. Se comprueban permanencia en la misma pantalla, ticket opcional y foco para el siguiente cliente.

Se revisaron límites de Confirmar a 1180×720, 1024×640 y 900×560. Captura de revisión renderizada e inspeccionada: gestor/target/ui-review/checkout-review-enter.png. Compilación aislada bajo LOCALAPPDATA/demo/build-workspace/checkout-enter-20261127-223513; APPDATA apunta a target/test-data de esa copia. No se alteró la base del negocio ni target/classes de la instancia abierta. JAR preparado: gestor/target/gestor-1.0.2.jar.

Pendiente: reiniciar la sesión real para usar esta versión y verificar comodidad con teclado físico/escalado de Windows. Las pruebas de eventos no certifican todo hardware, impresión física ni recuperación ante caída del equipo después del commit.

## Archivos modificados o creados

- gestor/src/main/java/pos/controller/NewSaleController.java
- gestor/src/main/java/pos/service/SaleService.java
- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/main/resources/pos/styles.css
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/prompts/60-auditoria-usabilidad-interaccion.md
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- README.md
- Este informe.
