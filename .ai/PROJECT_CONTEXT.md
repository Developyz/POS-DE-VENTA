# Contexto del proyecto

Este archivo reúne las decisiones funcionales, visuales y técnicas
de POS DE JAVA. Las reglas marcadas como propuestas deben confirmarse
antes de implementar el flujo correspondiente.

## Información general

- Proyecto: POS DE JAVA
- Nombre técnico actual de la aplicación: `demo`
- Título visible actual: `demo - POS`
- Nombre comercial definitivo: pendiente
- Proveedor: com.develo
- Versión objetivo: 1.0.3
- Idioma: español
- Plataforma inicial: Windows, en una sola computadora
- Moneda: guaraní paraguayo (PYG)
- Dominio: punto de venta para una tienda de alimentos y juguetes

## Alcance de la primera versión

La tienda vende postres, sándwiches, otros alimentos dulces y salados,
y juguetes. El sistema permite administrar el catálogo, registrar
ventas, imprimir tickets y gestionar devoluciones parciales.

Por decisión del usuario del 27/11/2026, se incorpora el control básico de stock:
conteo inicial opcional, entradas, conteos físicos, pérdidas y devoluciones aptas.
Las ventas descuentan stock en su misma transacción. Si no alcanza, se advierte
y se permite continuar con saldo negativo. Sin conteo inicial se muestra
«Sin registrar», sin inventar existencias ni descontar ventas históricas.
La apertura, el cierre y el arqueo de caja siguen fuera de esta versión.
El código de producto, el lector
de códigos de barras y la facturación quedan para una etapa posterior.

## Módulos

### Productos

- Crear, editar, buscar y desactivar productos.
- Registrar nombre, categoría, precio de venta y estado.
- Usar categorías como Postres, Salados y Juguetes.
- Buscar productos activos por nombre al armar una venta.

### Nueva venta

- Agregar productos al carrito y ajustar cantidades.
- Mostrar el precio unitario, el subtotal por línea y el total.
- Registrar el cobro en efectivo, por transferencia o con tarjeta.
- Permitir pagar con un solo medio o dividir el total entre dos.
- Mostrar el vuelto sobre la parte asignada a efectivo.
- Confirmar y guardar la venta antes de imprimir el ticket.

### Historial y devoluciones

- Buscar ventas por fecha o número de ticket.
- Consultar productos, cantidades, precios y pagos de cada venta.
- Abrir una venta y seleccionar qué productos y cantidades devolver.
- Registrar fecha, motivo, importe y medio de cada reembolso.
- Mantener la venta original y mostrar las devoluciones asociadas.
- Reimprimir el ticket desde el historial.

### Ticket interno

- Incluir nombre de la tienda, número de ticket, fecha y hora.
- Mostrar productos, cantidades, precios unitarios, subtotales y total.
- Mostrar el desglose por medio de pago y el vuelto cuando corresponda.
- Si falla la impresión, conservar la venta y permitir reintentar.
- Confirmar el tipo de impresora y el ancho de papel antes de definir
  el formato final.
 - Diseñar el ticket para una impresora térmica de 58 mm.
- Mostrar el peso y el precio por kilogramo en los productos
  vendidos por peso.
- Permitir vista previa y reimpresión desde el historial.
- Mientras no haya impresora, validar el diseño en la vista previa.
  Cuando se elija el modelo, probar el ancho imprimible real
  y la impresión en Windows.
- Si falla la impresión, conservar la venta y permitir reintentar.
- La facturación queda como ampliación futura.

### Configuración

- Configurar los datos de la tienda y las preferencias de impresión.
- Permitir crear y restaurar copias de respaldo de la información.
- Permitir elegir entre tema claro y oscuro.

## Reglas de negocio

- Una venta requiere al menos un producto y cantidades positivas.
- La suma de los importes aplicados debe ser igual al total de la venta.
- El efectivo entregado puede superar la parte pagada en efectivo.
  La diferencia es el vuelto y el importe aplicado a la venta permanece igual.
