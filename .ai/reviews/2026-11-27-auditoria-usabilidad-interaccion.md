# Auditoría de usabilidad y diseño de interacción — 27/11/2026

## Alcance y método

Aplicación del prompt `.ai/prompts/60-auditoria-usabilidad-interaccion.md` al POS JavaFX. Se revisaron FXML, estilos, navegación, controladores, servicios, repositorios, migraciones y cobertura de pruebas relacionada. Se consultaron `.ai/README.md`, `.ai/AGENTS.md`, `.ai/PROJECT_CONTEXT.md` y `.ai/skills/javafx-reviewer.md`.

Esta es una auditoría estática, apoyada por las capturas aportadas en la conversación. No se ejecutaron flujos interactivos ni pruebas nuevas, no se alteró la base de datos y no se modificó la aplicación. Las capturas anteriores pueden corresponder a versiones previas; no se atribuyen sus defectos visuales automáticamente al código actual. Las referencias son relativas a la raíz del repositorio y corresponden a la versión revisada.

La prioridad indica impacto: Alta requiere atención antes del uso operativo habitual; Media causa confusión o trabajo evitable; Baja corresponde a acabado. No se identificó un daño crítico reproducido durante esta revisión. Un camino de error confirmado en código no implica que ese fallo se haya producido en el negocio.

## Diagnóstico principal

El problema predominante es la falta de un contrato consistente entre selección, edición, navegación y conservación del trabajo. Cambiar de contexto puede sustituir silenciosamente lo que el usuario estaba preparando. Después aparecen acciones con nombres distintos que hacen lo mismo y validaciones que llegan tarde. Cambiar colores o bordes no resolvería esas causas.

Productos, Categorías y el lector de tickets concentran los problemas de creación/edición. Nueva venta e Historial concentran los riesgos de pérdida de borradores y recuperación. El panel inicial concentra expectativas incorrectas sobre accesos y notificaciones. Esta concentración es cualitativa por los caminos revisados, no una medición de incidentes reales.

## Mapa de tareas y pantallas

| Área | Tarea | Interacción actual | Riesgo principal |
|---|---|---|---|
| Panel inicial | Consultar resumen y abrir módulos | Indicadores, accesos rápidos, campana | Accesos con promesas diferentes y mismo destino |
| Productos | Buscar, crear, editar, activar/desactivar | Tabla y formulario permanente | Modos implícitos y descarte de edición |
| Categorías | Mantener clasificación y apariencia | Lista, formulario, activar/eliminar | Formulario puede quedar en modo incoherente |
| Nueva venta | Buscar, agregar, ajustar, cobrar | Catálogo, carrito y medios de pago | Borrador y recuperación posterior al guardado |
| Historial | Buscar venta, consultar y devolver | Lista y detalle largo con devolución | Cambio de selección borra preparación |
| Vista previa | Consultar/imprimir ticket | Pantalla independiente y diálogo del sistema | Retorno pierde contexto |
| Excel | Preparar plantilla, revisar, importar | Diálogo con validación del lote | Correcciones requieren salir del flujo |
| Foto de ticket | Recortar, interpretar, corregir y crear | Foto, tabla, editor y texto OCR | Descarte, mensajes y validación tardía |
| Configuración | Tienda, impresora y respaldos | Acceso deshabilitado | Funcionalidad pendiente de habilitar |

## Hallazgos priorizados

