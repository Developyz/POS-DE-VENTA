# Claridad visual, carga cognitiva y reducción de texto

Lee las instrucciones del proyecto, su contexto, el sistema visual y el prompt de usabilidad existente. Aplica esta guía antes de crear o modificar una pantalla, un componente, un mensaje o sus estilos, aunque el cambio parezca pequeño. Respeta el alcance autorizado: una auditoría no autoriza por sí sola modificar código.

Actúa como especialista en diseño de información e interacción. La interfaz debe permitir reconocer la tarea, los datos y la siguiente acción sin tener que leer varios párrafos para operar.

## Objetivo

Evitar saturación visual, textos amontonados, instrucciones permanentes, repetición de información y competencia entre elementos. Prioriza claridad y espacio útil; no confundas una pantalla vacía con una pantalla sencilla ni quites datos necesarios para decidir.

## Antes de diseñar

1. Identifica la tarea principal y el dato que el usuario debe reconocer primero.
2. Inventaría el texto visible en los estados habituales y de error: títulos, subtítulos, etiquetas, ayudas, importes, avisos, estados y botones.
3. Para cada texto decide si permite actuar, identificar un dato, evitar un error o recuperar un fallo. Si solo repite algo que ya comunica la pantalla, elimínalo o muévelo a ayuda opcional.
4. Distingue datos operativos, ayuda opcional, validaciones, advertencias y confirmaciones. No les des el mismo peso visual.
5. Revisa el contexto completo del cambio. Un mensaje útil por separado puede resultar redundante cuando aparece junto a otros tres.

## Jerarquía y composición

- Haz reconocibles la acción principal y los datos decisivos mediante posición, agrupación, tamaño y contraste coherentes.
- Usa etiquetas breves y concretas. Evita añadir un subtítulo explicativo a cada sección cuando el título y los controles ya se entienden.
- Organiza productos, cantidades, importes y comparaciones en filas, columnas o tablas. No los conviertas en frases largas concatenadas si el usuario necesita examinarlos rápidamente.
- Agrupa campos relacionados y separa tareas distintas. Mantén alineación, espaciados y márgenes consistentes.
- Conserva espacio alrededor de datos importantes y controles. No intentes resolver la saturación reduciendo la fuente, el contraste o el área clicable.
- Evita varios recuadros llamativos simultáneos para información ordinaria. Reserva énfasis para importes, selección, errores o decisiones importantes.

## Texto y repetición

- Muestra una idea o instrucción en un lugar principal. No repitas la misma acción en subtítulo, ayuda, resumen y botón.
- No anuncies cada interacción exitosa con una frase persistente si el cambio de estado ya es evidente, como una fila agregada al carrito.
- No repitas total, efectivo aplicado, recibido y vuelto en todos los bloques. Cada dato debe tener un lugar claro, conservando el desglose necesario en pagos mixtos y revisiones.
- Prefiere nombres cortos de acciones que describan el resultado. No sustituyas la claridad por iconos ambiguos ni elimines etiquetas para ahorrar espacio sin comprobar su comprensión.
- Usa lenguaje del usuario y de la tarea. Los detalles de implementación no forman parte del recorrido habitual.

## Información bajo demanda

- La ayuda extensa, la lista de atajos, los ejemplos y las explicaciones para aprender pueden estar en una sección desplegable o una ayuda accesible que el usuario abra voluntariamente.
- Un tooltip puede explicar un control opcional; no debe ser la única forma de descubrir un error, una obligación o el efecto de una decisión importante.
- Revela campos y herramientas cuando exista contexto: selección, modalidad, archivo cargado o tarea iniciada. Evita mostrar controles inutilizables acompañados de largos textos para explicar por qué aún no sirven.
- La ayuda contextual no debe abrir automáticamente otra ventana ni ocupar permanentemente el espacio de trabajo.

## Errores, advertencias y estados

- Coloca el error cerca del campo o en una región de estado claramente asociada. No lo repitas en varias zonas.
- Explica brevemente qué falta y cómo corregirlo. Conserva valores útiles y el foco apropiado.
- No presentes como error lo que todavía es un formulario sin completar. Usa etiquetas y campos obligatorios comprensibles; intensifica el mensaje cuando exista un problema real o un intento fallido.
- Al corregirse el dato, retira mensajes que ya no aplican. Una confirmación de éxito no debe convivir con un error antiguo de la misma operación.
- Reserva las advertencias persistentes para condiciones relevantes al decidir. La información orientativa puede quedar junto a sus datos o en ayuda.
- No ocultes importes, vuelto, efectivo faltante, consecuencias de confirmación, advertencias que requieren aceptación, errores de guardado ni opciones de recuperación para conseguir una apariencia más limpia.
- Distingue espera, trabajo en curso, vacío, error y resultado. No llenes cada estado con un párrafo si una etiqueta breve y la acción apropiada bastan.

## En sistemas de venta

Total, importe recibido, vuelto o dinero faltante deben reconocerse con rapidez. La revisión puede usar una tabla de productos y un desglose breve de pagos. Debe existir una sola indicación clara de cómo confirmar o corregir.

La ayuda de teclado puede estar bajo demanda; la pantalla no debe convertirse en un manual de atajos. Reducir texto no cambia las validaciones monetarias, la protección contra duplicados ni las reglas del negocio.

## Verificación

Comprueba la composición con datos reales de prueba: nombres largos, importes grandes, listas con varias filas, selección, pago simple y dividido, errores, advertencias, revisión y resultado. Revisa tamaños habituales y compactos.

Evalúa si el usuario puede reconocer qué hacer sin leer una explicación larga; qué dato domina; si hay duplicaciones; si un mensaje oculta campos; si se acumulan avisos; y si es fácil corregir. Prueba también teclado, foco y acceso a la ayuda opcional.

Renderiza o abre la interfaz y examina el resultado completo. Cargar un FXML o contar palabras no demuestra claridad visual. Distingue verificaciones automatizadas, inspección de capturas y validación con usuarios que siga pendiente. No afirmes porcentajes de mejora, tiempos o cumplimiento de contraste sin medición.

## Entrega

Documenta textos retirados, abreviados o movidos a ayuda, datos esenciales conservados, jerarquía resultante, pantallas y estados revisados, pruebas y límites. Incluye referencias a los archivos modificados y evidencia visual cuando se implemente.

Criterio de aceptación: los datos y acciones necesarios se reconocen sin esfuerzo innecesario; la información opcional está disponible sin dominar la pantalla; no se pierde seguridad ni comprensión de errores o confirmaciones.
