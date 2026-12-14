# Historial de desarrollo

Registro de los cambios principales y del estado conocido del POS para dar
continuidad a futuras sesiones.

## 2026-11-25 - Version 1.0.2

- Se diagnostico el error de inicio del MSI. El texto `Failed to launch JVM`
  era generico: la JVM iniciaba y JavaFX fallaba al cargar `primary.fxml`
  porque `fas-house` no existia en el pack Ikonli usado por el proyecto.
- Se validaron los literales de iconos de las vistas y se reemplazaron los
  nombres no admitidos por descriptores existentes en Ikonli 12.4.0.
- Las categorias conservan sus claves historicas en la base de datos; el
  controlador convierte esas claves a literales compatibles al renderizar.
- Se agregaron `IconLiteralTest` y `CategoryIconTest`.
- `mvn verify` finalizo con 16 pruebas aprobadas.
- Se genero `gestor/target/installer/demo-1.0.2.msi` con runtime Java 25.
- Se verifico el inicio del paquete de prueba: se abrio el dashboard y la base
  SQLite existente aparecio conectada; no se registraron ventas.

## Trabajo previo incorporado en la primera linea de versiones

- Se cambio el nivel de compilacion y runtime a Java 25 LTS.
- Se protegieron multiplicaciones y sumas de importes con operaciones exactas
  para detectar overflow en vez de guardar resultados incorrectos.
- Se agregaron casos de regresion para importes fuera del rango permitido.
- La busqueda de productos en Nueva venta se movio a segundo plano, con
  debounce de 250 ms y descarte de respuestas antiguas.
- Se creo `gestor/scripts/package-windows.ps1` para automatizar pruebas,
  dependencias de runtime, `jdeps`, `jlink` y `jpackage`.
- Se agrego `pos.Launcher` como bootstrap de JavaFX para los paquetes Windows.

## Arquitectura actual observada

- Vistas JavaFX: `gestor/src/main/resources/pos/*.fxml` y `styles.css`.
- Controladores de pantalla: clases `*Controller` en
  `gestor/src/main/java/pos/controller/`.
- `App` y `Launcher` permanecen en el paquete raíz `pos`; `App` expone los
  métodos de navegación usados por los controladores.
- Modelo, persistencia y negocio: paquetes `model`, `repository`, `service` y
  `database`.
- Migraciones: `gestor/src/main/resources/db/migration/`.
- `pos.controller.AppController` sigue sin referencias desde FXML ni desde
  otras clases; confirmar su propósito antes de eliminarlo.
- La base local de Windows es `%APPDATA%\\demo\\pos_tienda.db`.
- El nombre tecnico y visible sigue siendo `demo`; el nombre final del producto
  no se ha cambiado.

## Pendientes conocidos

- Decidir el nombre comercial definitivo y actualizar el nombre tecnico
  `demo` si corresponde.
- Revisar el `AppController` sin uso y decidir si se conserva o elimina.
- Validar impresion con el modelo y ancho real de la impresora termica.
- Evaluar control de stock, caja, codigos de barras y facturacion, actualmente
  fuera del alcance inicial.
- Antes de publicar nuevas versiones, correr `mvn clean verify` y generar el
  MSI desde `gestor/scripts/package-windows.ps1`.

## 2026-11-27 - Validacion de controladores y ventas por peso

- Se reviso el traslado de los siete controladores a pos.controller. Solo
  cambia el paquete, la importacion de App y la visibilidad publica de
  TicketPreviewController.loadTicket necesaria para llamarlo desde App.
- Se agrego FxmlLoadingTest: carga las siete vistas en el hilo JavaFX,
  comprueba sus controladores y valida la resolucion de los eventos FXML.
  No abre ventanas ni sustituye una prueba manual completa de navegacion.
- Se reprodujo un fallo de redondeo en devoluciones parciales por peso:
  una venta de 4 g a 500 Gs/kg cobra 2 Gs, pero sucesivas devoluciones de
  1 g intentaban reembolsar mas de ese total antes de devolver todo el peso.
- RefundRepository limita cada importe parcial redondeado al saldo monetario
  pendiente de la linea. La ultima devolucion conserva el ajuste de saldo.
- Se agrego WeightRefundRegressionTest: comprueba estimacion, persistencia,
  limite acumulado, saldo final y rechazo al superar el peso vendido.
- Maven verify finalizo con 18 pruebas aprobadas, sin fallos ni errores,
  y genero target/gestor-1.0.2.jar. Se uso exclusivamente APPDATA temporal
  en target/review-fixed-data; no se modifico la base real de la tienda.
- El intento previo de clean verify fallo al eliminar un ejecutable bloqueado
  en target/verification-output/demo-verification. Se completo verify sin clean.
  Antes de empaquetar, cerrar ese ejecutable y repetir clean verify.
- No se genero un MSI nuevo ni se hizo commit de los cambios pendientes.

## 2026-11-27 - Ajustes visuales tras prueba manual

- Corregidas las listas de clases CSS en FXML: se separan con comas.
  Los espacios estaban creando clases inexistentes y anulando estilos.
- Ajustados paneles de venta e historial, tablas, campos, avatares circulares
  y anchura del menu. Total y confirmar venta permanecen fuera del scroll.
- Historial conserva el mismo perfil lateral y presenta fecha compacta
  en la lista; la fecha y hora completas siguen en el detalle.
- DashboardSummary, DashboardRepository y DashboardService reemplazan
  cifras estaticas por ventas e importe bruto de hoy, productos activos
  y numero de devoluciones de hoy. La campana abre estado local e historial;
  se retiro el contador ficticio. No hay sistema de alertas automaticas.