- Guardar la venta, sus detalles y sus pagos en una única transacción
  de base de datos.
- Conservar el nombre y el precio unitario aplicados en cada detalle
  de venta, aunque posteriormente se modifique el producto.
- La suma de cantidades devueltas por línea no puede superar la
  cantidad vendida. El importe se calcula con el precio original.
- Desactivar un producto lo retira de las ventas nuevas y conserva
  su información en el historial.
- Registrar los cobros en el POS. El procesamiento de transferencias
  y pagos con tarjeta se realiza por fuera de la aplicación.

## Entidades principales

- Producto y Categoría.
- Venta y Detalle de venta.
- Pago de venta. Cada registro guarda un medio y su importe.
- Devolución y Detalle de devolución.
- Configuración de la tienda.

## Diseño visual

- Antes de cambiar diseño o mensajes, leer el prompt 80 de claridad visual. Evitar saturación de texto y ayudas permanentes redundantes; mantener datos y advertencias esenciales.

- Priorizar la rapidez para buscar, agregar y cobrar productos.
- Mantener el total y la acción de cobro visibles en Nueva venta.
- Navegación principal: Nueva venta, Productos, Historial y Configuración.
- Usar JavaFX, FXML, CSS e iconos Ikonli.

## Decisiones técnicas

- Arquitectura: MVC + capa de servicios + repositorios DAO.
- Persistencia: SQLite mediante JDBC, con migraciones Flyway.
- Archivo de base de datos: `%APPDATA%\demo\pos_tienda.db` en Windows.
- Paquete base actual: `pos`.
- Empaquetado: jlink + jpackage.
- Actualizaciones: canal estable mediante GitHub Releases.
- La verificación de actualizaciones debe ejecutarse sin bloquear
  la aplicación. Las ventas y el historial funcionan sin Internet.

## Estado actual de implementación

- Versión actual: 1.0.3. El MSI se generó y su runtime fue
  verificado con Excel, SQLite, formato es-PY y OCR local. 134 pruebas correctas.
- Las vistas están en `gestor/src/main/resources/pos/`; la aplicación carga
  `primary.fxml` al iniciar.
- Los controladores de pantalla están en `pos.controller`; `App` y `Launcher`
  permanecen en el paquete raíz `pos`.
- Las vistas FXML declaran los controladores desde `pos.controller`.
- `pos.controller.AppController` permanece sin referencias desde FXML; revisar
  su propósito antes de eliminarlo.
- Los paquetes de negocio y persistencia son `model`, `service`, `repository`
  y `database`.
- Las migraciones Flyway están en `gestor/src/main/resources/db/migration/`.
- Los resultados de las verificaciones más recientes se registran al final de este documento y en .ai/reviews/.
- El nombre técnico aún es `demo`; cambiarlo requiere actualizar nombre de
  paquete, rutas de datos, configuración de jpackage y documentación.

El historial y los pendientes conocidos se registran en
`DEVELOPMENT_HISTORY.md`.



  ## Productos y unidades de venta

- Cada producto se configura para venderse por unidad o por peso.
- Los productos por unidad tienen precio unitario y aceptan
  cantidades enteras positivas.
- Los productos por peso tienen precio por kilogramo. El vendedor
  ingresa manualmente el peso en gramos al cargar la venta.
- El detalle de venta conserva la modalidad, la cantidad o el peso,
  el precio aplicado y el subtotal cobrado.
- Para productos por peso, calcular el subtotal multiplicando
  el precio por kilogramo por los gramos y dividiendo entre 1.000.
  Redondear el resultado al guaraní más cercano, con los empates
  hacia arriba.

## Devoluciones parciales y reembolsos

- Desde el historial, abrir la venta original y seleccionar
  los productos y la cantidad o el peso que se devuelve.
- Calcular el importe a partir del precio original de la línea.
  Tener en cuenta las devoluciones anteriores para evitar que
  las cantidades, los pesos o los importes superen lo vendido.
- Si se devuelve lo que queda de una línea, reembolsar su saldo
  pendiente para compensar diferencias de redondeo.
