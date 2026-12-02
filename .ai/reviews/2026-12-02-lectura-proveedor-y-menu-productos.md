# Lectura del proveedor y acciones por producto — 02/12/2026

## Alcance y resultado
Se atendieron en orden las dos solicitudes: primero importes del ticket; después menú contextual del catálogo. Se aplicaron las reglas MVC y los prompts 60/80. Las pruebas y compilación usaron APPDATA aislada; la sesión del negocio se conserva.

### Lectura del proveedor
El problema visible era la combinación de una columna «Compra/u.» con cantidad y total ocultados al reducir ancho. Los 2.000 y 2.700 del ejemplo sí son costos unitarios del ticket original, no totales. La tabla ahora mantiene costo unitario y total de compra en columnas separadas. En modo compacto la cantidad aparece debajo del nombre; con espacio suficiente vuelve a su columna. Nombres envueltos y ancho monetario medido evitan perder dígitos.

| Producto del ticket | Cantidad | Costo/u. | Total compra |
|---|---:|---:|---:|
| Yogur Vital Light | 10 | 2.000 | 20.000 |
| Yogur Fortivitam | 10 | 2.700 | 27.000 |
| Leche en polvo | 1 | 24.500 | 24.500 |

Total de las tres líneas: 71.500 guaraníes. Se conserva el importe impreso, sin sumar ni restar nuevamente el IVA.

Correcciones del lector:
- Admite importes enteros con centavos explícitos cero (2.000,00 / 2,000.00). No redondea fracciones ni admite agrupaciones mezcladas inválidas.
- Reconoce el porcentaje de IVA intercalado en una línea de producto sin usarlo como costo.
- Se reprodujo una confusión real: «YOGUR 10 2000 10 20000» podía producir cantidad 2000 y costo 10, con multiplicación aparentemente coherente. Las columnas ambiguas ahora quedan sin importe propuesto y requieren revisión.
- Detecta el encabezado por Cantidad/Total aunque «Descripción» esté deteriorada en el OCR, compartiendo el criterio entre recorte y análisis.
- Importes incompletos o incoherentes muestran «Revisar importes» y un aviso en el detalle seleccionado. El precio de venta sigue vacío hasta que el encargado lo define.

Los importes del proveedor siguen siendo referencias de lectura; no se incorporó un módulo de compras ni se reemplazó precio de venta o stock con cifras del ticket. Los nombres reconocidos requieren revisión humana.

### Menú contextual de Productos
Se retiraron los tres botones inferiores. Clic derecho sobre una fila abre Gestionar stock, Editar producto y Desactivar producto. Si el producto está inactivo, la tercera opción dice Reactivar producto.

- Clic derecho selecciona la fila sobre la que se actuó, aunque otra estuviera seleccionada.
- Espacios vacíos y encabezados no abren acciones sobre una selección anterior.
- Mayús+F10 y la tecla de menú abren las acciones del producto seleccionado.
- Editar y stock usan los mismos formularios en la ventana existente; filtros y selección se conservan al volver.
- Desactivar/reactivar mantiene la confirmación y sus servicios existentes. Un cambio de filtro o selección cierra el menú para evitar acciones sobre filas ocultas.
- Ayuda de acceso en tooltip y accesibilidad; sin nuevas instrucciones permanentes. El mensaje de resultado ocupa espacio solo cuando hay texto.

## Matriz de comprobación

| Área/acción | Estado comprobado | Resultado |
|---|---|---|
| Importes compactos | 900×560 y 1180×720, tres productos | Cantidad, costo/u. y total distinguibles; moneda sin elipsis |
| Ticket real | Archivo original ticket.jpg | Tres filas, costos/cantidades/totales exactamente como la tabla anterior |
| Lectura incierta | IVA sin símbolo, total incoherente, separadores inválidos | Revisión visible o valores ausentes; sin precio de venta automático |
| Clic derecho | Otra fila seleccionada, fila vacía, encabezado | Selección de la fila correcta; no hay menú en zonas vacías |
| Editar/stock | Opciones reales del menú | Producto correcto, misma ventana y filtros conservados |
| Desactivar/reactivar | Cancelar, aceptar y producto inactivo | Estado persistente correcto; otro producto intacto |
| Menú por teclado | Mayús+F10, selección vacía y filtro sin resultados | Acceso con selección; cerrado/bloqueado sin contexto |

## Pruebas y evidencia

Compilación: `%LOCALAPPDATA%/demo/build-workspace/supplier-cost-20261202-141808`.

- Verificación previa del ticket: **127 pruebas correctas**.
- Verificación final conjunta: **128 pruebas, cero fallos, cero errores y cero omitidas**, con jornada simulada y foto original habilitadas. `delivery.log` contiene BUILD SUCCESS.
- Se conservaron regresiones para los fallos reproducidos; se comprobaron siete casos del parser, encabezado deteriorado, interfaz y menú. La prueba de foto verifica cantidad/costo/total por fila, no solo que exista algún producto.
- Capturas inspeccionadas: supplier-purchase-900/1180, products-context-catalogue y products-context-options.
- JAR: gestor/target/gestor-1.0.2.jar. Evidencia: gestor/target/supplier-context-review/.

La miniatura de 220 px disponible en el chat no resultó suficiente para extracción exacta: se distinguió de la foto original de alta resolución localizada en Descargas. No se presenta el éxito con una foto como garantía para todos los proveedores. La prueba final usó el archivo original, sin modificarlo. Pendientes: otras fotos/proveedores, uso físico del cajero y confirmación de comodidad en el negocio. Los cambios de FXML no se cargan sobre la JVM abierta: se verán al volver a abrir la versión actualizada.

## Archivos principales

ReceiptAmountParser.java, ReceiptImportService.java, LocalReceiptOcrService.java, ReceiptImportController.java y receipt-import.fxml; ProductController.java, products.fxml y styles.css; regresiones en ReceiptAmountParserTest, LocalReceiptOcrTest, ReceiptPhotoReviewTest y FxmlLoadingTest.
