Lee primero:

- `.ai/README.md`
- `.ai/AGENTS.md`
- `.ai/PROJECT_CONTEXT.md`
- `.ai/skills/javafx-reviewer.md`

Revisa el proyecto completo con mentalidad de producción.

Objetivo:

- detectar deuda técnica
- mejorar estructura
- simplificar lo innecesario
- dejar el código más mantenible

Revisa especialmente:

- controladores demasiado grandes
- código duplicado
- estilos inconsistentes
- accesos a datos mal ubicados
- migraciones faltantes
- iconos mal implementados
- empaquetado incompleto
- nombres poco claros

Entrega:

- hallazgos
- prioridades
- mejoras recomendadas
- cambios concretos sugeridos
- archivos que conviene tocar primero

## Coherencia de controles

Aplica a los controles creados o revisados la sección «Revisión obligatoria de botones y acciones» de [60-auditoria-usabilidad-interaccion.md](60-auditoria-usabilidad-interaccion.md#revisión-obligatoria-de-botones-y-acciones). Comprueba intención, jerarquía, disponibilidad, estados visuales, respuesta, teclado y tamaño. Registra como pendientes los estados que no se pudieron verificar. Esta referencia aplica la lista de controles; no convierte una tarea de implementación autorizada en una auditoría sin cambios.


Antes de proponer o implementar cambios visuales o de mensajes, aplica también `.ai/prompts/80-claridad-visual-y-reduccion-texto.md`. Revisa la cantidad de texto visible y evita instrucciones repetidas; no ocultes información crítica para reducir densidad.