- Configuracion se muestra como proximamente y deshabilitada.
- DashboardSummaryTest verifica ventas, devoluciones y productos activos.
- Maven verify: 19 pruebas aprobadas. Tras los ultimos ajustes de FXML,
  se repitio FxmlLoadingTest. Capturas JavaFX revisadas a 1180 y 1366 px
  en target/ui-review. Todas las pruebas usaron APPDATA temporal.
- Pendiente validar de nuevo con el usuario la ventana visible y el menu
  de la campana. No se genero un MSI ni se modifico la base real.


## 2026-11-27 - Alta manual e importacion de productos desde Excel

- Se mantiene el formulario manual en Productos y se agrega Importar Excel.
- Nuevos ProductImportRow y ProductImportPreview, servicios ProductImportService
  y ProductImportTemplateService, ProductImportController y product-import.fxml.
- Plantilla .xlsx con listas de categorias y modalidades e instrucciones.
  Lectura .xlsx/.xls en segundo plano mediante Apache POI 6.0.0.
- Vista previa no modifica datos; marca errores por fila. No admite formulas,
  categorias inexistentes/inactivas, precios invalidos ni productos repetidos.
- ProductService comparte las validaciones con el alta manual; ProductRepository
  guarda el lote en transaccion y vuelve a comprobar duplicados y categorias.
- ProductImportServiceTest: 9 pruebas nuevas, incluida compatibilidad .xls,
  confirmacion explicita, reimportacion, valores invalidos y rollback.
- Maven verify: 28 pruebas aprobadas. FxmlLoadingTest incluye el nuevo dialogo,
  filas de ejemplo con error y capturas de Productos e importacion a dos anchos.
- Toda la verificacion se hizo con APPDATA temporal. Sin MSI nuevo ni commit.
- Documentado que algunos proveedores entregan ticket y otros no. El Excel
  puede prepararse internamente. OCR de tickets y registro de compras no se
  implementaron; requieren definir alcance y revision humana de los datos.


## 2026-11-27 - Lectura local de fotos de tickets

- Decision del usuario: funcionar sin Internet por el momento.
- Se agregaron LocalReceiptOcrService, ReceiptImportService, modelos Receipt*,
  ReceiptImportController y receipt-import.fxml. Productos abre el nuevo dialogo.
- Tess4J 5.20.0 con Tesseract nativo y modelo espanol tessdata_fast 4.1.0
  incluido en recursos. Modelo y licencia documentados en ocr/NOTICE.txt.
- Fotos JPG/PNG, limites de 20 MB, 20 megapixeles y 10000 px por lado.
  Validacion de dimensiones antes de decodificar. Fondo blanco, escala de
  grises, giro manual de 90 grados y zoom para revisar la imagen.
- Lectura en segundo plano. Foto/texto permanecen locales. No hay peticiones
  de red en el flujo OCR ni se conserva un archivo historico de la foto.
- Se proponen nombres y se conserva la linea original. Categoria, modalidad,
  precio de venta y seleccion requieren intervencion humana. Se reutiliza
  el guardado atomico y las validaciones del catalogo.
- Siete pruebas nuevas: OCR nativo real sobre imagen sintetica, foto vacia,
  formatos/giro, propuestas de filas, seleccion/precio obligatorios, rechazo
  de duplicados con rollback y coincidencias sin modificar productos.
- FXML verificado con filas propuestas: sin seleccion, categoria, modalidad
  ni precio de venta automaticos. Capturas revisadas a dos anchos.
- Maven -o verify: 35 pruebas aprobadas, cero fallos/errores/omitidas.
  La base usada es temporal; no se modificaron los datos reales.
- Pendiente evaluar precision con tickets reales del negocio. No incluye
  recorte/enderezado automatico, varias fotos, app movil o registro de compras.
- No se genero MSI nuevo ni se hizo commit.


## 2026-11-27 - Correccion de OCR tras prueba con ticket real

- La foto incluia mano, pantalla y teclado. El OCR leia tambien el fondo y
  el filtro anterior admitia encabezados del proveedor como productos.
- Se agregaron ReceiptImageService y ReceiptRegion: recorte sugerido del
  papel claro, ampliacion de imagen pequena, borde blanco, correccion leve
  de inclinacion y recorte manual sobre la imagen mostrada. No se modifica
  la foto original ni se envia informacion fuera de la computadora.
- ReceiptImportController y receipt-import.fxml permiten seleccionar un
  rectangulo arrastrando, Recortar seleccion y releer, desactivar Detectar
  papel y volver a Foto completa. Zoom invalida la seleccion anterior.
- Se ajustaron la segmentacion de Tesseract y el umbral adaptativo.
- ReceiptImportService delimita la seccion de productos cuando reconoce
  el encabezado; descarta filas de importes y pies, tolera lineas vacias
  entre nombre y precio y elimina codigos iniciales de la propuesta.
- Se verifico localmente con el ticket real del usuario: se obtienen tres
  propuestas tanto al leer la zona sugerida como al recortar su tabla.
  Persisten confusiones de caracteres, incluidas letras y 180G/1806.
  La revision humana sigue siendo obligatoria. No se guardaron esos productos.
- ReceiptImageServiceTest cubre coordenadas/copia del recorte, deteccion
  de papel y ampliacion; LocalReceiptOcrTest agrega regresion del formato
  multilinea y totales mal leidos. ReceiptPhotoReviewTest permite repetir
  la prueba local con -Docr.sample y -Docr.expectedRows sin versionar fotos.
- Maven -o verify: 40 pruebas aprobadas, sin fallos, errores ni omitidas
  al incluir la muestra local. La prueba de muestra se omite si no se aporta
  ocr.sample. Se usaron bases temporales y capturas en target/ui-review.
- No se genero un MSI nuevo, no se hizo commit y no se alteraron datos reales.


