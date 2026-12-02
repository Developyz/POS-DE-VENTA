# Optimización de ventas y atención rápida con teclado

Lee primero `.ai/README.md`, `.ai/AGENTS.md`, `.ai/PROJECT_CONTEXT.md` y las guías de interfaz, arquitectura y revisión que existan en el proyecto. Usa también `60-auditoria-usabilidad-interaccion.md` si está disponible. Respeta las instrucciones del usuario y las decisiones más recientes.

Actúa como especialista en experiencia de cajeros, diseño de interacción y desarrollo de puntos de venta. Optimiza el recorrido completo de una venta para atender una fila con menos clics, desplazamientos y cambios de foco, conservando la revisión y la integridad del cobro.

## Contexto y alcance

Antes de cambiar código, identifica plataforma, moneda y precisión, venta por unidad o peso, medios de pago, hardware existente, impresión, política de stock, permisos y arquitectura real. Obtén esas decisiones del proyecto; no supongas que todos los negocios trabajan igual.

No incorpores lector de barras, crédito, stock, descuentos, cobro por Internet, impresión automática o módulos nuevos solo para agilizar. Usa lo que ya existe y solicita únicamente las decisiones que afecten dinero, datos o alcance y que no estén resueltas. Adapta las teclas al sistema operativo y evita conflictos con los controles y atajos existentes.

Si se pide una auditoría o propuesta, entrega un diagnóstico sin modificar el sistema. Si se autoriza implementar, completa el recorrido elegido y su verificación; no te limites a cambiar colores o añadir atajos sueltos.

## Objetivo operativo

El cajero debe poder buscar o identificar un artículo, elegirlo, ingresar cantidad o peso, agregarlo, repetir la operación y cobrar con el menor esfuerzo razonable. Después de guardar debe quedar preparado para el siguiente cliente.

Reduce pasos innecesarios; no elimines validaciones o decisiones importantes para lograr menos pulsaciones. La velocidad no se mide solo por el número de clics: considera también correcciones, búsquedas ambiguas, lectura de importes y recuperación de errores.

## Recorrido de productos

1. Define un foco inicial visible y un acceso para volver a la búsqueda sin borrar el carrito.
2. Para búsqueda por nombre, permite escribir y confirmar sin depender del mouse. Con coincidencia única puede pasarse a cantidad; con varias, muestra una selección clara y permite elegir con flechas antes de pasar al campo correspondiente.
3. Cambiar de fila con flechas no debe expulsar el foco de la lista. Un clic deliberado puede llevar a cantidad; pulsar el encabezado o el scroll no debe hacerlo.
4. Distingue unidad y peso. Conserva la precisión acordada; no asumas un peso ni reutilices una cantidad de otro producto. Selecciona el texto cuando facilite reemplazar un valor predeterminado.
5. Enter en cantidad agrega únicamente datos válidos. Si falla, conserva lo escrito y deja el foco donde se corrige. Si tiene éxito, devuelve al punto de búsqueda sin agregar otra unidad por una repetición de tecla.
6. Mantén nombre completo, selección y subtotal legibles. No ocultes lo elegido al pasar el foco al campo de cantidad o al cobro.
7. Si la búsqueda es asíncrona, Enter debe esperar los resultados de la consulta vigente. Nunca selecciones una fila de la consulta anterior. Descarta respuestas antiguas, permite reintentar errores y evita que una respuesta tardía robe el foco del cobro u otra pantalla.

## Acceso al cobro

Ofrece una tecla documentada para ir al cobro sin confirmar la venta. Elige un atajo que no choque con el entorno; no conviertas combinaciones de cierre del sistema en acciones de venta.

Si falta un dato, enfoca el primer campo pendiente. Si todo es válido, enfoca la siguiente acción. Un carrito vacío no inicia cobro. Usar mouse o teclado debe aplicar las mismas reglas.

## Cobro en dos pasos

Como patrón recomendado, sujeto a las decisiones del proyecto:

1. El cajero ingresa el pago y el efectivo recibido cuando corresponde. Los importes se actualizan al escribir; no hace falta guardar para calcular el vuelto.
2. El primer Enter valida y abre una revisión clara dentro del mismo contexto, sin registrar dinero. Deben poder verificarse total, medios, importes aplicados, efectivo recibido y vuelto.
3. El segundo Enter, después de soltar la tecla, confirma únicamente esa revisión vigente. Debe existir una alternativa equivalente mediante botones con etiquetas claras.
4. Esc regresa a corregir sin perder el carrito ni los pagos. Volver a cambiar productos, cantidades, precios relevantes o medios de pago invalida la revisión anterior.
5. Abrir un desplegable, elegir un medio, navegar una tabla o ingresar una cantidad no debe disparar una confirmación financiera por un Enter global.

Mantener Enter presionado no cuenta como dos pulsaciones. Protege también doble clic, eventos repetidos o en cola y reintentos. Un indicador temporal en memoria no garantiza por sí solo ausencia de duplicados después de una caída: revisa las garantías persistentes existentes y no afirmes más de lo que se comprobó.

## Bloqueos del cobro

No permitas avanzar a revisión ni confirmar cuando:

