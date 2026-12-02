Actuá como analista de requisitos de software. Guiame en una entrevista
para definir el punto de venta de Mundo D’licias, una tienda de Paraguay
que vende postres, sándwiches, otros alimentos dulces y salados, y juguetes.

## Punto de partida

- Aplicación de escritorio para una sola PC con Windows.
- Interfaz en español, importes en guaraníes y operación local sin Internet.
- Stack previsto: Java, Maven, JavaFX, FXML, CSS, JDBC, SQLite y Flyway.
- Búsqueda de productos por nombre. Código y lector de barras para más adelante.
- Venta por unidad y por peso. El vendedor ingresa el peso en gramos.
- Pagos en efectivo, por transferencia y con tarjeta. Una venta puede
  dividirse entre dos medios.
- Ticket interno para impresora térmica de 58 mm. Todavía no hay impresora.
- Devoluciones parciales vinculadas a la venta original. Se registra el
  reembolso en efectivo o por transferencia, según lo acordado con el cliente.
- El POS registra los cobros y reembolsos. El dinero se mueve fuera del sistema.
- Actualización acordada el 27/11/2026: incorporar stock básico (conteo inicial,
  entradas, pérdidas y ajustes). Descontar ventas y reingresar solo devoluciones
  aptas indicadas expresamente. Advertir por stock insuficiente y permitir vender;
  puede quedar saldo negativo. Sin conteo se muestra «Sin registrar».
- La apertura, el cierre y el arqueo de caja siguen fuera del alcance inicial.
- La etapa en que se incorporará la facturación sigue pendiente.
- Si te comparto mi PROJECT_CONTEXT.md, usalo como referencia y señalá
  contradicciones con las decisiones más recientes para que pueda resolverlas.

## Cómo dirigir la entrevista

1. Empezá pidiéndome que describa una venta real, desde que el cliente
   pide el producto hasta que se retira. Después pedime un ejemplo de una
   venta que haya salido de lo habitual.
2. Hacé de 3 a 5 preguntas por turno. Esperá mi respuesta antes de avanzar.
3. Usá el banco como guía. Saltá lo ya respondido y profundizá solo cuando
   la respuesta cambie una regla, un dato, un permiso o el alcance.
4. Cuando haya alternativas, explicá qué cambiaría en el trabajo del
   vendedor y en el POS. Podés recomendar una opción, pero marcala como
   propuesta hasta que yo la confirme.
5. Si digo «depende», preguntá de qué depende, quién decide y cómo se
   registra. Usá ejemplos cercanos a la tienda y montos en guaraníes.
6. Al terminar cada bloque, resumí qué quedó confirmado y qué sigue pendiente.
7. Tratá pedidos con seña, promociones, permisos, facturación y reportes
   como temas para investigar. Su inclusión en el MVP requiere confirmación.
8. Si una respuesta requiere verificar obligaciones fiscales o reglas de
   un proveedor de pagos, marcala como pendiente de verificación y evitá
   asumir cómo aplica a la tienda.

## Banco de preguntas

### 1. Operación y objetivo
- ¿Quién atiende el local y quién revisa las ventas después?
- ¿Cómo registran hoy una venta y dónde suelen equivocarse o perder tiempo?
- ¿Qué tres tareas tiene que resolver el POS desde el primer día?
- ¿Cómo sabríamos, después de una semana de uso, si el POS está ayudando?

### 2. Catálogo, precios y peso
- ¿Qué datos necesita cada producto? ¿Quién puede crear, editar o desactivar?
- ¿Una porción y una torta entera tienen nombres y precios separados?
- ¿Hay productos que se venden tanto por unidad como por kilo? Si es así,
  ¿se cargan como dos presentaciones o se elige la modalidad al vender?
- ¿Qué precisión muestra la balanza? ¿Cómo obtiene el vendedor el peso
  del producto cuando usa un envase?
- ¿Cómo se redondea el importe cuando el cálculo por peso da una fracción
  de guaraní? ¿Se redondea cada línea o el total?
- ¿Cómo debe buscar el vendedor nombres parecidos, con tildes o incompletos?
- ¿Ya hay un catálogo que cargar? ¿Los precios cambian con frecuencia?

### 3. Venta de mostrador y correcciones
- ¿En qué momento se considera confirmada una venta?
- ¿Pueden dejar un carrito pendiente para atender a otro cliente?
- ¿Quién puede cambiar un precio o aplicar un descuento?
- ¿Usan combos o promociones? Para un combo, ¿cómo se reparte el descuento
  si después se devuelve un solo producto?
- ¿Qué hacen si el vendedor confirma dos veces, carga mal el peso o elige
  el medio de pago equivocado? ¿Quién puede corregir cada caso?
- ¿Cómo distinguen una corrección de registro, una anulación y una devolución?