### UX-01 — Alta — Navegación descarta borradores

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/App.java:30` carga un FXML nuevo al cambiar de módulo. Los controladores llaman directamente a ese mecanismo; por ejemplo `gestor/src/main/java/pos/controller/NewSaleController.java:291`. No hay conservación central de borradores ni guardia de salida en este camino.

**Disparador y efecto:** preparar un carrito o formulario, entrar a otro módulo y regresar. Se crea otra instancia de la pantalla y el trabajo pendiente no se recupera. También afecta filtros y selección del historial.

**Propuesta:** conservar borradores de venta y estado de consulta; definir una guardia común para formularios modificados. Evitar confirmaciones cuando no existe trabajo pendiente.

**Aceptación:** dado un carrito con productos, al consultar el catálogo y volver conserva cantidades y cobro pendiente; en un formulario modificado, cancelar la salida conserva todos los campos. Cerrar la aplicación también debe tener una política explícita.

### UX-02 — Alta — La venta puede estar guardada aunque el formulario permita reintentar

**Evidencia: camino de fallo confirmado por código; fallo no inducido.** `gestor/src/main/java/pos/controller/NewSaleController.java:266` guarda y luego consulta el número de ticket antes de `resetSale()`. La transacción ya se confirma en `gestor/src/main/java/pos/repository/SaleRepository.java:53`; la consulta posterior puede lanzar una excepción en `SaleRepository.java:23`.

**Disparador y efecto:** si esa consulta falla después del commit, el catch exterior muestra error y el carrito sigue lleno. El operador puede repetir la operación creyendo que no se guardó. Existe riesgo de duplicación, no evidencia de una duplicación ocurrida.

**Propuesta:** devolver identificador y número de ticket desde la operación de guardado; pasar inmediatamente a estado «Venta guardada». Separar los fallos de consulta o presentación de los fallos de persistencia.

**Aceptación:** al simular un fallo posterior al commit hay una sola venta; la interfaz confirma su guardado y ofrece recuperar/imprimir el ticket sin volver a cobrar.

### UX-03 — Alta — Cambiar de venta borra una devolución pendiente

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/SaleHistoryController.java:409` limpia líneas, motivo y referencia al mostrar otra venta; `SaleHistoryController.java:381` recarga y selecciona resultados.

**Disparador y efecto:** preparar una devolución y seleccionar otra fila o volver a buscar. Se pierde la preparación sin una decisión explícita.

**Propuesta:** conservar borrador asociado a la venta o confirmar su descarte antes de cambiar selección/filtros. Mantener visible el ticket al que corresponde el reembolso.

**Aceptación:** cancelar un cambio de venta conserva líneas, cantidades, motivo y referencia; confirmar el descarte cambia de venta sin mezclar borradores.

### UX-04 — Alta — Cerrar el OCR no protege correcciones pendientes

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/ReceiptImportController.java:122` contiene `confirmDiscard()` para releer. Sin embargo, el cierre de ventana en la línea 233 solo comprueba `busy`, y `close()` en la línea 236 cierra directamente.

**Disparador y efecto:** corregir varios nombres/precios y pulsar Cerrar o la X. Se pierde el trabajo sin el aviso que sí aparece al releer.

**Propuesta:** compartir una política de salida para botón y X; distinguir el cierre posterior a un guardado exitoso del abandono voluntario.

**Aceptación:** ambos cierres preguntan si hay cambios; cancelar conserva las correcciones. Tras guardar, el diálogo cierra sin un aviso incorrecto de descarte.

### UX-05 — Media — «Nuevo producto» y «Limpiar» tienen el mismo efecto

**Evidencia: confirmado por código y coherente con la captura aportada.** `gestor/src/main/resources/pos/products.fxml:97` y `products.fxml:163` llaman a `clearForm()`; `gestor/src/main/java/pos/controller/ProductController.java:183` borra campos y selección. El formulario ya está visible en `products.fxml:127`.

**Impacto:** se promete iniciar una acción distinta cuando solamente se reinicia el panel existente; además, limpiar una edición cambia silenciosamente al modo creación.

**Propuesta:** adoptar la preferencia expresada por el usuario: catálogo como pantalla principal, «Nuevo producto» abre un diálogo de creación y una acción «Editar» abre el mismo formulario con el producto seleccionado. Cancelar debe cerrar; «Restablecer», si existe, debe tener un efecto distinto y explicado.

**Aceptación:** hay un único acceso principal al alta; crear y editar muestran títulos inequívocos; cancelar no altera la tabla ni pierde filtros.

### UX-06 — Media — Seleccionar otra fila sobrescribe el formulario de producto

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/ProductController.java:306` carga los campos del producto seleccionado sin comprobar modificaciones. La pérdida de selección también puede restablecer el editor.

**Impacto:** un clic de consulta destruye una edición; la selección de tabla actúa como una orden implícita de cambiar de tarea.

**Propuesta:** selección para consultar y acción explícita para editar, o guardia de cambios si se conserva el panel integrado. Proteger también la apertura de importaciones, que limpian el formulario tras un resultado exitoso (`ProductController.java:235` y `:253`).

**Aceptación:** seleccionar, buscar o importar no elimina una edición modificada sin decisión del usuario.

