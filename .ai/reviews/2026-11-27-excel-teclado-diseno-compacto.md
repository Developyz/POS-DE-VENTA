# Excel, teclado y tamaños compactos — 27/11/2026

## Resultado de esta intervención

Se continuó con UX-16, UX-17 y UX-18 del prompt 60. Se mantuvieron los flujos de una sola ventana, las validaciones existentes y los datos reales del negocio.

### Excel

- Lectura con progreso por filas físicas del archivo y mensaje de etapa. La apertura inicial es indeterminada; no se simula un porcentaje de escritura.
- Cancelar lectura conserva la vista previa anterior, el archivo asociado y la posibilidad de confirmar esa revisión. Un archivo nuevo solo sustituye al anterior al terminar de leerse correctamente.
- Releer archivo vuelve a cargar el último archivo revisado, para comprobar correcciones hechas en Excel sin abrir otra vez el selector.
- Si falla una nueva lectura, se conserva la revisión anterior y se explica el error.
- Guardar productos y escribir la plantilla son operaciones no cancelables a medias. El estado ocupado bloquea la salida hasta recibir un resultado.
- El servicio comprueba interrupción antes de abrir, después de abrir y entre filas; se cierran los recursos POI incluso al cancelar.
- Al añadir automáticamente .xlsx, si el destino final ya existe se solicita confirmar ese archivo concreto antes de reemplazarlo.

### Reutilización

`BackgroundOperation` centraliza el ciclo de lectura/escritura y cancelación para Excel y OCR. No libera el área de trabajo hasta que el trabajador ha salido, incluso si una llamada nativa tarda en responder a la interrupción. Las pruebas previas de cancelación OCR y protección de escritura siguen pasando.

### Teclado y claridad de formularios

- Ctrl+F selecciona la búsqueda de la pantalla actualmente visible. No dirige el foco a una pantalla conservada en memoria que esté oculta.
- Esc vuelve al catálogo desde las tareas integradas, usando la misma protección de cambios. Hay un único botón de cancelación por defecto para evitar dos solicitudes de salida.
- Enter en cantidades agrega o actualiza la línea correspondiente; en búsqueda del catálogo permite seleccionar el primer resultado. Se conserva el envío de búsqueda por ticket en Historial.
- Se asociaron etiquetas visibles con campos de Categorías, venta, devolución y OCR; se añadieron nombres accesibles a búsquedas y fechas sin etiqueta visible.
- El formulario de producto marca el campo inválido, aporta ayuda accesible y enfoca el campo antes de guardar. Corregirlo elimina la marca y el mensaje anterior.
- El formulario tiene campos dentro de un área desplazable y botones fuera de ella. Crear/Guardar y Cancelar siguen accesibles al reducir la altura.

### Diseño compacto

Se ajustaron instrucciones Excel para que se vean completas y se reservaron anchos mínimos para cantidades e importes de la tabla OCR. Se reforzó la indicación visual del foco de botones.

## Evidencia y validación

Maven offline verify: BUILD SUCCESS. 64 pruebas encontradas, 63 satisfactorias, ninguna fallida y una opcional de foto real omitida. Datos aislados en `gestor/target/excel-keyboard-final-data`. JAR generado en `gestor/target/gestor-1.0.2.jar`.

Pruebas nuevas:

1. El servicio Excel informa los pasos correspondientes a las filas, permite cancelar sin escribir productos y cierra el archivo para poder eliminarlo después.
2. La interfaz muestra progreso, conserva la misma vista previa tras cancelar o fallar y vuelve a habilitar la confirmación/relectura.
3. Ctrl+F actúa sobre Productos e Historial visibles; Esc vuelve del formulario integrado sin abrir otra ventana.
4. Las acciones principales de producto, Excel y OCR permanecen dentro del área de diseño a 1180×720, 1024×640 y 900×560.

Se amplió la prueba del formulario para comprobar que un precio cero no se guarda y queda marcado con ayuda accesible. Se mantuvo la suite de ventas, devoluciones, importaciones y OCR.

Se inspeccionaron las capturas compactas generadas dentro de `gestor/target/ui-review/`: `product-form-compact.png`, `product-import-compact.png` y `receipt-import-compact.png`. Las pruebas miden diseños a tamaños lógicos; no equivalen a cambiar la escala real de Windows al 125 % o 150 %. Los atajos se verificaron mediante aceleradores y eventos JavaFX; sigue pendiente un recorrido físico completo con teclado y lector de pantalla.

## Archivos

Creados:

- `gestor/src/main/java/pos/ui/BackgroundOperation.java`
- `gestor/src/main/java/pos/ui/ScreenShortcuts.java`
- Este registro.

Modificados:

- `gestor/src/main/java/pos/App.java`
- `ProductImportController`, `ReceiptImportController`, `ProductFormController` y `ProductController` dentro de `gestor/src/main/java/pos/controller/`.
- `gestor/src/main/java/pos/service/ProductImportService.java`
- `product-form.fxml`, `product-workspace.fxml`, `product-import.fxml`, `categories.fxml`, `history.fxml`, `new-sale.fxml`, `receipt-import.fxml` y `styles.css` dentro de `gestor/src/main/resources/pos/`.
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `gestor/src/test/java/pos/service/ProductImportServiceTest.java`
- `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`.

## Pendientes

- Respaldo/restauración y preferencias de tienda/impresora: aún no habilitados en Configuración.
- Probar escalado real de Windows, teclado completo, contraste y lector de pantalla.
- Medir y, donde corresponda, trasladar consultas y guardados síncronos que aún se ejecutan desde controladores.
- Validación física de impresora y evaluación OCR con tickets variados. Esta intervención no afirma mayor precisión del reconocimiento.
- Reutilización de la estructura general de navegación entre módulos y revisión visual de los demás flujos.

Las instancias abiertas deben reiniciarse para cargar estos cambios. No se cerró por la fuerza la aplicación ni se generó un instalador nuevo. La siguiente prioridad operativa recomendada es habilitar y comprobar respaldo/restauración.