## 2026-11-27 - Importes del ticket y revision guiada

- El usuario pidio priorizar precision y visibilidad de importes, y corregir
  problemas al agregar/editar productos. Se mantiene funcionamiento offline.
- ReceiptAmounts y ReceiptAmountParser separan cantidad, precio unitario
  de compra y total. Se excluye IVA porcentual y se comprueba multiplicacion.
  Los valores ausentes no se convierten en cero; los incoherentes se avisan.
  Las cifras intermedias no interpretadas y orden inferido quedan senalados.
- El costo detectado nunca rellena el precio de venta. Estos datos son
  referencias en memoria; no se registro compra ni se agregaron campos de stock.
- Se compararon modelos fast y best con la misma foto. Queda tessdata_best
  4.1.0, con origen y SHA-256 actualizados en ocr/NOTICE.txt.
- LocalReceiptOcrService localiza encabezado/pie de tabla con coordenadas
  OCR y relee la region con otra segmentacion. Conserva recorte manual.
- La pantalla muestra producto, cantidad, precio de compra, total y aviso.
  Un formulario sustituye la edicion por doble clic. Sus bindings conservan
  cambios al cambiar de fila; nuevas filas se enfocan y no heredan datos.
- Los controles de recorte/zoom quedan fijos fuera del scroll de la imagen.
  Releer solicita confirmacion si hay ediciones pendientes. Guardar muestra
  el numero seleccionado y se bloquea si falta nombre/categoria/modalidad/precio.
- ReceiptAmountParserTest cubre separadores, IVA, texto pegado al precio,
  ambiguedad, desbordamiento y multiplicaciones incoherentes. FxmlLoadingTest
  verifica edicion, alternancia de filas, alta/baja de propuestas y bloqueo.
- Maven -o verify con foto real: 44 pruebas aprobadas, sin omitidas. La
  prueba exige tres filas, costos 2000/2700/24500 y coherencia de cantidades
  y totales. Siguen existiendo errores de nombres/presentaciones que deben
  revisarse; este resultado no garantiza precision con otros proveedores.
- No se alteraron datos reales ni se guardaron los productos de la foto.
  Archivos de comparacion y capturas permanecen en target, fuera de Git.

- Verificacion final posterior: 45 pruebas aprobadas, sin fallos/errores
  ni omitidas. Incluye encabezado Descripcion mal reconocido sin quitar
  la presentacion del nombre. La etiqueta Incluir al guardar es visible
  y accionable. La comparacion por lineas no se adopto en produccion
  porque no mejoro el resultado global; sigue disponible solo en diagnostico.

## 2026-11-27 — Protección de borradores y catálogo con acciones explícitas

- Se aplicaron las prioridades de la auditoría UX: pantallas conservadas durante la sesión, aviso de cierre, protección de devolución y de ambos cierres del OCR.
- Productos pasa a catálogo completo y diálogo para crear/editar, con filtros conservados, búsqueda corregida y prevención de duplicados también en alta manual.
- La venta devuelve identidad del ticket desde la transacción y separa guardado de presentación. El carrito verifica cambios de catálogo antes de cobrar; vaciar requiere confirmación.
- Vista previa retorna según origen, se consolida Historial y devoluciones y la campana pasa a Estado. Los mensajes OCR permanecen y se anticipa el límite de longitud del nombre.
- Maven offline verify: BUILD SUCCESS, 52 pruebas, 51 satisfactorias y una opcional de foto real omitida. Base aislada en target/ux-final-test-data; datos reales preservados.
- Registro detallado, archivos y pendientes: reviews/2026-11-27-mejoras-usabilidad-implementadas.md. Se generó JAR; no se regeneró instalador ni se reinició la ventana del usuario.

## 2026-11-27 — Flujos de catálogo en una sola ventana

- El usuario señaló que el lector de tickets se superponía al catálogo y quedaba cortado. Se adoptó ventana única para tickets, Excel y alta/edición manual.
- ProductWorkspaceController/product-workspace.fxml alojan estas tareas en el centro de Productos, conservando cabecera y menú. App gestiona retorno, protección de salida y actividad; los controladores no crean Stage de trabajo.
- Se conservan filtros/selección, confirmación de descarte y guardado antes de volver. Una tarea en curso bloquea salida/cierre y muestra progreso indeterminado.
- El layout del OCR usa el espacio disponible y mantiene Guardar dentro del área visible. Se eliminaron retornos duplicados en el pie de las importaciones.
- Prueba integrada verifica igual número de ventanas al abrir los tres flujos, retorno al catálogo original, cancelación del descarte/cierre principal y posición del botón Guardar.
- Maven -o verify: BUILD SUCCESS; 52 pruebas, 51 satisfactorias y una de foto real omitida. APPDATA aislado en target/single-window-final-data. Sin cambios a datos reales.
- Prompt 60 y PROJECT_CONTEXT incorporan la gestión de ventanas. Detalles en reviews/2026-11-27-navegacion-una-ventana.md. La instancia abierta debe reiniciarse para cargar el cambio; no se forzó su cierre.

## 2026-11-27 — Revisión por fila y cancelación del lector de tickets