### UX-07 — Media — La búsqueda puede ocultar productos después de borrar el filtro

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/ProductController.java:281` consulta usando el texto actual y guarda solo ese subconjunto; `:296` aplica los cambios posteriores únicamente sobre esa lista. El listener de búsqueda está en `:94`.

**Disparador:** buscar un nombre, recargar mediante «Incluir inactivos» o guardar, y borrar la búsqueda. Los elementos excluidos en la consulta anterior no vuelven a la lista.

**Propuesta:** elegir una sola estrategia: lista completa más filtro local, o consulta actualizada en cada búsqueda. No filtrar localmente una base ya reducida sin recargarla.

**Aceptación:** al limpiar la búsqueda reaparece todo el catálogo correspondiente al estado del filtro de inactivos, sin tener que salir del módulo.

### UX-08 — Media — Categorías puede mostrar «Editar» sin entidad seleccionada

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/CategoryController.java:240` asigna `selectedCategory` y retorna si es null, conservando campos/título. `:89` decide crear o actualizar exclusivamente según esa selección.

**Disparador y efecto:** editar una categoría y filtrar hasta que desaparezca de la lista. Si se pierde la selección, pueden quedar datos y título de edición, pero guardar toma el camino de creación. La validación puede bloquear un nombre repetido, aunque no corrige la incoherencia de modo.

**Propuesta:** separar estado del editor y selección; al perder selección, mantener explícitamente el borrador o salir del modo edición con protección.

**Aceptación:** el título, la acción principal y la entidad que se guardará siempre coinciden; filtrar nunca convierte una edición en un alta inadvertida.

### UX-09 — Media — Vaciar carrito es irreversible dentro del flujo

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/NewSaleController.java:284` ejecuta `cartLines.clear()` sin confirmación ni restauración.

**Impacto:** un clic accidental elimina toda la preparación, con costo creciente en ventas largas.

**Propuesta:** ofrecer «Deshacer» inmediatamente o una confirmación contextual cuando haya contenido. Priorizar una recuperación breve que no ralentice cada operación.

**Aceptación:** una activación accidental permite recuperar exactamente las líneas y cantidades previas.

### UX-10 — Media — Volver del ticket pierde el contexto y fuerza Historial

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/TicketPreviewController.java:149` siempre carga `history`; `gestor/src/main/java/pos/App.java:34` sustituye la pantalla.

**Impacto:** al reimprimir se pierden filtros/selección; después de cobrar, el retorno lleva al historial aunque la siguiente tarea habitual sea otra venta.

**Propuesta:** distinguir origen y siguiente tarea: «Volver a la venta consultada» y «Nueva venta», conservando estado del historial.

**Aceptación:** reimprimir desde un filtro vuelve al mismo filtro y ticket; finalizar una venta permite empezar otra sin atravesar el historial.

### UX-11 — Media — «Devoluciones» abre el mismo destino genérico que Historial

**Evidencia: confirmado por código.** `gestor/src/main/resources/pos/primary.fxml:130` y `:133` usan `openHistory`; no se transmite un propósito de devolución al destino.

**Impacto:** la etiqueta promete un flujo específico, pero exige que el usuario descubra qué hacer dentro del historial.

**Propuesta:** mantener «Historial y devoluciones» como acceso único o abrir el historial en modo guiado de devolución, solicitando primero el ticket. No crear un módulo separado sin necesidad.

**Aceptación:** cada acceso tiene una diferencia comprensible o se consolida; entrar a devolver indica el siguiente paso.

### UX-12 — Media — Campana con contenido de estado y navegación

**Evidencia: confirmado por código.** `gestor/src/main/resources/pos/primary.fxml:23` usa una campana; `gestor/src/main/java/pos/controller/PrimaryController.java:18` abre un menú con estado de base de datos y acceso al historial.

**Impacto:** la campana funciona como botón, pero no representa un sistema de notificaciones. El problema actual es semántico; no corresponde afirmar que el clic está sin implementar.

**Propuesta:** sustituirla por «Estado del sistema» con icono apropiado y contenido coherente, o retirarla hasta tener avisos reales definidos.

**Aceptación:** el nombre, icono y contenido describen la misma función; el usuario no espera alertas inexistentes.