- Permitir un medio por reembolso: efectivo o transferencia,
  según lo acordado con el cliente. Los medios de la venta
  original se conservan en el historial.
- Registrar el reembolso después de entregar el efectivo
  o confirmar la transferencia. Guardar la venta asociada,
  la fecha y hora, el motivo, el importe y el medio utilizado.
  Para transferencia, permitir una referencia opcional.
- Guardar la devolución, sus detalles y el reembolso juntos
  en una única transacción de base de datos.
- Mostrar el total original, el total reembolsado y el importe
  neto de la venta en el historial.

## Ticket interno

- Diseñar el ticket para una impresora térmica de 58 mm.
- Mostrar el peso y el precio por kilogramo en los productos
  vendidos por peso.
- Permitir vista previa y reimpresión desde el historial.
- Mientras no haya impresora, validar el diseño en la vista previa.
  Cuando se elija el modelo, probar el ancho imprimible real
  y la impresión en Windows.
- Si falla la impresión, conservar la venta y permitir reintentar.
- La facturación queda como ampliación futura.

# Notas especiales

Priorizar experiencia de usuario, rapidez de captura de movimientos y claridad visual.

La aplicación debe sentirse moderna y cercana a una aplicación comercial lista para distribución.


## Importacion de productos desde Excel - confirmada el 2026-11-27

- Conservar el alta manual y agregar importacion desde .xlsx y .xls.
- Plantilla con Nombre, Categoria, Modalidad (Unidad o Peso) y Precio de venta.
- Para Peso, el precio es por kilogramo. Importes enteros positivos en PYG.
- Las categorias deben existir y estar activas. Los productos nuevos se crean activos.
- Mostrar vista previa y errores por fila antes de confirmar. Si hay errores,
  no guardar el lote. Guardar todos los productos en una sola transaccion.
- Rechazar repetidos por nombre, categoria y modalidad, incluso inactivos.
  No actualizar precios existentes mediante esta importacion.
- Limites de la primera implementacion: 5000 filas y 10 MB. Sin formulas.
- El negocio recibe tickets de algunos proveedores; otros no entregan comprobante.
  No se presupone que el proveedor entregue Excel. La lista puede prepararse
  internamente. Registrar un producto una vez no equivale a registrar cada compra.
- Lectura de fotos de tickets, registro de compras y costo de compra no estan
  incluidos en esta importacion y requieren definir alcance por separado.


## Lectura local de tickets desde fotos - confirmada el 2026-11-27

- Se agrega a Productos la opcion Leer foto de ticket, separada de Excel.
- Funciona sin Internet con Tesseract/Tess4J y modelo espanol incluido.
  No se transmiten fotos ni texto a servicios externos.
- Una foto JPG/PNG por lectura, hasta 20 MB y 20 megapixeles.
- Preprocesamiento: recorte sugerido de papel claro, ampliacion de imagenes
  pequenas, escala de grises y correccion de inclinacion leve. Permite girar
  90 grados, recuperar la foto completa y seleccionar un rectangulo para
  recortar y releer solo la tabla de productos. El recorte sugerido puede
  fallar; siempre debe revisarse. No se corrige la curvatura del papel.
- Mostrar foto ampliable, texto reconocido editable y filas sugeridas.
- El OCR puede confundir lineas, caracteres y presentaciones. Muestra cantidad,
  precio unitario de compra y total cuando puede extraerlos; verifica su
  coherencia aritmetica y senala datos ausentes o dudosos. No convierte
  paquetes/cajas ni usa esos importes como precio de venta automaticamente.
- Ninguna fila se marca ni se abre automáticamente después de leer. La persona
  elige una fila o pulsa su casilla para abrir el editor de ese mismo producto,
  revisa el nombre, elige categoría activa y modalidad, escribe su precio de
  venta y marca Incluir al guardar. Crear una fila manual abre esa nueva fila.
- Guardar solo filas seleccionadas, con las validaciones y transaccion
  existentes. Rechazar duplicados sin actualizar el catalogo anterior.
