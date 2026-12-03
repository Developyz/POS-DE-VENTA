# Criterios compartidos de interfaz JavaFX

Referencia técnica común para [diseño e implementación](../javafx-ui-designer.md) y [auditoría](../javafx-reviewer.md). Aplicar las secciones de los componentes afectados. Las decisiones específicas provienen de [PROJECT_CONTEXT.md](../../PROJECT_CONTEXT.md).

Fuentes canónicas complementarias: [prompt 80](../../prompts/80-claridad-visual-y-reduccion-texto.md) para densidad, mensajes y divulgación progresiva; [prompt 60](../../prompts/60-auditoria-usabilidad-interaccion.md) para método de auditoría y coherencia de acciones; [prompt 70](../../prompts/70-optimizacion-ventas-teclado.md) para ventas, teclado y seguridad monetaria. No duplicar aquí sus casos ni sustituirlos por criterios estéticos.

## Composición y componentes

- Usar FXML y CSS; preferir BorderPane, VBox, HBox, GridPane y StackPane. AnchorPane se justifica por una ventaja concreta. Evitar coordenadas absolutas frágiles y anidamiento que comprima la tarea.
- Reutilizar vistas, celdas, paneles y componentes antes de crear equivalentes. Conservar navegación y borradores según contexto; no abrir ventanas de trabajo por conveniencia del implementador.
- En formularios, agrupar campos, alinear etiquetas, indicar obligatoriedad y asociar validación con el dato. Conservar valores y foco útil al corregir; la ayuda y los errores se rigen por el prompt 80.
- En tablas, prever crecimiento, filtros y ordenamiento cuando sean pertinentes; conservar columnas legibles, nombres largos, selección y desplazamiento. Distinguir selección activa, casilla de inclusión y registro del editor; verificar sus gestos reales.

## Sistema visual, CSS e iconos

- Mantener roles de fondo, superficie, texto, borde, acción, peligro, advertencia y éxito con propiedades de color JavaFX y clases semánticas. Centralizar colores; usar una escala coherente de espaciado, tipografía, radios y altura de controles. Bordes redondeados o sombras suaves deben aportar jerarquía, no ruido.
- Mantener legibilidad, contraste y tamaño clicable; no comunicar significado solo por color. La acción principal, la secundaria y la destructiva deben distinguirse sin hacer que una acción disponible parezca deshabilitada.
- Usar iconos reales: Ikonli, SVG o ImageView según recursos, con familia y significado coherentes. No emplear texto o emojis como sustitutos de iconos de producción; un icono solo debe tener nombre accesible y ayuda cuando proceda.
- Cargar explícitamente la hoja de estilo en cada Scene o DialogPane que la necesite; no asumir herencia desde la ventana propietaria. Comprobar soporte JavaFX antes de usar sintaxis CSS de navegador.
- Ante un estilo incorrecto, inspeccionar después de applyCss/layout el recurso cargado, selector, clase, pseudoclase, precedencia y estilo inline. No acumular reglas por prueba y error sin comprobar la causa.
- Evitar estilos inline generales. Los colores que son datos del usuario pueden ser dinámicos si se validan y limitan al elemento adecuado; no confundirlos con decisiones del tema.
- Preparar temas claro/oscuro cuando el alcance lo requiera, sin convertirlo en ampliación automática. Añadir una biblioteca de temas/controles solo si resuelve una necesidad y es compatible; no superponer temas para corregir un control.
- Inspección y recarga de CSS son herramientas de desarrollo; no incorporarlas involuntariamente a producción.

## Avisos y confirmaciones

- Usar el componente compartido y definir intención, encabezado, consecuencia y acciones antes de estilizarlo. El icono debe corresponder al sentido del aviso.
- Revisar icono estándar, encabezado ausente y espacio reservado. Que exista CSS no demuestra una composición equilibrada. Usar una pregunta breve y una consecuencia solo si aporta información, sin repetir título, encabezado y cuerpo.
- Nombrar las acciones por el resultado: por ejemplo, «Seguir editando» y «Descartar cambios». Distinguir énfasis visual, botón predeterminado y foco inicial; un color de peligro no debe cambiar por sí solo Enter.
- Conservar owner, modalidad, resultado, Cancelar/Esc y protección contra doble ejecución. Cambiar texto visible no debe romper la interpretación de ButtonType. Respetar la política del proyecto de confirmación y liberación de tecla, incluidos dos Enter cuando corresponda.
- Dimensionar para contenido corto, largo y estructurado, sin recortes, acciones fuera del área visible ni huecos desproporcionados.
- La decoración del sistema operativo y el contenido JavaFX son capas distintas. Una barra propia requiere verificar arrastre, cierre, accesibilidad y comportamiento de ventana; no quitar la nativa solo por estética.

## Estados y comprobación

- Revisar normal, hover, presionado, foco, deshabilitado y ocupado de las acciones afectadas; formularios vacíos, completos e inválidos; espera, carga, error y resultado; selección con y sin foco; aviso confirmado y cancelado. Mostrar el motivo de bloqueo y la siguiente acción cuando sea necesario, sin depender solo de un tooltip.
- Comprobar Tab/Shift+Tab, Enter y Esc con los controles reales. En tablas, probar la casilla y el cambio de registro, no únicamente asignar valores desde código. Los casos de cobro y teclado se verifican con el prompt 70 y las decisiones vigentes.
- Usar datos aislados, nombres largos, importes grandes, varias filas y los tamaños habitual/compacto y escalado acordados. Revisar el espacio real con datos cargados, no solo vacíos.
- Inspeccionar la interfaz completa o sus capturas; cargar FXML no valida claridad visual. Medir contraste cuando se afirme cumplimiento y distinguir evidencia observada de hipótesis o pendientes de usuario/hardware.
- Ejecutar comprobaciones apropiadas al cambio y sincronizar tareas/cargas antes de verificar UI. La documentación sola no requiere una suite de aplicación; al cambiar UI, comunicar estados y límites de lo realmente comprobado.
