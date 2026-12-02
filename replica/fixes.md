# Prioridades de negocio para Mundo D’licias

Fecha: 29/11/2026. Aplicación de replica-entrepreneur a un producto propio, no a un clon.

## Decisión recomendada

Priorizar un POS de mostrador para una PC Windows: cobro claro, stock comprensible y devoluciones aun sin Internet. Primero demostrar que el personal puede usarlo y recuperar su información. Comercializarlo para otros negocios es una hipótesis posterior; no se ha confirmado que ese sea el objetivo del usuario.

La oportunidad no es acumular módulos. Es resolver bien la jornada de una tienda pequeña que vende alimentos por unidad o peso y algunos juguetes. El OCR ayuda a preparar el catálogo, pero todavía no debe ser la promesa principal ni guardar productos sin revisión.

## Método y límites

- Se leyeron páginas públicas de reseñas y publicaciones; no se usaron bibliotecas de scraping ni se enviaron mensajes a sus autores.
- Muestra trazable: **20 registros: 17 reseñas y tres publicaciones de necesidad; cuatro plataformas y siete páginas**. Productos comparados: Loyverse y Square; las publicaciones describen necesidades de pequeños comercios.
- No se alcanzó la meta orientativa de 100+ reseñas de la habilidad. Es una exploración inicial, no validación comercial ni estudio representativo de Paraguay. Antes de vender a terceros se requiere ampliar la muestra y entrevistar comercios locales.
- Hay nueve registros fechados en 2026, ocho anteriores y tres sin fecha exacta legible. Las fechas relativas de Reddit no se convirtieron en fechas inventadas. R01 conserva mes porque resumen y detalle difieren en un día.
- Ocho registros tienen una calificación numérica legible; las demás quedaron vacías. La página de App Store no permitió leer estrellas individuales de forma fiable.
- Se deduplicaron las repeticiones visuales de App Store; no se incluyeron respuestas de proveedores como reseñas. GetApp/uniCenta no ofreció textos de reseñas utilizables en la página abierta; agregadores y anuncios de desarrolladores se excluyeron.
- Se guardan extractos breves textuales, autores, fechas y contexto en reviews.csv. En páginas colectivas el enlace apunta a la colección: buscar por autor/fecha; no se inventaron enlaces individuales. Los extractos no sustituyen la lectura del contexto.
- Algunas reseñas de Capterra declaran incentivos. Hay sesgo de selección, países y rubros diferentes y observaciones antiguas. Una queja histórica no prueba que el mismo defecto exista hoy.
- El clasificador agrupa palabras, no demuestra causalidad ni distingue por sí solo elogio de queja. Los temas claridad y offline contienen señales mixtas. Su puntuación no representa demanda, prevalencia ni retorno económico.

## 1. Lo que molesta: lectura priorizada