- El ticket y el texto se procesan en memoria, sin crear archivo historico
  de comprobantes. No se registra una compra ni se modifica stock.
- Probado con imagenes sinteticas y con un ticket real del negocio. La
  seleccion de su tabla produjo tres propuestas, con caracteres que aun
  requieren correccion. No se garantiza lectura exacta. App movil para captura
  guiada, multiples fotos y servicios en linea siguen fuera de este cambio.

## Interacción y protección de trabajo — confirmada el 2026-11-27

- Productos usa catálogo completo con alta/edición explícitas en el área central de la ventana principal. Volver o cancelar protege cambios y conserva filtros del catálogo.
- La navegación conserva pantallas y borradores durante la sesión. Cerrar la aplicación con trabajo pendiente permite cancelar o descartar; no implica guardado automático ni recuperación ante caída.
- Cambiar venta/búsqueda protege la devolución pendiente; cerrar OCR por botón o X protege correcciones. Vaciar carrito requiere confirmación.
- La operación de venta devuelve identificador y número de ticket en la misma transacción. La vista previa es posterior al guardado y retorna según su origen.
- La identidad duplicada nombre/categoría/modalidad también se valida en alta/edición manual, incluyendo inactivos.
- Verificación actual: 51 pruebas satisfactorias y una opcional de foto real omitida. Detalles y pendientes en reviews/2026-11-27-mejoras-usabilidad-implementadas.md.

## Ventana única de trabajo — confirmada el 2026-11-27

- Por preferencia del usuario, la revisión de tickets, importación Excel y creación/edición de productos sustituyen el contenido central de Productos, conservando cabecera y menú.
- No abrir ventanas de trabajo superpuestas para estos flujos. Usar Volver al catálogo y mantener sus filtros y selección.
- La navegación y el cierre principal protegen correcciones pendientes. Durante lectura o escritura en curso se bloquea la salida y se muestra actividad.
- Los selectores de archivo y confirmaciones puntuales siguen siendo diálogos del sistema; no son pantallas adicionales de trabajo.
- Sustituye la decisión anterior de usar un diálogo separado para alta/edición. Registro: reviews/2026-11-27-navegacion-una-ventana.md.

## Revisión de filas OCR y cancelación — confirmada el 2026-11-27

- La revisión por fila comparte reglas de campos e identidad con Productos. Detecta coincidencias activas/inactivas y repetidos entre seleccionados; solo filas seleccionadas válidas habilitan Guardar.
- Editar valida contra una instantánea en memoria. Guardar vuelve a comprobar el catálogo y conserva la transacción atómica. Los conflictos se devuelven por fila sin perder correcciones.
- Lecturas, recortes y reinterpretación pueden cancelarse. La revisión anterior solo se reemplaza al completar con éxito. Si el motor nativo tarda en salir, se muestra Cancelando y se espera su fin antes de liberar la tarea.
- No se permite cancelar la escritura de productos. No hay una mejora nueva declarada de precisión OCR en esta entrega.
- Verificación: 59 pruebas satisfactorias y una de foto real omitida. Detalles: reviews/2026-11-27-ocr-validacion-cancelacion.md.
## Excel, teclado y diseño compacto — confirmados el 2026-11-27

- Excel muestra progreso de lectura por filas, permite cancelar y conserva la vista previa anterior ante cancelación/fallo. Releer archivo comprueba correcciones sin volver al selector.
- Excel y OCR comparten BackgroundOperation: no liberar la tarea antes de que el trabajador salga; no permitir cancelar escrituras a medias.
- Ctrl+F enfoca la búsqueda visible; Esc vuelve al catálogo protegiendo cambios; Enter permite agregar/actualizar cantidades. No se agregó confirmación automática de cobros mediante un atajo global.
- El formulario de producto desplaza sus campos manteniendo las acciones fuera del scroll y marca errores en el campo correspondiente.
- Etiquetas de campos asociadas y búsquedas/fechas con nombres accesibles. Acciones de tareas comprobadas a 1180×720, 1024×640 y 900×560; pendiente prueba con escalado real de Windows.
- Verificación: 63 pruebas satisfactorias y una de foto real omitida. Registro: reviews/2026-11-27-excel-teclado-diseno-compacto.md.