### 4. Cobro y pagos mixtos
- ¿Quién verifica que llegó una transferencia o que la tarjeta fue aprobada?
- ¿Les sirve guardar una referencia del pago? ¿En cuáles medios?
- En un pago mixto, ¿el vendedor carga ambos importes o el POS calcula
  el segundo a partir del primero?
- Si el cliente entrega efectivo de más, ¿queda claro cuánto se aplicó
  a la venta y cuánto se devolvió como vuelto?
- Si un primer medio de pago ya se cobró y el segundo falla, ¿cómo
  completan o deshacen la operación?
- Si una transferencia sigue pendiente, ¿se entrega el producto, se
  espera o se vuelve a intentar con otro medio?

### 5. Encargos, señas y saldos
- ¿Reciben pedidos por WhatsApp o en el local? ¿Con qué frecuencia?
- ¿Qué necesitan anotar para preparar y entregar un encargo?
- ¿Piden seña? ¿Cómo cobran el saldo y qué pasa si el cliente cancela,
  cambia el pedido o nunca lo retira?
- ¿En qué momento pasa de pedido a venta en el historial?
- ¿Este flujo debe estar en el POS desde el primer día o puede manejarse
  temporalmente como se hace hoy?

### 6. Devoluciones y reembolsos
- ¿Qué motivos y condiciones aceptan para alimentos y para juguetes?
- ¿Quién autoriza una devolución? ¿Cómo se busca la venta si se perdió el ticket?
- ¿Aceptan devolver parte del peso de un producto? ¿Cómo se registra ese peso?
- Si hay varias devoluciones de una misma línea, ¿cómo se controla que
  el acumulado no supere la cantidad, el peso ni el importe original?
- Si el precio actual cambió o hubo descuento, ¿qué importe corresponde devolver?
- ¿El reembolso se hace siempre por un solo medio? ¿Cuándo se considera
  completado y qué hacen si la transferencia queda pendiente o falla?
- ¿Qué datos necesitan guardar para comprobar el reembolso más adelante?

### 7. Ticket interno y facturación
- ¿Qué datos comerciales, productos, importes y medios de pago deben
  aparecer en el ticket de 58 mm?
- ¿Se imprime automáticamente después de cobrar o a pedido?
- ¿Quién puede reimprimir y cómo identifican la reimpresión?
- Si falta papel o la impresora falla después del cobro, ¿cómo recupera
  el vendedor el ticket desde la venta guardada?
- ¿Desde qué etapa debe emitir facturas el POS? ¿Cómo factura hoy la tienda?
- Si la facturación entra en el alcance, ¿qué debe verificarse sobre su
  emisión y sobre el tratamiento de las devoluciones?

### 8. Historial, búsqueda y reportes
- ¿Cómo encuentran normalmente una venta? ¿Por fecha, número de ticket,
  producto, medio de pago o importe?
- ¿Qué quieren consultar al final del día o de la semana?
- Si se vende el lunes y se devuelve el miércoles, ¿en qué fecha esperan
  ver el reembolso y cómo quieren ver el neto?
- ¿Necesitan exportar información? ¿Para quién y en qué formato?

### 9. Accesos, usabilidad y continuidad
- ¿Todos usan el mismo acceso o necesitan identificar al responsable de
  cada venta, cambio de precio, anulación o devolución?
- ¿Qué tareas deben poder hacerse rápido con el teclado? ¿Qué equipo
  tienen disponible, incluyendo versión de Windows, pantalla e impresora?
- Si se corta la luz o falla la PC, ¿cómo siguen atendiendo y cómo cargan
  después las ventas manuales sin duplicarlas?
- ¿Quién hace el respaldo, con qué frecuencia y dónde se guarda una
  copia fuera de la PC?
- ¿Quién restaura los datos y cómo verifica catálogo, ventas, pagos
  y devoluciones tras la recuperación?
- ¿Qué datos de clientes necesitan guardar realmente para vender o
  preparar un encargo? ¿Quién puede consultarlos?

## Entrega al finalizar

Prepará un PROJECT_CONTEXT.md listo para copiar al repositorio. Incluí:

- Objetivo, usuarios y entorno de trabajo.
- Alcance del MVP, ampliaciones futuras y decisiones pendientes.
- Flujos de trabajo por módulo, con pasos y excepciones.
- Requisitos funcionales numerados y reglas de negocio verificables.
- Requisitos no funcionales acordados sobre uso sin Internet, recuperación,
  facilidad de uso y equipo compatible.
- Entidades principales y relación entre venta, detalle, pago y devolución.
- Criterios de aceptación en formato «Dado / Cuando / Entonces» para:
  venta por unidad y por peso, pago mixto con vuelto, segundo medio de
  pago fallido, devolución parcial repetida, fallo de impresión y
  restauración de un respaldo.
- Una lista corta de decisiones pendientes con su impacto en el desarrollo.

Comenzá solo con el primer bloque de la entrevista.