- Se continuó con los pendientes UX-13/15/16: estados por fila, identidad compartida, duplicados activos/inactivos y dentro del lote, y revalidación del catálogo antes de guardar.
- ProductRules comparte reglas de campos; ProductIdentity unifica claves. ReceiptCatalogSnapshot/ReceiptRowReview y ReceiptReviewException permiten revisión sin consultas por pulsación y conflictos localizados al guardar.
- ReceiptImportController conserva foto y ediciones hasta obtener un resultado nuevo. Cancelar descarta el resultado y espera la salida real del trabajador; las escrituras no se interrumpen a medias. LocalReceiptOcrService comprueba interrupción entre etapas.
- Maven -o verify: BUILD SUCCESS; 60 pruebas, 59 satisfactorias y una opcional de foto real omitida. Datos aislados en target/receipt-validation-final-data. Se revisó captura de validación en vivo; no se afirma mejora nueva de precisión del OCR.
- Archivos, escenarios y pendientes: reviews/2026-11-27-ocr-validacion-cancelacion.md. JAR actualizado; instancia abierta e instalador requieren actualización/reinicio según corresponda.
## 2026-11-27 — Excel con progreso/cancelación, teclado y tamaños compactos

- Se avanzó en UX-16/17/18 del prompt 60: lectura Excel con progreso, relectura y preservación de vista previa; escritura protegida. Confirmación del destino final de plantilla cuando se añade .xlsx y ya existe.
- BackgroundOperation comparte ciclo de trabajo y cancelación entre Excel y OCR, conservando la espera por salida real del trabajador.
- Ctrl+F contextual, Esc de retorno, Enter para cantidades, etiquetas asociadas y errores visibles/accesibles. Formulario de producto desplazable con acciones fijas.
- Pruebas de acciones visibles a 1180×720, 1024×640 y 900×560. Capturas compactas inspeccionadas; no equivalen a validar DPI real.
- Se corrigió un atributo duplicado de FXML detectado durante la integración. Verificación final Maven -o verify: BUILD SUCCESS, 64 pruebas; 63 satisfactorias y una opcional de foto real omitida. APPDATA aislado en target/excel-keyboard-final-data.
- Registro y archivos: reviews/2026-11-27-excel-teclado-diseno-compacto.md. Continúan pendientes respaldo/restauración, pruebas físicas de teclado/DPI/impresora y medición de operaciones síncronas.

## 2026-11-27 — Botones más visibles y criterio de revisión en prompts

- Se reforzaron borde, fondo, texto y estados de botones; importaciones y alta manual desde ticket tienen iconos/jerarquía visibles. Deshabilitados quedan grises y legibles; zoom solo está disponible con imagen.
- A solicitud del usuario, el prompt 60 incluye revisión obligatoria de intención, jerarquía, habilitación, estados, feedback, seguridad, teclado y tamaños, con matriz de evidencia. Prompts 10/40 remiten a ese criterio.
- 16 pruebas de interfaz e iconos satisfactorias. Capturas Productos/lector integrados inspeccionadas; sin datos reales alterados. Detalle: reviews/2026-11-27-botones-contraste-coherencia.md.

## 2026-11-27 — Reorganización del lector tras observar una fila manual

- Se atendió la aclaración del usuario sobre el formulario comprimido: bienvenida contextual, listado/editor laterales y foto/herramientas en pestaña separada. Los accesos sin contexto desaparecen del flujo manual.
- Estado breve de revisión, fila nueva con nombre provisional, referencias de compra ocultas para manuales y selección de inclusión visible. Se preservan correcciones al cambiar pestañas y se bloquean accesos de edición durante operaciones.
- El prompt 60 ahora exige revisar densidad y altura útil con datos reales de prueba; botones visibles no bastan.
- Se inspeccionaron capturas inicial y manual completada. Maven -o verify final: BUILD SUCCESS; 66 pruebas, 65 satisfactorias y una opcional de foto real omitida. APPDATA aislado en target/receipt-layout-final-data.
- Detalle y archivos: reviews/2026-11-27-lector-formulario-lateral.md. Instancia abierta requiere reinicio; no se forzó el cierre ni se alteraron datos reales.

## 2026-11-27 — Selección del producto y plano de carga

- Se atendió la solicitud de abrir datos solo al seleccionar. Lectura/reinterpretación ya no abren la primera fila; quitar una fila limpia el editor; crear manualmente abre la nueva fila por intención explícita.
- Se reprodujo con la casilla real un fallo donde se marcaba la segunda fila pero el editor seguía mostrando la primera. Se agregó manejador de acción que selecciona el producto correspondiente y la regresión ahora pasa.
- Durante procesamiento se sustituye bienvenida/resultados por un plano con título según operación, archivo, actividad y cancelación cuando corresponde. Se conserva recuperación y bloqueo seguro de escrituras.
- Prompt 60 reforzado para distinguir fila activa/inclusión/editor y revisar los controles reales y estados de carga.
- Verificación final Maven -o verify: BUILD SUCCESS, 67 pruebas, 66 satisfactorias y una opcional de foto real omitida. APPDATA aislado en target/receipt-selection-final-data. Detalle: reviews/2026-11-27-ticket-seleccion-y-carga.md.


## 2026-11-27 — Confirmación de venta y lectura
Botón Confirmar venta con altura estable de 52 px para evitar texto recortado; total sin encogimiento. Se eliminó el indicador redundante superior del lector, conservando la carga central y el bloqueo de salida. Ver .ai/reviews/2026-11-27-confirmacion-venta-indicador.md. Validación: 20 pruebas UI/iconos satisfactorias con datos aislados y captura inspeccionada.


## 2026-11-27 — Stock básico y diagnóstico de botones

Se amplió el alcance por autorización del usuario: stock por unidad/peso con
advertencia que permite continuar ventas sin saldo, entradas y ajustes auditados,
conteos sin inventar existencias para productos anteriores, y reingreso optativo
por línea de devolución. Migración V4 aditiva. Stock y movimientos participan
en las transacciones de creación de producto, venta y devolución.

