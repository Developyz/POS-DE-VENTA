Lee primero:

- `.ai/README.md`
- `.ai/AGENTS.md`
- `.ai/PROJECT_CONTEXT.md`
- `.ai/skills/javafx-ui-designer.md`

Analiza la imagen de referencia adjunta y crea una pantalla JavaFX moderna inspirada en ella.

Objetivo:

- replicar la estructura visual
- mantener proporciones y jerarquía
- implementar una versión profesional y funcional en JavaFX

Reglas:

- usar JavaFX + FXML + CSS
- usar íconos reales, no texto
- no usar emojis
- no usar posicionamiento absoluto
- no crear toda la UI con código Java si FXML es viable
- seguir la estética del proyecto definida en `PROJECT_CONTEXT.md`

Si faltan datos, asumir lo más coherente con el contexto del proyecto.

Genera, según aplique:

- FXML
- Controller
- CSS
- componentes reutilizables
- recursos de iconos o imágenes si son necesarios

La pantalla debe quedar integrada al proyecto actual y compilable.

Entrega:

- archivos creados o modificados
- explicación breve de qué hace cada archivo
- decisiones de diseño tomadas

## Coherencia de controles

Aplica a los controles creados o revisados la sección «Revisión obligatoria de botones y acciones» de [60-auditoria-usabilidad-interaccion.md](60-auditoria-usabilidad-interaccion.md#revisión-obligatoria-de-botones-y-acciones). Comprueba intención, jerarquía, disponibilidad, estados visuales, respuesta, teclado y tamaño. Registra como pendientes los estados que no se pudieron verificar. Esta referencia aplica la lista de controles; no convierte una tarea de implementación autorizada en una auditoría sin cambios.


Antes de proponer o implementar cambios visuales o de mensajes, aplica también `.ai/prompts/80-claridad-visual-y-reduccion-texto.md`. Revisa la cantidad de texto visible y evita instrucciones repetidas; no ocultes información crítica para reducir densidad.
