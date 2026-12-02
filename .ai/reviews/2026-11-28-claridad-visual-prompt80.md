# Claridad visual y prompt 80 — 2026-11-28

## Petición y alcance

El usuario señaló saturación por exceso de texto y pidió revisar una guía específica antes de cada trabajo de diseño. Se creó el prompt genérico 80-claridad-visual-y-reduccion-texto.md. Su lectura es obligatoria según el nuevo AGENTS.md de la raíz, la guía .ai/AGENTS.md y las referencias de diseño/revisión. Puede reutilizarse con la carpeta de instrucciones en futuros proyectos; no se modificaron reglas globales fuera de este repositorio.

La aplicación inicial se limita a Nueva venta. No se afirma una auditoría visual completa de todos los módulos ni aceptación subjetiva del resultado por el usuario.

## Inventario y tratamiento del texto

| Antes | Después |
|---|---|
| Subtítulo que explica la tarea ya indicada por título y controles | Retirado en Nueva venta |
| Línea permanente con todos los atajos | Botón Atajos; ayuda inicialmente cerrada |
| Seleccionado: antes del nombre completo | Solo el nombre, conservando selección y contexto |
| Frase de éxito por cada producto agregado | El carrito muestra directamente el cambio |
| Aplicado, recibido y vuelto repetidos en mensajes pequeños | Datos en campos, desglose mixto y recuadro de vuelto |
| Explicación permanente bajo el vuelto | Retirada visualmente; descripción accesible conservada |
| Error de pago duplicado en feedback y aviso | Un aviso asociado al cobro; el faltante monetario ya aparece en el recuadro |
| Error de cantidad en el panel opuesto | Mensaje junto a Cantidad, retirado al corregir |
| Aviso repetido por productos sin conteo | Sin registrar permanece en la columna de stock |
| Productos de revisión concatenados como frases | Tabla con Producto, Cantidad e Importe; nombre completo disponible en los datos y tooltip |
| Párrafo de confirmación más instrucciones, ayuda y botón | Botón Confirmar venta (Enter) y Corregir cobro (Esc) |
| Confirmación larga con total, ticket e instrucción de siguiente cliente | Confirmación breve con ticket guardado |

Los faltantes de stock conocidos se mantienen en el carrito y en la revisión, con consecuencias explícitas y botón de venta con faltante. Total, vuelto o dinero faltante, recibido, desglose mixto, rechazo de pagos inválidos, errores de guardado y recuperación se conservan. No se cambiaron cálculos, transacciones ni autorización de stock.

## Acciones y estados comprobados

| Acción/estado | Evidencia |
|---|---|
| Atajos | Oculto al iniciar; abrir/cerrar sin otra ventana ni escritura |
| Agregar inválido | Conserva cantidad y muestra error local |
| Corregir cantidad | Retira error anterior |
| Efectivo insuficiente | Importe faltante visible y cobro bloqueado; no se repite un párrafo |
| Corregir efectivo | Retira el aviso previo y actualiza vuelto |
| Revisar | Tabla con ambos productos, cantidades e importes; recibido visible |
| Pago dividido | Primer importe derivado visible y datos del segundo pago conservados |
| Confirmar y Esc | Se mantienen revisión vigente, dos Enter separados y conservación del carrito |
| Faltante de stock | Advertencia y aceptación explícita permanecen vigentes |
| Ventana compacta | Acción principal dentro de límites y altura de 52 px conservada |

## Validación y límites

Maven package con FxmlLoadingTest e IconLiteralTest: 33 pruebas satisfactorias, sin errores ni omitidas. Se preservan los casos de búsqueda asíncrona, F4, Enter sostenido, pagos incompletos, fallo de escritura y reintento. Se añadieron verificaciones de ayuda opcional, ausencia de mensajes redundantes, localización de errores, eliminación de estados obsoletos y datos esenciales de revisión.

Capturas finales inspeccionadas de pago, revisión y pago dividido: gestor/target/ui-review/sale-quiet-payment.png, sale-quiet-review.png y sale-quiet-split.png. Se comprobaron límites a 1180×720, 1024×640 y 900×560. Los pagos divididos siguen usando scroll para acceder a todos sus campos. Los nombres muy largos pueden requerir el tooltip o la selección para leerlos completos; no se certifica que ninguna etiqueta se trunque en toda configuración.

Compilación aislada bajo LOCALAPPDATA/demo/build-workspace/visual-clarity-20261128-131034, con APPDATA de prueba. JAR preparado en gestor/target/gestor-1.0.2.jar. La instancia real no se cerró ni actualizó en caliente. Requiere reinicio para ver esta versión. No se midieron tiempos de atención, carga cognitiva con usuarios ni contraste/escalado real de Windows. No se amplió la ejecución a servicios/base porque sus reglas no cambiaron.

## Archivos creados o modificados

- AGENTS.md (entrada de instrucciones para futuras sesiones)
- .ai/AGENTS.md
- .ai/README.md
- .ai/prompts/80-claridad-visual-y-reduccion-texto.md (nuevo)
- .ai/prompts/10-create-screen-from-reference.md
- .ai/prompts/40-refactor-and-review.md
- .ai/prompts/60-auditoria-usabilidad-interaccion.md
- .ai/prompts/70-optimizacion-ventas-teclado.md
- .ai/skills/javafx-ui-designer.md
- .ai/skills/javafx-reviewer.md
- gestor/src/main/java/pos/controller/NewSaleController.java
- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/main/resources/pos/styles.css
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- README.md
- Este informe.