Se diagnosticó con jstack y el registro stderr de la sesión el fallo de botones:
la JVM antigua cargada desde target/classes conservaba ProductWorkspaceController
con progress mientras su FXML ya había eliminado ese control. El hilo JavaFX estaba
activo; no era bloqueo de otra aplicación. Se preparó start-preview.ps1 para iniciar
copias estables fuera del directorio de compilación, con comprobación de instancia
existente y copia de la base cerrada previa al inicio. No se forzó el cierre de la
venta pendiente. Ver .ai/reviews/2026-11-27-stock-y-arranque.md.

Validación de stock: mvn -o verify satisfactorio; 82 pruebas totales, 81 correctas y 1 opcional omitida. JAR actualizado, capturas inspeccionadas y sintaxis del lanzador comprobada. Sesión real pendiente de reinicio por carrito sin guardar; no se forzó su cierre.


## 2026-11-27 — Selección y vuelto visible
La selección de productos y líneas del carrito usa azul fuerte, texto blanco y borde lateral, conservando su distinción al cambiar foco. El producto elegido muestra su nombre completo junto a Cantidad. El resultado de efectivo se presenta junto al total, fuera del scroll: vuelto, importe faltante, espera de efectivo o división inválida. Actualización al escribir; Enter revisa el resultado y nunca confirma una venta. Casos de pago dividido cubiertos con efectivo como primer o segundo medio. Compilación y pruebas en copia separada bajo LOCALAPPDATA/demo/build-workspace para no cambiar target/classes de la instancia abierta. Ver .ai/reviews/2026-11-27-seleccion-vuelto.md.

Validación de selección/vuelto: 23 pruebas UI/iconos satisfactorias y captura final inspeccionada; JAR preparado desde compilación aislada. No se reinició la sesión con carrito pendiente.


## 2026-11-27 — Cobro rápido por teclado
Se implementó revisión inline y confirmación con dos pulsaciones separadas de Enter. Validaciones de pago compartidas con SaleService antes de habilitar la revisión, guardado condicionado a revisión vigente, Esc para corregir y protección ante repetición de tecla o acciones en cola. Se mantienen la revisión de precios y el consentimiento explícito de vender con faltante. La pantalla queda preparada para otro cliente y el último ticket se abre bajo demanda.

Verificación completa satisfactoria: 89 pruebas, 88 correctas y una opcional omitida; validación final adicional de interfaz e iconos: 29 correctas. Se comprobaron fallos reales de SQLite, conservación del carrito, pago insuficiente/dividido, repetición, corrección, precio cambiado, venta con faltante, ticket opcional y foco en búsqueda. Se compiló fuera de target/classes de la sesión abierta y se preparó el JAR actualizado. Informe: .ai/reviews/2026-11-27-cobro-dos-enter.md.


## 2026-11-28 — Venta por teclado y prompt reutilizable 70
- Nuevo prompt genérico .ai/prompts/70-optimizacion-ventas-teclado.md, enlazado en .ai/README.md. Define recorrido completo, foco, búsqueda asíncrona, revisión de dos Enter, bloqueos monetarios, prevención de duplicados y recuperación, sin imponer moneda, stock o hardware a futuros proyectos.
- En Nueva venta, Enter busca con los resultados de la consulta vigente. Si hay una coincidencia pasa a cantidad; con varias, deja elegir con flechas y Enter. Cambiar filas con flechas conserva el foco en la lista. Un clic deliberado en una fila lleva a cantidad.
- Cantidad válida y Enter agrega y devuelve a buscar; errores conservan el valor y foco. Peso exige gramos explícitos. Ctrl+F conserva el atajo existente. F4 pasa al campo pendiente del cobro o a Revisar cobro si es no efectivo; no confirma por sí solo y conserva Esc/dos Enter.
- La lista se limpia al cambiar la consulta, informa búsqueda o error y permite Enter para reintentar. Se descartan tareas antiguas y no se cambia el foco si el cajero pasó a otra tarea.
- 32 pruebas de interfaz/iconos satisfactorias; comprobación focalizada ampliada de búsqueda tardía y recorrido completo: 2 pruebas correctas. JAR preparado desde compilación aislada, sin modificar datos reales ni cerrar la instancia abierta. Detalle: .ai/reviews/2026-11-28-venta-teclado-prompt70.md.


## 2026-11-28 — Preferencia de claridad visual y prompt 80
El usuario indicó que el exceso de letras e instrucciones satura la vista. Antes de cualquier cambio de diseño, FXML, CSS o mensajes es obligatorio leer .ai/prompts/80-claridad-visual-y-reduccion-texto.md y aplicar su evaluación de densidad. La regla está en AGENTS.md de la raíz, .ai/AGENTS.md, guías de diseño/revisión y referencias de prompts 10, 40, 60 y 70.

Se priorizan etiquetas breves, datos organizados, ayuda bajo demanda y un solo lugar por mensaje. No se resuelve reduciendo fuentes/contraste ni escondiendo errores, vuelto, importes o consecuencias de confirmar. Los textos operativos esenciales deben conservarse.

Primera aplicación: Nueva venta sin subtítulo e instrucciones repetidas; Atajos abre/cierra la ayuda; revisión en tabla y pagos breves; vuelto y total visibles sin repetir explicaciones. Mensajes de cantidad junto al campo, errores de cobro sin duplicación y confirmación de guardado breve. Los productos con stock desconocido conservan Sin registrar en sus datos sin un aviso repetitivo en cada carrito; los faltantes conocidos siguen mostrándose y deben aceptarse al confirmar.

33 pruebas de interfaz/iconos satisfactorias; capturas de pago, revisión y pago dividido inspeccionadas, con estados y límites compactos. Compilación aislada y JAR preparado; no se cerró la sesión ni se modificaron datos reales. Alcance limitado a Nueva venta; no se afirma que todas las pantallas del sistema hayan sido rediseñadas. Detalle: .ai/reviews/2026-11-28-claridad-visual-prompt80.md.