### UX-13 — Media — Duplicados tratados de manera diferente según vía de alta

**Evidencia: confirmado por código.** El alta manual pasa por `gestor/src/main/java/pos/service/ProductService.java:30` y su validación no comprueba identidad duplicada; la tabla de productos no define unicidad de nombre en `gestor/src/main/resources/db/migration/V1__create_catalog.sql:7`. La importación sí comprueba nombre/categoría/modalidad en `gestor/src/main/java/pos/repository/ProductRepository.java:104`.

**Impacto:** la misma combinación puede aceptarse manualmente y rechazarse en importación. En OCR, el aviso de coincidencia se calcula al interpretar (`gestor/src/main/java/pos/service/ReceiptImportService.java:52`) y no se recalcula al editar; el conflicto definitivo puede llegar al guardar todo el lote.

**Propuesta:** acordar una política común de identidad, advertir por fila antes de confirmar y ofrecer revisar/reactivar el existente. Respetar variantes legítimas; no bloquear solo por parecido de nombre.

**Aceptación:** los tres caminos responden igual ante la misma combinación y el OCR identifica la fila conflictiva sin descartar las otras correcciones.

### UX-14 — Media — Mensajes útiles del OCR se sobrescriben al terminar

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/ReceiptImportController.java:152` establece instrucciones específicas; `:219` finaliza con `setBusy(false)`, que llama a `updateSaveButton()` (`:210`) y reemplaza el texto por el contador genérico.

**Impacto:** una lectura sin productos puede perder la orientación para recortar o corregir. Los estados de operación, calidad de lectura y validación compiten por una sola etiqueta.

**Propuesta:** separar mensaje de lectura, estado de procesamiento y resumen de selección. Mantener las instrucciones relevantes hasta la siguiente acción.

**Aceptación:** tras una imagen sin productos sigue visible qué debe hacer el usuario; seleccionar una fila no borra un error importante.

### UX-15 — Media — OCR permite marcar «completo» antes de todas las validaciones

**Evidencia: confirmado por código.** `gestor/src/main/java/pos/controller/ReceiptImportController.java:246` comprueba campos básicos, mientras `gestor/src/main/java/pos/service/ProductService.java:82` impone longitud máxima del nombre; además hay restricciones del lote al guardar. «Producto completo» no garantiza que pueda persistirse.

**Impacto:** se invita a confirmar y luego se devuelve un error tardío. La coherencia aritmética de importes tampoco demuestra que el nombre, envase o presentación se hayan leído bien.

**Propuesta:** compartir reglas de validación y mostrar errores por fila, distinguiendo «campos completos», «listo para guardar» y «requiere revisión visual». Mantener separado costo de compra y precio de venta.

**Aceptación:** un nombre de más de 100 caracteres se identifica antes del guardado; revisar importes nunca certifica automáticamente la precisión del OCR.

### UX-16 — Media — Tareas largas con escape y retroalimentación limitados

**Evidencia: confirmado por código; tiempos reales pendientes de medir.** Excel y OCR usan tareas en segundo plano, pero deshabilitan cierre y no ofrecen cancelación (`gestor/src/main/java/pos/controller/ProductImportController.java:85`, `ReceiptImportController.java:218`). Otras operaciones, como guardar venta y cargar historial, siguen siendo llamadas síncronas desde eventos (`NewSaleController.java:256`, `SaleHistoryController.java:381`).

**Impacto:** una lectura lenta no ofrece recuperación visible; una operación SQLite lenta puede bloquear la interfaz. No se midió bloqueo en este turno.

**Propuesta:** indicador indeterminado y descripción de etapa; cancelación segura para lectura/previsualización. Durante escritura explicar que se está guardando y resolver su resultado antes de permitir reintentos. Llevar operaciones costosas fuera del hilo de UI cuando lo justifique la medición.

**Aceptación:** una lectura lenta mantiene la ventana responsiva y permite cancelar sin guardar; una escritura muestra un único resultado sin duplicar operaciones.

### UX-17 — Media — Accesibilidad y adaptación requieren una política común

**Evidencia: ausencia de configuración confirmada; impacto visual pendiente de validación manual.** La búsqueda en `gestor/src/main` no encontró asociaciones `labelFor` ni aceleradores propios. Hay controles estándar con comportamiento de teclado nativo; no se afirma que carezcan de navegación por Tab. `gestor/src/main/java/pos/App.java:23` fija tamaño inicial pero no mínimo principal. El OCR establece mínimo 1050×600 (`ProductController.java:250`) y combina tabla, editor y barras de acciones.

**Impacto:** las etiquetas visibles no están asociadas explícitamente a sus campos; falta una política de foco y atajos para tareas repetidas. DPI alto y ventanas pequeñas necesitan validación, sin dar por confirmado un recorte actual.

**Propuesta:** asociar etiquetas, definir foco al abrir/cerrar diálogos y documentar pocos atajos consistentes. Validar dimensiones antes de imponer un mínimo; priorizar acciones principales siempre alcanzables.

**Aceptación:** altas y venta se completan con teclado; el foco vuelve al control de origen; no se ocultan acciones a 1180×720 y 1366×768 con escala del sistema acordada. Verificar también 125 % y 150 %.

### UX-18 — Baja — Densidad, nombres truncados y estilos difíciles de mantener

**Evidencia: truncamiento observado en la captura de Productos; causas de espacio confirmadas en código.** `gestor/src/main/resources/pos/products.fxml:109` reparte una tabla de cinco columnas junto a un formulario de 320 px (`:127`). `gestor/src/main/java/pos/controller/ProductController.java:258` no agrega tooltip propio a nombres, a diferencia del importador. `gestor/src/main/resources/pos/styles.css:681` contiene reglas finales que vuelven a definir selectores anteriores, y las cabeceras/tablas usan tipografía de 11–12 px en `:695` y `:445`.

**Impacto:** distinguir presentaciones largas exige esfuerzo. Las sobreescrituras y navegación repetida entre FXML facilitan divergencias; la duplicación de código por sí sola no demuestra un defecto visible.

**Propuesta:** ampliar catálogo al sacar el formulario permanente, permitir consultar nombres completos, establecer tipografía/espaciado comunes y extraer la estructura compartida de navegación después de definir el comportamiento.

**Aceptación:** dos productos con prefijo largo y presentación diferente se distinguen sin adivinar; una modificación de navegación se aplica consistentemente a los módulos.

## Redundancias: qué conservar y qué cambiar

Conservar los accesos rápidos del panel junto al menú lateral: son rutas útiles a tareas frecuentes. Conservar la selección de filas y «Incluir al guardar» en OCR si ambas representan el mismo estado y se mantienen sincronizadas: un control sirve para revisar el lote y el otro para editar la fila activa. Conservar lista y editor en revisión OCR: el contexto de la foto justifica esa disposición.

Revisar o eliminar la equivalencia «Nuevo producto»/«Limpiar», el acceso «Devoluciones» sin flujo específico y la campana que repite estado/historial. Una misma función con dos nombres distintos perjudica más que dos accesos claramente equivalentes.

## Pendientes y límites de alcance

- Configuración está anunciada como próxima y deshabilitada (`gestor/src/main/resources/pos/history.fxml:64`). Tienda, impresión, copias/restauración y temas figuran en `.ai/PROJECT_CONTEXT.md:75`. Es una brecha conocida de alcance implementado, no un botón que accidentalmente dejó de responder. Habilitar una vía de respaldo/restauración debe ser un requisito de preparación para uso real, con pruebas de restauración en una base aislada.
- Stock, arqueo/apertura/cierre de caja, códigos de barras y facturación están fuera de la primera versión (`.ai/PROJECT_CONTEXT.md:26`). Su ausencia no se cuenta como defecto UX.
- El OCR propone altas de catálogo; no registra compras ni stock. Las cantidades y costos del comprobante son referencia. No copiar automáticamente costo de compra a precio de venta.
- La precisión del OCR sigue requiriendo pruebas con tickets variados, fotos inclinadas, sombras, nombres largos, múltiples unidades y separadores monetarios. La captura anterior muestra errores de texto, pero no se ejecutó un corpus nuevo ni se calculó una tasa de precisión.
- Impresión física, contraste medido, lector de pantalla y rendimiento requieren pruebas específicas. No se consideran aprobados por cargar correctamente un FXML.

## Fortalezas que conviene preservar

Separación entre controlador, servicio y repositorio; transacciones de venta e importación; revisión explícita del OCR sin selección automática ni copia del costo a venta; plantilla y previsualización Excel; confirmación de reembolsos; posibilidad de reimprimir. La búsqueda de productos de Nueva venta ya utiliza tareas y descarta respuestas antiguas (`NewSaleController.java:349`). No conviene reemplazar esas protecciones durante el rediseño.

## Plan recomendado

1. **Protección del trabajo y recuperación:** UX-01 a UX-04 y UX-09. Empezar por `App.java`, `NewSaleController`, `SaleHistoryController` y `ReceiptImportController`. Incorporar verificaciones dirigidas para fallo posterior al commit y conservación de borradores.
2. **Catálogo coherente:** UX-05 a UX-08 y UX-13. Rediseñar Productos con alta/edición explícitas según la preferencia del usuario; aplicar un contrato equivalente en Categorías. Corregir la búsqueda antes de cambios cosméticos.
3. **Flujos guiados:** UX-10 a UX-16. Retorno de ticket según origen, entrada clara a devolución, estado del sistema coherente, validación por fila y mensajes OCR persistentes.
4. **Acabado y preparación operativa:** UX-17/18, estructura compartida, revisión de legibilidad y respaldo/restauración. No bloquear la protección de datos esperando un rediseño completo.

No es necesario rediseñar todas las pantallas al mismo tiempo. El primer cambio visible recomendado es Productos, pero la recuperación posterior al guardado de ventas y la protección de borradores tienen prioridad técnica superior.

## Matriz de validación propuesta — pendiente de ejecución

Todas las pruebas deben usar una base aislada y comprobar tanto pantalla como efecto persistente.

| Caso | Acción | Resultado esperado |
|---|---|---|
| Navegación con carrito | Agregar 15 líneas, cambiar de módulo y volver | Carrito y cantidades conservados |
| Venta confirmada con fallo posterior | Inyectar error al recuperar ticket | Una venta, confirmación de guardado y recuperación sin nuevo cobro |
| Edición de producto | Modificar precio, seleccionar otro y cancelar salida | Precio pendiente conservado |
| Búsqueda | Buscar, alternar inactivos y limpiar búsqueda | Catálogo completo del filtro actual |
| Alta/edición | Crear, editar, cancelar y volver a buscar | Acción y título coinciden; filtros conservados |
| Categoría filtrada | Editar y excluir por búsqueda | No cambia silenciosamente de edición a alta |
| Devolución pendiente | Preparar líneas y cambiar venta/filtro | Confirmación o borrador conservado, nunca mezcla de tickets |
| OCR: cierre | Editar filas, cerrar con botón y con X | Misma protección; cancelar conserva todo |
| OCR: lectura vacía | Cargar imagen sin productos | Instrucción de recuperación permanece visible |
| OCR: nombres/importes | Tickets con errores, IVA y presentaciones parecidas | Referencias monetarias separadas; revisión humana explícita |
| Duplicados | Misma combinación manual, Excel y OCR | Política uniforme y error localizado antes de persistir |
| Excel con errores | Archivo con una fila inválida | Ningún guardado parcial; fila y corrección comprensibles |
| Impresión | Cancelar diálogo, impresora ausente y reintentar | Venta conservada; reimpresión sin duplicación |
| Retorno del ticket | Abrir desde búsqueda y desde venta nueva | Conserva consulta u ofrece nueva venta según origen |
| Teclado y escala | Tab/Shift+Tab/Enter/Escape; 100/125/150 % | Foco visible, acciones alcanzables y etiquetas comprensibles |
| Respaldo | Copiar y restaurar en base aislada | Datos recuperables y resultado explicado |

Las pruebas existentes (`gestor/src/test/java/pos/FxmlLoadingTest.java` y pruebas de servicios/base) cubren partes del comportamiento y renderizado, pero no sustituyen estos recorridos. No se ejecutaron nuevamente para esta entrega documental.

## Resultado y siguiente paso

18 hallazgos: 4 de prioridad Alta, 13 Media y 1 Baja. No representan 18 fallos reproducidos manualmente: el informe distingue evidencia estática, observación visual y validación pendiente.

Priorizar una intervención acotada: protección de borradores y resultado definitivo de venta; después, catálogo con «Nuevo producto» y «Editar» explícitos. Así el rediseño reduce errores reales además de mejorar la estética.