## Jerarquía y coherencia de botones — confirmadas el 2026-11-27

- Acciones principales: azul sólido. Accesos de flujo: azul claro con borde e icono. Acciones secundarias: fondo blanco con contorno y texto definidos. Deshabilitados: gris legible, claramente distinto de una acción disponible.
- Mantener estados normal/hover/presionado/foco/deshabilitado/ocupado coherentes entre módulos. No habilitar herramientas sin contexto para mejorar su apariencia.
- Aplicar la lista obligatoria de botones del prompt 60 tanto en auditoría como en creación y revisión de pantallas, mediante las referencias de los prompts 10 y 40.
- Verificación específica de esta intervención: 16 pruebas de interfaz/iconos satisfactorias y capturas inspeccionadas. Registro: reviews/2026-11-27-botones-contraste-coherencia.md.

## Lector de tickets: lista y formulario lateral — confirmado el 2026-11-27

- Para evitar la compresión observada por el usuario, Productos del ticket muestra lista a la izquierda y editor a la derecha. Foto, recorte y opciones avanzadas se consultan en otra pestaña cuando existe foto.
- Al inicio se muestran las acciones para cargar foto o agregar manualmente, sin formulario gris. En alta manual se ocultan referencias de compra inexistentes. Incluir permanece visible en la cabecera del editor y Guardar fuera del scroll.
- Esta distribución reemplaza la disposición anterior de foto a la izquierda y tabla/formulario apilados a la derecha. Se conserva ventana única, datos pendientes, validación y cancelación.
- Prompt 60 reforzado: comprobar el formulario con una fila cargada, no solo la visibilidad de botones o la pantalla vacía.
- Verificación: 65 pruebas satisfactorias y una opcional omitida. Registro: reviews/2026-11-27-lector-formulario-lateral.md.

## Selección explícita y pantalla de carga del ticket — confirmado el 2026-11-27

- Después de leer/reinterpretar no seleccionar automáticamente el primer producto. Mostrar datos solo al elegir una fila o accionar su casilla. Al añadir manualmente, abrir la fila creada; al quitarla, limpiar el editor sin abrir otra automáticamente.
- Una casilla del listado debe abrir el mismo producto sobre el que se actuó. Se corrigió un fallo reproducido donde el editor podía seguir mostrando la fila anterior.
- Durante lectura, recorte, interpretación o guardado, mostrar un plano central de procesamiento coherente con la operación. No mantener bienvenida, tabla ni formulario superpuestos. Cargar imagen muestra su nombre; cancelación conserva revisión previa y espera la salida real del trabajador.
- Verificación: 66 pruebas satisfactorias y una opcional de foto real omitida. Registro: reviews/2026-11-27-ticket-seleccion-y-carga.md.


## 2026-11-27 — Confirmación de venta y lectura
Botón Confirmar venta con altura estable de 52 px para evitar texto recortado; total sin encogimiento. Se eliminó el indicador redundante superior del lector, conservando la carga central y el bloqueo de salida. Ver .ai/reviews/2026-11-27-confirmacion-venta-indicador.md. Validación: 20 pruebas UI/iconos satisfactorias con datos aislados y captura inspeccionada.