## 2026-11-28 — Aplicación ampliada del prompt 80
Se aplicó la claridad visual al catálogo, Categorías, Historial, formulario de producto, gestión de stock, Excel y revisión de tickets. Se retiraron subtítulos redundantes; las instrucciones de formato y lectura pasan a ayuda desplegable. Se conservan restricciones de importación, consecuencias de conteos y devoluciones, errores por fila y confirmaciones.

En tickets se eliminan instrucciones repetidas entre encabezado, lista, editor y pie. La referencia de compra se organiza como cantidad, costo por unidad y total, sin copiar costo a precio de venta. La ayuda de precio aparece solo con referencia de ticket. Los productos marcados con errores siguen mostrando el detalle y bloqueando Guardar. Durante lectura/guardado se muestra solo el plano de progreso con cancelación cuando corresponde, sin duplicar el estado en el pie.

Excel conserva un aviso breve de que solo crea productos nuevos; formato y límites se consultan bajo demanda. Los errores siguen visibles y el archivo debe corregirse antes de importar. Stock explica brevemente si una operación suma, resta o reemplaza el saldo; se añadió protección del estado sin operación seleccionada.

Panel principal y ticket impreso revisados sin retirar datos: contienen indicadores o datos del comprobante necesarios. Nueva venta conserva la limpieza anterior. No se cambiaron reglas monetarias, cálculos, transacciones ni impresiones.

Verificación completa: 95 pruebas, 94 satisfactorias y una foto opcional omitida; comprobación adicional de estado vacío de Stock satisfactoria. Capturas de catálogo, Excel, stock y lector inspeccionadas. JAR preparado mediante compilación aislada, sin cerrar la aplicación ni tocar datos reales. Informe: .ai/reviews/2026-11-28-prompt80-pantallas.md.


## 2026-11-28 — Edición contextual del carrito y foco visible
Aplicando los prompts 60, 70 y 80, Nueva venta muestra Actualizar/Quitar y el campo de edición solo cuando hay una línea seleccionada. Sin selección las acciones están deshabilitadas. Enter sobre una línea abre la edición con el valor seleccionado; Esc la cierra sin aplicar lo escrito y retira errores de esa edición. Quitar una línea limpia la selección para no editar otra por accidente.

Se creó ScrollFocus para que F4, la recuperación de errores y el regreso con Esc enfoquen y revelen el campo correspondiente dentro del scroll. Se verificó el efectivo del segundo medio a 900×560, incluyendo el cambio de altura al mostrar el vuelto. No se añadieron instrucciones permanentes: las teclas de edición se explican solo en Atajos.

Antes de modificar el borrador se comprueban subtotal y total proyectado. Una cantidad o precio que exceda el rango no agrega una fila ni deja un cambio parcial. La revalidación de precios también comprueba el total antes de reemplazar el carrito. Se retiró el aviso duplicado al actualizar precios y se corrigió el singular de líneas.

Verificación completa: 99 pruebas, 98 satisfactorias y una foto opcional omitida. Ajustes finales de error y gramática comprobados con dos pruebas focalizadas. Capturas de pago dividido compacto y acciones contextuales inspeccionadas. Compilación y datos aislados; JAR preparado sin cerrar la instancia real. Informe: .ai/reviews/2026-11-28-carrito-contextual-foco.md.

## 2026-11-28 — Jornada simulada automatizada
Se añadió ShiftSimulation y su entrada opcional en FxmlLoadingTest. Se completaron 20 ventas y tres devoluciones con JavaFX y SQLite aislada: bruto 255.000 Gs, reembolsos 12.000 Gs y neto 243.000 Gs. Se verificaron pagos, vuelto, existencias, dos Enter, repetición de tecla, cancelaciones, navegación, fallo transaccional y reintento, advertencias por faltante y devolución excesiva. Suite completa: 100 pruebas, 99 satisfactorias y una foto opcional omitida. Sin cambios de producción ni datos reales. La prueba se habilita con -Dpos.shiftSimulation=true. Quedan teclado físico, comodidad del cajero e impresión real. Informe: .ai/reviews/2026-11-28-jornada-simulada.md.

## 2026-11-28 — Atajos legibles y ayuda sin comprimir la venta
La ayuda de Nueva venta usa filas de tecla/acción en lugar de una etiqueta multilínea truncada. Atajos/Ocultar atajos sustituye temporalmente la lista conservando datos y selección, sin ventanas nuevas ni cambios financieros. Capturas revisadas a 1180 × 720 y 900 × 560. Suite completa inicial: 98 satisfactorias y dos opcionales omitidas; tras ajuste final, JavaFX: 38 satisfactorias y una opcional omitida. JAR preparado sin cerrar la instancia real. Prioridad siguiente: nombres e importes en tablas y comodidad del cobro compacto. Informe: .ai/reviews/2026-11-28-atajos-legibles.md.

## 2026-11-28 — Política vigente: ticket automático al guardar
El usuario pidió sustituir la apertura bajo demanda: después del segundo Enter y del guardado exitoso se abre automáticamente la vista previa en la misma ventana. La impresión continúa siendo voluntaria. Nueva venta o Esc vuelve al formulario limpio y enfoca Buscar; Último ticket permite recuperar el comprobante. No se debe restaurar el comportamiento anterior solo porque figure en entradas históricas o auditorías previas.
Una unidad muestra su importe una sola vez; varias unidades y peso conservan cálculo y subtotal. Total, pagos, recibido y vuelto se mantienen. Foco neutral al abrir el ticket; recuperación específica de búsqueda al salir. Suite completa: 100 pruebas, 99 satisfactorias y una foto opcional omitida, incluida jornada de 20 ventas y tres devoluciones con conciliación correcta. JAR preparado sin cerrar instancia real ni alterar datos del negocio. Informe: .ai/reviews/2026-11-28-ticket-automatico.md.

