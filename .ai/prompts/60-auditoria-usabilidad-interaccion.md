# Auditoría de usabilidad y diseño de interacción

Lee primero `.ai/README.md`, `.ai/AGENTS.md`, `.ai/PROJECT_CONTEXT.md` y `.ai/skills/javafx-reviewer.md`.

Actúa como especialista senior en UX, diseño de interacción y aplicaciones JavaFX. Evalúa el proyecto completo desde las tareas reales de sus usuarios, respetando el alcance funcional acordado.

## Objetivo
Detectar redundancias confusas, acciones que no cumplen su etiqueta, pérdida de trabajo, cambios de modo poco claros, inconsistencias visuales y obstáculos para completar tareas. Distingue accesos rápidos útiles de duplicaciones que generan expectativas incorrectas.

## Método
1. Identifica pantallas, diálogos, navegación y tareas principales.
2. Sigue cada acción desde su etiqueta y evento hasta el controlador, servicio y efecto persistente. Examina estados iniciales, vacíos, selección, edición, carga, error y éxito.
3. Revisa altas, edición, desactivación, búsqueda, importaciones, ventas, pagos, devoluciones e impresión cuando existan. Revisa operaciones lentas, recuperación y funcionamiento sin Internet.
4. Comprueba conservación de borradores y filtros, salida con cambios, confirmaciones, prevención de duplicados y diferencia entre guardar e imprimir.
5. Evalúa jerarquía, nombres, densidad, tablas, desplazamiento, tamaños de ventana, foco, teclado, etiquetas accesibles y claridad de errores.
6. Revisa ventanas de trabajo superpuestas, contenido fuera del escritorio y cambios de contexto innecesarios. Respeta la preferencia de ventana única del proyecto cuando exista. Distingue pantallas de trabajo de selectores de archivo y confirmaciones puntuales.
7. Examina coherencia entre pantallas y duplicación de componentes que pueda producir diferencias de comportamiento.
8. No modifiques la aplicación durante la auditoría, no alteres datos reales y no reviertas cambios existentes. Las pruebas interactivas deben usar datos aislados.

## Revisión obligatoria de botones y acciones

No limites la evaluación a colores o a que exista un evento onAction. Revisa la coherencia completa: intención, disponibilidad, apariencia, respuesta y resultado.

Para cada pantalla y tarea relevante:

1. **Jerarquía:** identifica acción principal, acceso a otro flujo, acción secundaria y acción destructiva. Usa el sistema visual del proyecto. Evita dar el mismo peso a todas o hacer que una acción disponible parezca deshabilitada. Las acciones principales deben encontrarse sin buscar entre controles indiferenciados.
2. **Estados distinguibles:** compara normal, hover, presionado, foco de teclado, deshabilitado y ocupado. Comprueba texto, fondo, borde e iconos sobre el fondo real. Un control deshabilitado debe seguir siendo legible y distinguirse del disponible; no basta con bajar tanto la opacidad que desaparezca.
3. **Disponibilidad correcta:** comprueba las condiciones en el controlador y la vista. Una acción debe habilitarse cuando puede realizarse y bloquearse cuando faltan datos o hay una operación incompatible. No habilites Guardar, Girar, Quitar o herramientas sin contexto solo para que se vean más llamativos.
4. **Motivo y siguiente paso:** cuando una acción está bloqueada, la pantalla debe permitir entender qué falta: elegir archivo, seleccionar fila, completar campos o corregir errores. La explicación importante no debe depender únicamente de un tooltip de un botón deshabilitado.
5. **Etiqueta e intención:** sigue la etiqueta e icono hasta su evento y efecto real. Detecta botones con nombres distintos y la misma acción confusa, botones sin respuesta visible, reinicios inesperados y destinos que no cumplen lo anunciado. Distingue esas redundancias de accesos rápidos útiles.
6. **Respuesta y seguridad:** después del clic debe percibirse qué ocurrió. En tareas largas muestra actividad real; distingue lectura cancelable de escritura protegida. Evita doble ejecución, confirmaciones genéricas ambiguas y mensajes de éxito anteriores al guardado efectivo.
7. **Teclado y accesibilidad:** foco visible, orden de Tab coherente, nombres accesibles y ayuda en controles que solo tienen icono. Enter y Esc deben actuar según la tarea y proteger cambios; no deben confirmar cobros o acciones destructivas inadvertidamente.
8. **Espacio y consistencia:** comprueba que los botones no se corten, salgan del área visible o trunquen etiquetas esenciales en los tamaños acordados. No des por usable una pantalla solo porque Guardar está visible: revisa también el espacio real del formulario con una fila seleccionada y datos cargados. Detecta paneles comprimidos bajo tablas, demasiadas áreas simultáneas, scrolls competidores y herramientas sin contexto. Evalúa separación por tarea, pestañas o revelación progresiva cuando ayuden, sin ocultar información necesaria para decidir. Mantén criterios comunes entre módulos. Usa iconos reales y comprensibles; no hagas depender el significado solo del color.

