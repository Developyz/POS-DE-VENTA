# Aplicación del prompt 80 a las pantallas — 2026-11-28

## Método y alcance

Se leyeron las reglas AGENTS y el prompt 80 de claridad visual, usando los criterios del prompt 60 para estados, acciones y conservación de datos. Se inspeccionaron FXML y textos dinámicos; se implementaron cambios de presentación autorizados por el usuario. Se revisaron catálogo, categorías, historial, alta/edición, stock, Excel, lector de tickets, panel principal y comprobante. No se modificó el contenido fiscal/comercial del ticket ni se añadieron módulos.

## Tratamiento del texto y jerarquía

| Pantalla | Acción aplicada | Información conservada |
|---|---|---|
| Productos | Retirar subtítulo que repetía la tarea | Nombre, categoría, modalidad, precio, stock, estado y acciones |
| Categorías | Retirar explicación general redundante | Identidad, filtros y controles de alta/edición |
| Formulario de producto | Retirar instrucciones que repetían etiquetas; reducir explicación del conteo | Campos obligatorios, precio por unidad/kg, diferencia entre vacío y cero y errores |
| Stock | Instrucción breve para la operación elegida | Disponible, cantidad, motivo, saldo previsto, negativo y movimientos |
| Historial | Retirar subtítulo; detalle de reingreso bajo demanda | Totales y reembolsos, motivo/medio, casilla de aptitud y aviso de marcar antes de agregar |
| Excel | Formato y límites en panel plegable; resumen de filas breve | Solo crea nuevos productos, errores por fila, relectura y bloqueo de importación inválida |
| Ticket desde foto | Ayuda plegable y eliminación de instrucciones repetidas | Selección explícita, campos, errores, inclusión al guardar y costos de referencia |
| Plano de lectura | Un estado central, sin repetición en pie | Archivo, progreso, cancelación o aviso de no cerrar durante guardado |
| Nueva venta | Conservar la limpieza ya aplicada | Cobro de dos Enter, errores y datos monetarios |
| Panel principal / ticket | Sin cambio innecesario | Indicadores del negocio y contenido íntegro del comprobante |

En el lector, cantidad, costo por unidad y total de compra están en columnas pequeñas en lugar de una frase concatenada. El precio de venta continúa vacío hasta que el usuario lo define. La distinción costo/precio permanece visible con una referencia de ticket, pero no ocupa espacio en un alta manual sin foto.

Los mensajes genéricos de datos completos desaparecen cuando la tabla, los campos y el botón ya comunican ese estado. Los errores de productos incluidos, duplicados o existentes permanecen visibles. La selección de filas y casillas sigue utilizando el mismo mecanismo, sin selección automática de la primera fila.

## Matriz de acciones y estados

| Caso | Resultado comprobado |
|---|---|
| Abrir ayuda | Panel inicialmente cerrado; expandir/cerrar no abre otra ventana ni altera los datos |
| Fila manual sin completar | Campos obligatorios visibles; guardar continúa bloqueado si se marca una fila inválida |
| Corregir fila marcada | Se retira error resuelto y se habilita Guardar solo con datos válidos |
| Revisar foto | Referencias 6 unidades, costo 8.000 y total 48.000 legibles; precio de venta no se rellena desde el costo |
| Cargar o cancelar lectura | Plano de actividad sin pie duplicado; se conserva revisión anterior |
| Fallo de foto | Datos anteriores y estado de error se conservan |
| Excel inválido | Error localizado en tabla, resumen visible e importación deshabilitada |
| Releer Excel corregido | Datos actualizados, resumen breve e importación habilitada sin guardar automáticamente |
| Conteo / entrada / pérdida / devolución | Consecuencia de reemplazar, sumar o restar sigue indicada |
| Stock sin operación | Guardar deshabilitado; no hay excepción al vaciar la selección |
| Guardar y salir | Continúan las protecciones de borradores, bloqueo de escritura y transacciones existentes |

## Verificación

Maven -o verify en copia aislada: BUILD SUCCESS; 95 pruebas totales, 94 correctas y una foto real opcional omitida. Incluye ventas, pagos, stock, devoluciones, importaciones, cancelación y teclado. Después se amplió el caso de selección vacía de stock y se ejecutó package con su prueba focalizada, satisfactoria.

Capturas inspeccionadas: receipt-clear-reference.png, receipt-clear-manual.png, excel-clear-errors.png, products-1180.png y stock-entry-1024.png. También se generó excel-clear-preview.png. Se mantienen las comprobaciones de interfaces compactas a 1180×720, 1024×640 y 900×560 de la suite. No se verificó físicamente cada combinación de escalado de Windows ni se midió reducción de carga cognitiva con usuarios.

Compilación: LOCALAPPDATA/demo/build-workspace/prompt80-catalogue-20261128-132636. APPDATA de pruebas apunta a target/test-data de esa copia. No se tocaron datos del negocio, no se cerró la sesión real ni se cambiaron sus recursos cargados. JAR preparado: gestor/target/gestor-1.0.2.jar. Requiere reiniciar para ver los cambios; no se generó un MSI nuevo.

## Archivos modificados

- gestor/src/main/resources/pos/products.fxml
- gestor/src/main/resources/pos/categories.fxml
- gestor/src/main/resources/pos/history.fxml
- gestor/src/main/resources/pos/product-form.fxml
- gestor/src/main/resources/pos/product-import.fxml
- gestor/src/main/resources/pos/receipt-import.fxml
- gestor/src/main/resources/pos/stock.fxml
- gestor/src/main/resources/pos/styles.css
- gestor/src/main/java/pos/controller/ProductImportController.java
- gestor/src/main/java/pos/controller/ReceiptImportController.java
- gestor/src/main/java/pos/controller/StockController.java
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- Este informe.

Los cambios previos del proyecto se conservaron. El informe distingue limpieza aplicada de pantallas revisadas que no requerían retirar información.