- El carrito esté vacío o una cantidad, peso, producto o importe sea inválido.
- Falte efectivo para la parte que corresponde pagar en efectivo.
- El pago dividido esté incompleto, use combinaciones no admitidas o sus importes no sumen el total.
- Falte seleccionar un medio o exista un dato obligatorio pendiente.
- La revisión se haya vuelto inválida por un cambio posterior.

Explica qué falta y conserva los datos útiles. Distingue estos bloqueos monetarios de advertencias que el negocio permita aceptar, como vender con faltante de stock. No cambies la política de stock sin autorización; si se permite continuar, la aceptación debe ser explícita y visible.

## Claridad visual

- Mantén total, vuelto o importe faltante y acción siguiente distinguibles de los mensajes secundarios.
- Distingue efectivo recibido, importe aplicado y vuelto; el vuelto de un pago dividido se calcula solo sobre la parte en efectivo.
- Diferencia vacío, insuficiente, exacto y superior al importe. No uses únicamente color para comunicar el estado.
- El resumen debe poder leerse sin buscar un mensaje pequeño dentro de un scroll. Destacarlo no debe comprimir tanto el formulario que deje de ser cómodo ingresar el pago.
- Usa nombres breves, iconos del sistema visual existente, foco visible y ayudas de teclado junto a la tarea. Evita muchas ventanas, confirmaciones redundantes o instrucciones repetidas.
- Comprueba tamaños habituales y compactos con datos cargados, nombres largos, importes grandes y pagos divididos; no basta una captura vacía.

## Guardado y siguiente cliente

Guarda venta, detalles, pagos y efectos de inventario relacionados con las transacciones que correspondan. Valida en la capa de negocio y revalida datos que puedan haber cambiado antes de persistir; no dependas solo del estado de un botón.

Distingue fallo de guardado de fallo posterior de impresión o vista previa. Si la venta ya quedó guardada, informa ese resultado y ofrece recuperar el comprobante sin cobrar otra vez. Si no se guardó, conserva el carrito y exige una nueva revisión válida para reintentar.

Después de confirmar, limpia una sola vez los datos de esa venta, actualiza los resultados afectados y devuelve el foco al inicio del siguiente cliente. Evita abrir automáticamente una vista previa que interrumpa cada operación. La impresión y apertura automáticas solo se aplican cuando estén acordadas; debe existir acceso al último ticket y al historial.

Conserva borradores al navegar según la política del proyecto. No pruebes con ventas reales ni cierres una sesión con trabajo pendiente para actualizarla sin resolver su conservación. Si compilas mientras el sistema está abierto, utiliza una versión aislada para no mezclar recursos nuevos con código ya cargado.

## Verificación obligatoria

Usa datos aislados y recorre, al menos:

- Coincidencia única, múltiples resultados, sin resultados, error y búsqueda lenta con respuesta antigua.
- Flechas y selección con foco fuera de la tabla, unidad y peso, cantidad inválida y regreso a buscar.
- Acceso al cobro con carrito vacío, un campo pendiente y pago válido.
- Efectivo vacío, insuficiente, exacto y superior; pago no efectivo; pago dividido válido e inválido, con efectivo en cualquiera de sus posiciones admitidas.
- Primer Enter sin escritura, Enter sostenido, liberación y segundo Enter, Esc y cambios entre pulsaciones.
- Doble clic, varios Enter, error real o inyectado de persistencia y reintento sin perder el carrito.
- Cambio de catálogo y, si existe, stock entre revisión y confirmación.
- Venta guardada con fallo de comprobante, acceso al último ticket y siguiente cliente sin duplicar la venta anterior.
- Navegación por Tab y Shift+Tab, foco visible, tamaños compactos y conflictos de atajos.

Prueba el despacho de eventos y el efecto persistente, no solo llamadas directas a los métodos. Verifica navegación con el widget real cuando sea posible. Distingue pruebas automatizadas de validación con teclado físico, pantalla táctil, impresora, lector o escalado del sistema operativo que siga pendiente.

## Entrega

Guarda un informe fechado en el lugar de revisiones del proyecto con:

- Flujo anterior y propuesto, indicando dónde se ahorran acciones.
- Mapa de teclas y foco por estado, incluidas salidas y errores.
- Matriz de acciones, habilitación, resultado visible y efecto persistente.
- Casos probados, resultados y limitaciones pendientes.
- Archivos modificados y forma de ejecutar la versión preparada sin afectar una sesión abierta.

Mide clics, pulsaciones o tiempos solo si realmente se observaron. No inventes mejoras porcentuales ni generalices rendimiento desde una captura.

Criterio de aceptación: un cajero puede completar una venta habitual con teclado, entender la próxima acción, corregir errores y preparar el siguiente cliente sin operaciones financieras involuntarias ni pérdida de trabajo. Las excepciones deben respetar las reglas del negocio y ofrecer una recuperación clara.

Antes de proponer o implementar cambios visuales o de mensajes, aplica también `.ai/prompts/80-claridad-visual-y-reduccion-texto.md`. Revisa la cantidad de texto visible y evita instrucciones repetidas; no ocultes información crítica para reducir densidad.