## 2026-11-28 — Primera ronda de agentes para usabilidad
Por petición del usuario se coordinaron tres agentes en paralelo (ventas; catálogo/stock; historial/tickets), con integración y pruebas centralizadas. Siete fallos corregidos: cantidad parcial de devolución deshabilitada, casilla de reingreso heredada, búsqueda detrás de Atajos, error de búsqueda fuera de contexto, motivo de stock demasiado largo sin explicación, desaparición de errores al editar otro campo y acciones de categoría sobre filas ocultas. Se preservan dos Enter, ticket automático, impresión voluntaria y stock advertido.
Suite completa: 105 pruebas, 104 correctas y una foto opcional omitida, incluida jornada de 20 ventas y tres devoluciones conciliada. Seis verificaciones focalizadas finales correctas y capturas con CSS inspeccionadas. JAR preparado con datos y compilación aislados, sin forzar cierre real. Pendiente prioritario confirmado: Total/Neto y nombres recortados en tablas; también protección de cantidad de devolución aún sin Agregar y foco de errores. Informe y matriz: .ai/reviews/2026-11-28-equipo-usabilidad.md.

## 2026-11-28 — Cuatro especialistas con diseño dedicado
El usuario pidió cuatro especialistas más coordinador: Diseño UX/UI, Ventas/cobro, Catálogo/inventario e Historial/tickets. En esta ronda las revisiones se reunieron en tandas y la implementación/pruebas fueron centralizadas. El diseñador revisó capturas finales.
Carrito agrupa nombre completo y cantidad/precio con subtotal separado. Historial agrupa ticket/fecha y reserva Total/Neto; tarjetas adaptables y Ver ticket sin elisión. Catálogo envuelve nombre/categoría, reserva precio y Estado, y omite Modalidad redundante porque la unidad está en el precio. Componente reutilizable TableReadability calcula alturas/ancho y ofrece respaldo horizontal. Estados de catálogo diferenciados sin instrucciones permanentes.
Suite completa: 108 pruebas, 107 correctas y una foto opcional omitida. Ajustes visuales finales verificados con 47 pruebas JavaFX satisfactorias, incluida jornada de 20 ventas y tres devoluciones conciliada. JAR final preparado sin forzar cierre ni tocar datos reales. Pendientes: tablas del detalle derecho de Historial y precios en búsqueda compacta; edición de devolución sin Agregar; validación física. Informe: .ai/reviews/2026-11-28-cuatro-especialistas-diseno.md.

## 2026-11-29 — Casilla de inclusión: selección no equivale a incluir
Se revisó con cuatro especialistas el cuadro azul sin marca del lector. La prueba previa confirmó sincronía al marcar, sin estado indeterminado; el estilo Modena podía heredar el azul de la fila activa en una caja desmarcada. Se corrigió mediante clase CSS local compartida por casilla de tabla/editor, sin cambiar binding ni importación. Desmarcada blanca, marcada azul con marca blanca. Prueba ampliada de modelo/editor/contador, Space, cambio de fila y colores: 46 pruebas JavaFX correctas y una opcional omitida. Capturas inspeccionadas, JAR preparado, datos reales intactos. No se confirmó otro caso igual en pagos/stock/Excel. Informe: .ai/reviews/2026-11-29-casilla-inclusion.md.


## 2026-11-29 — Investigación con replica-entrepreneur
Se aplicó la habilidad al producto propio, comparando necesidades de pequeños comercios: 20 registros públicos (17 reseñas y tres publicaciones), cuatro plataformas y siete páginas. Muestra exploratoria, no validación de mercado paraguayo ni cumplimiento de la meta100+. El clasificador local produjo recuentos, sin descartes/duplicados, distinguiendo evidencia débil y señales mixtas. Dirección propuesta: continuidad local y facilidad de mostrador; priorizar legibilidad, recuperación, verificación offline, carga revisada e impresión real. Resumen diario y vencimientos son hipótesis sujetas a confirmación; no se cambiaron código, reglas ni alcance. Entregables en replica/fixes.md y replica/feedback.md; informe .ai/reviews/2026-11-29-analisis-emprendedor.md.


## 2026-11-29 — Respaldos y continuidad del mostrador
Se implementó Respaldos (exportación consistente, validación, hash aprobado, restauración al reiniciar con copia previa y bloqueo de segunda instancia). Se protege globalmente el trabajo pendiente/ocupado. Devoluciones incluye cantidad/reingreso no agregados como borrador; búsqueda y detalles de historial agrupan datos para conservar lectura e importes. No cambia dinero, dos Enter, ticket automático ni impresión voluntaria. Aceptación de ticket controlado verifica precio de venta distinto al costo y fila excluida sin persistir.
Suite completa aislada: 121 pruebas, 120 correctas y una foto opcional omitida, incluida jornada simulada. Prueba complementaria de borradores PASSED; última revisión visual de Respaldos y JAR documentados en .ai/reviews/2026-11-29-respaldos-y-continuidad.md. Quedan validación con encargado e impresión física; borradores viven en memoria, no en respaldo. No se alteraron datos reales.