## 2026-11-27 — Stock básico y arranque coherente
- Productos y búsqueda para venta muestran Disponible en unidades o gramos.
- Nuevo producto permite conteo inicial opcional. Importación Excel/OCR conserva stock desconocido; un ticket no equivale a un conteo físico actual.
- Gestionar stock es una tarea dentro de la ventana principal: inicializar, entrada, conteo, pérdida y devolución manual; exige motivo y registra movimiento con saldo. No repetir una devolución ya reingresada desde Historial.
- El cambio de modalidad se bloquea al registrar stock, para no reinterpretar unidades como gramos. Editar precios no modifica existencias.
- Cada línea de devolución permite solicitar reingreso de mercadería apta; sin marcar solo se devuelve dinero. Si el stock es desconocido, sigue desconocido hasta contar.
- Advertencia en carrito y confirmación «Vender de todos modos» cuando la cantidad supera el saldo. Cancelar conserva el carrito. No se reserva stock por agregar al carrito.
- Conteos físicos comprueban que el saldo no haya cambiado desde abrir el formulario; entradas y pérdidas se calculan sobre el saldo actual en transacción.
- Diagnóstico del fallo de botones: JVM anterior seguía ejecutándose desde target/classes mientras cambiaron FXML/controlador del indicador; NullPointerException this.progress, no bloqueo externo. El proceso no se cerró para proteger la venta pendiente.
- Nuevo gestor/scripts/start-preview.ps1 inicia una copia estable del JAR y dependencias bajo LOCALAPPDATA/demo/preview-builds, evita abrir otra instancia y copia la base cerrada antes de migrar. No usar target/classes para revisar mientras se compila.
- Ver informe .ai/reviews/2026-11-27-stock-y-arranque.md.

Validación de stock: mvn -o verify satisfactorio; 82 pruebas totales, 81 correctas y 1 opcional omitida. JAR actualizado, capturas inspeccionadas y sintaxis del lanzador comprobada. Sesión real pendiente de reinicio por carrito sin guardar; no se forzó su cierre.


## 2026-11-27 — Selección y vuelto visible
La selección de productos y líneas del carrito usa azul fuerte, texto blanco y borde lateral, conservando su distinción al cambiar foco. El producto elegido muestra su nombre completo junto a Cantidad. El resultado de efectivo se presenta junto al total, fuera del scroll: vuelto, importe faltante, espera de efectivo o división inválida. Actualización al escribir; inicialmente Enter solo revisaba el resultado. El flujo de cobro rápido con dos Enter acordado posteriormente sustituye ese comportamiento (ver sección siguiente). Casos de pago dividido cubiertos con efectivo como primer o segundo medio. Compilación y pruebas en copia separada bajo LOCALAPPDATA/demo/build-workspace para no cambiar target/classes de la instancia abierta. Ver .ai/reviews/2026-11-27-seleccion-vuelto.md.

Validación de selección/vuelto: 23 pruebas UI/iconos satisfactorias y captura final inspeccionada; JAR preparado desde compilación aislada. No se reinició la sesión con carrito pendiente.


## 2026-11-27 — Cobro rápido con dos Enter
- Primer Enter desde efectivo recibido, importe dividido o botón de cobro: valida y muestra revisión dentro de la misma pantalla, sin guardar.
- Si falta efectivo, el segundo importe es nulo/cero/mayor o igual al total, se repite un medio o falta seleccionar alguno, no avanza ni permite confirmar. Se explica el problema y se enfoca el campo pendiente.
- Segundo Enter tras soltar la tecla confirma la revisión vigente. Enter sostenido no sirve como segunda pulsación. Esc regresa a corregir conservando carrito e importes.
- Cambiar carrito, pago o volver a la pantalla invalida la revisión. Cambios de catálogo/stock detectados antes de guardar obligan a revisar otra vez. No se guarda sin revisión aprobada.
- El faltante de stock se muestra en la revisión y cambia el botón a Vender con faltante (Enter), conservando la autorización previa de vender con saldo negativo. No añade otro diálogo al flujo normal.
- Después de guardar se conserva la misma pantalla, se limpia el carrito una sola vez, se actualiza la búsqueda/stock y vuelve el foco a buscar productos. Ver / imprimir último ticket abre la vista previa solo por petición.
- Fallo de escritura conserva carrito y efectivo, anula la revisión y exige revisar otra vez para reintentar. No se autoimprime ni se abre ticket por cada venta.
- Validación completa: 89 pruebas, 88 correctas y una foto opcional omitida; comprobación final de interfaz tras reforzar el guardado y refresco: 29 pruebas correctas. Compilación y APPDATA aislados. Ver .ai/reviews/2026-11-27-cobro-dos-enter.md.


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