| Prioridad | Tema y cobertura de esta muestra | Evidencia y significado para nosotros |
| --- | --- | --- |
| 1 | Presupuesto/costos: 4 registros, 2 plataformas. Tres quejas de costos y una restricción de presupuesto. | R18: [“we can't afford the most expensive tools”](https://www.reddit.com/r/smallbusiness/comments/1q5i48a/need_help_choosing_pos_inventory_and_book_keeping/). No prometer eliminar comisiones: nuestro POS registra pagos, no sustituye al procesador externo. |
| 2 | Claridad: 5 registros, 3 plataformas; solo una queja explícita, una petición de sencillez y tres valoraciones positivas. | R02: [“confusing”](https://www.capterra.com/p/150632/Loyverse-POS/reviews/); R11 valora [“easy to navigate”](https://play.google.com/store/apps/details?hl=en_US&id=com.loyverse.sale). Esto respalda probar comprensión, no añadir más instrucciones a cada pantalla. |
| 3 | Bloqueos/cierres: 2 reseñas, 2 plataformas. Evidencia débil por tamaño y antigüedad. | R15: [“keeps crashing”](https://apps.apple.com/us/app/loyverse-pos-point-of-sale/id1070865387?platform=ipad&see-all=reviews). Es de 2017 y el desarrollador anunció corrección entonces; no se presenta como fallo actual. Sirve para priorizar regresión y recuperación de nuestro producto. |
| 4 | Compatibilidad de impresión: 1 reseña, 1 plataforma; evidencia débil. | R03: [“receipt printer”](https://www.capterra.com/p/150632/Loyverse-POS/reviews/). El propio usuario reconoce no comprobar el equipo. Oportunidad: instalación y prueba comprensibles, no acusar al software de una incompatibilidad no verificada. |

R05 añade una señal aislada de problemas de caracteres al exportar. Es una razón para probar tildes y formatos locales, no una tendencia demostrada.

## 2. Lo pedido o incompleto

1. **Acceso útil sin Internet: 4 registros, 4 plataformas, con opiniones mixtas.** R12 valora [“works offline”](https://play.google.com/store/apps/details?hl=en_US&id=com.loyverse.sale); R19 pide un [sistema offline](https://www.reddit.com/r/POS/comments/1ofbyld/need_offline_pos_machine_for_small_store/). La oportunidad no consiste en decir que otros no venden offline: varios sí lo hacen. Hay que especificar qué operaciones completas siguen disponibles.
2. **Entrada y organización de datos: 2 publicaciones, una plataforma; evidencia débil.** R20 pide [“print price tags”](https://www.reddit.com/r/smallbusiness/comments/1aq4wd1/pos_system_for_small_second_hand_store/). El segundo comercio es de segunda mano: no basta para exigir códigos de barras en nuestra primera versión. La petición propia del usuario de importar Excel sí es una prioridad local confirmada.
3. **Resumen operativo: una reseña de 2024, una plataforma; evidencia débil.** R16 solicita [“item count”](https://apps.apple.com/us/app/loyverse-pos-point-of-sale/id1070865387?platform=ipad&see-all=reviews). No demuestra demanda de contabilidad, arqueo ni cierre de caja en nuestro negocio.
4. **Vencimientos por lote: una reseña de 2019, una plataforma; evidencia débil.** R17 menciona [“expiry date”](https://apps.apple.com/us/app/loyverse-pos-point-of-sale/id1070865387?platform=ipad&see-all=reviews), con farmacia como ejemplo. Para una postrería puede ser útil, pero requiere preguntar cómo produce, recibe y retira alimentos antes de construirlo.
5. **Adecuación monetaria: una reseña, una plataforma.** R13 pide [“three decimal places”](https://play.google.com/store/apps/details?hl=en_US&id=com.loyverse.sale) para otra moneda. No aplicar ese pedido a guaraníes: conservar los importes enteros y el redondeo acordado para peso.

## 3. Trabajos que quedan por resolver: hipótesis

- **Completar la jornada cuando se corta la conexión.** Tema offline: 4 señales, 4 plataformas. R19 pregunta por [“software that do not require registration or an account”](https://www.reddit.com/r/POS/comments/1ofbyld/need_offline_pos_machine_for_small_store/). La documentación actual de [Loyverse](https://help.loyverse.com/help/offline-work-of-pos) permite vender offline, pero limita devoluciones y visualización de stock. Nuestro alcance local puede ofrecer continuidad también para esas operaciones. No es exclusividad frente a todo el mercado.
- **Que una persona con poca formación cobre sin pelearse con el sistema.** Tema claridad: 5 señales, 3 plataformas. R18 pide [“we don't need anything crazy complicated.”](https://www.reddit.com/r/smallbusiness/comments/1q5i48a/need_help_choosing_pos_inventory_and_book_keeping/). La mejora debe demostrarse con un cajero, además de pruebas automatizadas.
- **Pasar del registro disperso a productos y existencias utilizables.** Dos publicaciones, una plataforma, señal débil. R20 espera que el alta [“automatically puts it in the inventory”](https://www.reddit.com/r/smallbusiness/comments/1aq4wd1/pos_system_for_small_second_hand_store/). Excel y revisión de tickets son candidatos para nuestro caso; una foto no acredita el stock físico ni decide el precio de venta.

## Contraste actualizado antes de proponer diferencias

La documentación oficial de [uso offline](https://help.loyverse.com/help/offline-work-of-pos) mantiene restricciones para devoluciones y niveles de stock desconectados. La guía de [devoluciones](https://help.loyverse.com/help/how-issue-refund-loyverse-pos) también distingue unidades y peso, y no admite devolver parcialmente el peso según esa página. Son límites documentados, no inferidos de reseñas viejas.

Nuestro proyecto ya contempla devoluciones parciales en gramos y reingreso solo de mercadería apta. Esto encaja con el negocio, pero no hay en esta muestra una queja específica sobre gramos; no debe venderse como demanda de mercado validada. No se verificó disponibilidad comercial de esos proveedores en Paraguay ni se los recomienda como proveedores de pagos locales.

## Plan de mejoras: siete propuestas

S/M/L son tamaños relativos, no horas ni presupuesto. Ninguna propuesta cambia por sí sola el alcance aprobado ni se implementó como parte de esta investigación.

| Orden | Cambio propuesto | Tamaño | Evidencia / confianza | Situación y aceptación verificable | Habilidad o guía |
| --- | --- | --- | --- | --- | --- |
| 1 | Terminar legibilidad y correcciones del flujo existente | S | Claridad 5/3, mixta; problemas propios observados | Resolver precios de búsqueda, detalle de Historial y borrador de devolución antes de Agregar. Con cajero en datos aislados: elegir, corregir y cobrar sin perder datos ni buscar importes ocultos. | replica-design + replica-test; prompts 60/70/80 |
| 2 | Respaldo y restauración operables por el encargado | M | Riesgo preventivo de una sola PC; 0 pedidos directos de backup en la muestra | Configuración lo contempla, pero una copia del lanzador no equivale a una recuperación usable. Restaurar una copia aislada y conciliar catálogo, pagos, ventas, reembolsos y stock. Requiere implementación y prueba antes de depender del POS en producción. | replica-backend adaptada a SQLite, replica-test |
| 3 | Definir y probar el ciclo completo sin Internet | S | Offline 4/4 y documentación oficial; buena dirección, no estadística de demanda | Conservar ventas, catálogo, historial, stock y devoluciones locales. La aprobación de tarjeta/transferencia ocurre fuera del POS; no prometer procesamiento offline. Falta piloto físico. | replica-test |
| 4 | Asegurar alta masiva revisada y duplicados claros | M | Entrada de datos 2/1, débil; necesidad del usuario confirmada | Manual/Excel/OCR ya existen. Importar un catálogo representativo sin duplicar, revisar errores por fila y elegir precio de venta; conservar stock desconocido hasta conteo. No prometer OCR exacto sin medir fotos variadas. | replica-test + reglas del proyecto |
| 5 | Validar impresión de 58 mm y recuperación | M | Impresión 1/1, débil; impresora del negocio todavía pendiente | Probar dispositivo y driver reales, nombres largos, peso, pago dividido, falta de papel y reimpresión de venta guardada, sin repetir cobro. | replica-design y replica-test |
| 6 | Evaluar resumen operativo exportable | S–M | Resumen 1/1 y exportación 1/1, débiles | Dashboard/historial existen. Preguntar qué revisa el dueño al terminar el día; proponer totales por medio y reembolsos solo si sirven. No confundir ventas netas con ganancia ni con arqueo. Nuevo alcance sujeto a confirmación. | replica-architect + replica-test |
| 7 | Validar si necesita lotes/vencimientos | L | Una señal antigua de otro rubro; muy baja confianza | Primero entrevista y ejemplos de productos perecederos. Las pérdidas de stock ya pueden registrarse; lotes/caducidad no entran automáticamente al MVP. | replica-recon adaptada a entrevistas; replica-architect |

Códigos de barras, múltiples cajas, app móvil, fidelización, crédito y facturación continúan fuera del alcance actual o pendientes. La investigación no es autorización para incorporarlos.

## Tres opciones de posicionamiento

1. **Recomendada: continuidad local.** Para tiendas pequeñas que trabajan con una PC y necesitan seguir atendiendo sin conexión, un POS en español que mantiene ventas, existencias y devoluciones en el local. Base: offline 4 registros/4 plataformas más límites oficiales contrastados; Windows y Paraguay proceden del contexto del proyecto, no de esta muestra internacional.
2. **Alternativa: mostrador sencillo.** Para encargados que quieren cobrar y corregir sin navegar pantallas confusas, un flujo claro con teclado, vuelto visible y revisión antes de guardar. Base: claridad 5/3, con señales positivas y negativas. La promesa de menor tiempo exige medición; hoy no hay porcentaje de ahorro probado.
3. **Hipótesis: catálogo sin recarga interminable.** Para comercios que reciben listas, tickets o mercadería sin planilla, una carga manual o por Excel, con lectura de foto revisable como apoyo. Base: entrada de datos 2/1, evidencia débil, más necesidad expresada en este proyecto. No confundir esa necesidad local con demanda validada de OCR.

Mensaje interno de trabajo: **POS de mostrador en español para vender, consultar stock y gestionar devoluciones desde una PC, aun sin Internet.** Es una dirección de producto, no una oferta comercial publicada. Respaldos, instalador e impresora deben quedar comprobados antes de formular una promesa de continuidad.

## Próxima validación de negocio

Antes de añadir módulos: pedir al dueño/cajero una venta habitual y una excepción; observar un ensayo con productos representativos y medir errores, consultas y tiempo por venta. Separar preferencias del desarrollador de dificultades del operador.

Preguntas pendientes: ¿solo Mundo D’licias o venta a terceros? ¿Quién restaura una copia si falla la PC? ¿Cómo cuentan productos y registran mermas? ¿Qué revisa realmente el dueño cada día? ¿Qué impresora y escala de Windows usarán? No se enviaron mensajes ni se entrevistó a terceros durante esta investigación.

Ampliar la investigación hasta 100+ registros y fuentes locales si se decide comercializar. No usar las reseñas ajenas como testimonios de nuestro producto, ni elegir precio/licencia a partir de esta muestra. No iniciar replica-brand o replica-launch automáticamente.