## 2026-12-02 — Importes del proveedor y menú contextual de productos
Lectura de ticket: costo por unidad y total de compra siempre disponibles, cantidad bajo el nombre en tabla compacta, importes medidos y nombres envueltos. Soporte de centavos cero y porcentaje de IVA intercalado; columnas ambiguas no se convierten en costos aparentemente válidos. Encabezado tolera Descripción deteriorada si se reconocen Cantidad/Total; importes inciertos advierten al revisar. Precio de venta sigue independiente; no cambia stock ni se añadió módulo de compras.
Por solicitud del usuario, Gestionar stock/Editar/Desactivar pasan de tres botones inferiores al clic derecho sobre la fila. Se conserva confirmación y Reactivar para inactivos; zonas vacías no actúan sobre otra fila. Mayús+F10/tecla de menú disponibles. Misma ventana y filtros conservados.
Validación final aislada: 128 pruebas correctas, cero fallos/errores/omitidas, incluida foto original ticket.jpg con cantidades 10/10/1, costos 2000/2700/24500 y totales 20000/27000/24500; jornada simulada y capturas revisadas. No se garantiza OCR perfecto de miniaturas u otras fotos. Informe .ai/reviews/2026-12-02-lectura-proveedor-y-menu-productos.md. JAR actualizado sin reemplazar clases de la instancia abierta ni usar datos reales en pruebas.


## 2026-12-02 — Stock con dos Enter y columnas de orden fijo
Enter en Cantidad/Motivo/Guardar abre revisión de stock sin escribir; otro Enter separado confirma una sola vez. Guardas de repetición, campos inválidos, cambios durante revisión y reintentos; Esc/Cancelar conserva datos. Enter con Cancelar enfocado cancela. Mismo flujo mediante mouse y devolución al catálogo tras guardar; repositorio/transacción y reglas de stock conservados.
Cuatro especialistas revisaron tablas por petición explícita del usuario. Se fija el orden de las 52 columnas FXML en 11 tablas con reorderable=false, incluidas ocultas; ajuste de ancho, ordenación, selección, casillas, contexto y scroll conservados. Categorías(ListView) y ticket(VBox/HBox) no requieren esa propiedad.
Verificación final aislada: 133 pruebas correctas, cero omitidas, con foto original y jornada simulada. Regresiones rojas previas de Enter y arrastre azul, y comprobación del gesto mientras ocurre. Capturas inspeccionadas; JAR actualizado sin modificar datos reales ni interrumpir borradores de la JVM abierta. Informe .ai/reviews/2026-12-02-stock-dos-enter-y-columnas-fijas.md.

## 2026-12-02 - Avisos compartidos y versión 1.0.3
Cuatro subagentes revisaron diseño, ventas, catálogo e historial/recuperación. AppDialogs y dialogs.css unifican legibilidad, botones, foco y acciones destructivas sin cambiar resultados ni flujo de teclado. Informe .ai/reviews/2026-12-02-avisos-compartidos.md.
134 pruebas correctas, sin fallos ni omitidas, con jornada simulada y foto real de referencia. MSI Windows x64 1.0.3 generado y extraído administrativamente; runtime incluido comprobado con Excel, SQLite/Flyway, recursos de avisos, formato es-PY y OCR nativo. jdeps analiza el JAR de aplicación y las dependencias por classpath para evitar el conflicto de módulos automáticos de POI. Prueba física de impresora y computadora limpia pendientes.
## 2026-12-02 - Habilidades JavaFX y criterios de diseño
Instaladas seis habilidades técnicas de JohannesRabauer/javafx-skills con revisión fijada. Evaluadas frente a las guías locales y prompts 60/80; añadidos criterios de roles CSS, diagnóstico, composición de avisos, teclado y evidencia visual. Informe .ai/reviews/2026-12-02-evaluacion-skills-javafx.md. Solo documentación: sin cambios en aplicación, datos ni instalador publicado.
## 2026-12-02 - Consolidación de guías por curandero
Criterios comunes de UI centralizados en .ai/skills/references/javafx-ui-criteria.md; entradas de diseño y revisión diferenciadas, prompts80/70 canónicos conservados. Respaldo recuperable de ambos originales fuera del repositorio. 24 enlaces locales verificados; informe .ai/reviews/2026-12-02-curandero-consolidacion-javafx.md.
## 2026-12-02 - Diseño de aviso de cambios pendientes
Aplicados criterios JavaFX consolidados: encabezado breve, icono semántico, consecuencia contextual y Seguir editando como opción inicial y predeterminada. CSS de avisos con espaciado y borde revisados; siete textos de descarte simplificados conservando consecuencias. Cuatro pruebas específicas correctas (Enter/Esc/descarte, estilo y dos casos de stock). JAR local actualizado; MSI/release anteriores no modificados. Informe .ai/reviews/2026-12-02-diseno-avisos-consolidado.md.

## 2026-12-02 - Publicación 1.0.4
Avisos mejorados y guías consolidadas. Validación final: 135 pruebas correctas, ninguna omitida, incluida jornada simulada y foto del proveedor. Un timeout inicial de jornada no se reprodujo en ejecución aislada ni en repetición completa. MSI 1.0.4 extraído/verificado, Java incluido comprobado; versión y UpgradeCode correctos. Informe .ai/reviews/2026-12-02-release-1.0.4.md.

## 2026-12-14 - Mejoras del análisis técnico
Aplicadas las mejoras de prioridad alta y media del análisis: busy_timeout de 5 s y claves foráneas por configuración de conexión (se mantiene el journal por defecto porque la restauración lo asume), formato único de fechas, registro de errores rotativo en %APPDATA%\demo\logs, respaldo automático diario con retención de 14 copias, PIN de encargado opcional para reembolsos, precios, stock y restauración (tarjeta en Respaldos), fábrica Services para que los controladores no creen repositorios, migración V5 (PIN e índice duplicado), retiro de TransactionService y CI en GitHub Actions. Nuevas pruebas de PIN, conexión, migración y respaldo automático. Pendientes: dividir NewSaleController y SaleHistoryController, formateador automático, caja diaria y anulación de ventas, actualización de JavaFX.
