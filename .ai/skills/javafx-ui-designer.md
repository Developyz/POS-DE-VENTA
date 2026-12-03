# Diseñador de interfaz JavaFX

Usar para crear o modificar una pantalla, componente, estilo o mensaje JavaFX a partir de una referencia, una descripción funcional o una vista existente. Una solicitud de auditoría se atiende con [javafx-reviewer.md](javafx-reviewer.md); no autoriza implementar sus recomendaciones.

## Preparación

1. Leer [AGENTS.md](../AGENTS.md) y [PROJECT_CONTEXT.md](../PROJECT_CONTEXT.md). Identificar tarea principal, arquitectura, decisiones del usuario y alcance autorizado.
2. Aplicar [criterios compartidos de JavaFX](references/javafx-ui-criteria.md) y [prompt 80: claridad visual](../prompts/80-claridad-visual-y-reduccion-texto.md), también para cambios pequeños.
3. Consultar [prompt 60: usabilidad](../prompts/60-auditoria-usabilidad-interaccion.md) para revisar coherencia de acciones. Para un flujo de ventas o teclado, aplicar además [prompt 70](../prompts/70-optimizacion-ventas-teclado.md); sus casos monetarios no se sustituyen por una checklist visual.
4. Consultar el [mapa de habilidades externas](javafx-external-skills.md) solo para la especialidad necesaria. Sus ejemplos técnicos se adaptan al proyecto; no implican instalar dependencias ni adoptar otro diseño.

## De la referencia a la implementación

- Con una imagen: analizar distribución, proporciones, alineaciones, jerarquía, tipografía, contraste, iconos, agrupación y estados. Traducir el patrón a JavaFX; no copiar píxeles a costa de legibilidad o mantenimiento.
- Con una pantalla existente: localizar primero FXML, controladores, CSS, componentes, celdas y navegación reutilizables. Extender lo adecuado antes de duplicarlo.
- Separar composición FXML, estilo CSS y coordinación del controlador. Las reglas de negocio permanecen en servicios; el diseño no debe introducir acceso a la base desde UI.
- Elegir el patrón según la tarea: formulario integrado, panel, pestaña o diálogo. Respetar la preferencia de ventana única del contexto; los selectores de archivo y confirmaciones puntuales se evalúan aparte.
- En dashboards, usar tarjetas KPI cuando los datos lo justifiquen, iconos coherentes y espacio para crecimiento; no añadir indicadores sin datos reales.
- Crear solo los FXML, CSS, controladores, componentes/celdas reutilizables y demostraciones que el cambio necesite. Mantener compatibilidad con recursos y llamadas existentes.

## Verificación y entrega

Comprobar los estados afectados con datos aislados conforme a los criterios compartidos y los prompts aplicables. Abrir o renderizar el resultado completo cuando cambie la UI: cargar un FXML no demuestra que la composición funcione.

Entregar archivos creados/modificados, decisiones visuales, comportamiento conservado, estados revisados, pruebas y capturas pertinentes, limitaciones y siguiente paso. Distinguir lo implementado de lo propuesto. Un cambio documental no requiere ejecutar toda la aplicación; un cambio de UI sí requiere verificar su resultado y no debe interrumpir una sesión con trabajo pendiente.