Clasifica el diagnóstico con precisión: «parece deshabilitado por su estilo», «está deshabilitado correctamente», «se deshabilita por una condición incorrecta» y «el clic no produce el resultado esperado» son problemas distintos. Confirma el comportamiento antes de llamarlo fallo funcional. Si declaras una relación de contraste o cumplimiento de accesibilidad, mídela; una inspección visual por sí sola no lo demuestra.

En tablas con casillas, distingue fila activa, filas incluidas y producto abierto en el editor. Prueba el clic de la casilla real en varias filas, no solo cambios programáticos de su valor, y confirma que los detalles corresponden al producto sobre el que se actuó. Comprueba también limpiar selección, quitar una fila y conservar las ediciones al cambiar de producto.

Durante una carga, la pantalla debe presentar el procesamiento en curso y las acciones permitidas. Detecta bienvenidas o instrucciones para empezar que permanecen visibles mientras ya se está leyendo, así como formularios de resultados que se abren sin la selección requerida por el flujo. Comprueba recuperación tras error y cancelación sin perder la revisión anterior.

En el informe incluye una matriz de acciones representativas con: pantalla, botón, intención/jerarquía, condición de habilitación, estados revisados, efecto esperado, evidencia y pendiente. Incluye como mínimo los controles que inician el flujo, confirman, cancelan, editan y eliminan cuando existan. Una captura en estado vacío no valida los estados con datos, errores o procesamiento.

Criterio de aceptación: las acciones disponibles se identifican, sus etiquetas corresponden a su efecto, las bloqueadas tienen una razón comprensible y el mismo patrón se aplica a las pantallas relacionadas. Marca los estados no comprobados como pendientes; no presentes una revisión parcial como garantía de ausencia de errores.

En Nueva venta, comprueba que la selección siga siendo inequívoca al pasar al campo de cantidad o al cobro, que pueda leerse el nombre completo y que hover no oculte la selección. Los importes operativos (total, vuelto y efectivo faltante) deben distinguirse de mensajes auxiliares y permanecer legibles durante el cobro. Prueba efectivo vacío, insuficiente, exacto y mayor al importe, pagos divididos con efectivo en cualquiera de los dos medios y cambios de modalidad. El primer Enter en el pago debe abrir una revisión sin guardar; el segundo Enter, tras soltar la tecla, puede confirmar únicamente una revisión vigente y válida. Con efectivo insuficiente o división incompleta no debe avanzar. Prueba Esc, tecla sostenida, pulsaciones repetidas, cambios de carrito o pago entre pulsaciones, fallo de guardado y regreso al siguiente cliente. Mantener Enter no debe contar como dos confirmaciones; la apertura del ticket debe respetar la política acordada del proyecto: bajo demanda o automática después del guardado; en ambos casos debe poder omitirse la impresión sin repetir el cobro. Verifica también que destacar el resumen no oculte innecesariamente el campo de efectivo en los tamaños de trabajo habituales.

## Evidencia y prioridades
Para cada hallazgo incluye identificador, prioridad, tarea y disparador, comportamiento actual, impacto, referencia exacta a archivo y línea, propuesta y criterio de aceptación verificable.
Clasifica evidencia como: confirmado por código, observado en captura o pendiente de validación manual. No presentes hipótesis como fallos reproducidos.
Prioriza: Crítica (daño grave confirmado), Alta (pérdida de trabajo o bloqueo importante), Media (confusión o esfuerzo evitable), Baja (acabado). Ajusta al impacto real; no inventes puntuaciones ni generalices la precisión del OCR desde un solo ticket.
No clasifiques funcionalidades explícitamente fuera del alcance como errores. Separa pendientes conocidos, defectos actuales y propuestas de ampliación. No confundas costo de compra con precio de venta.

## Entrega
Guarda un informe fechado dentro de `.ai/reviews/` con:
- alcance, método y limitaciones;
- mapa de pantallas y tareas;
- matriz de botones y acciones, con estados comprobados y pendientes;
- hallazgos priorizados sin duplicar causas sistémicas;
- redundancias útiles y redundancias que conviene eliminar;
- mejoras de interacción recomendadas y archivos que conviene intervenir primero;
- plan por etapas y matriz de validación manual con resultados esperados.

Propón un patrón coherente para crear y editar; justifica formulario integrado, panel o diálogo según la tarea y preferencias del usuario. No impongas ventanas modales a todos los flujos. Cierra con los riesgos principales y un siguiente paso concreto, sin implementar cambios no solicitados.

Antes de proponer o implementar cambios visuales o de mensajes, aplica también `.ai/prompts/80-claridad-visual-y-reduccion-texto.md`. Revisa la cantidad de texto visible y evita instrucciones repetidas; no ocultes información crítica para reducir densidad.
