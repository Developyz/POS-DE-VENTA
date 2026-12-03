# Revisión técnica JavaFX

Usar para evaluar arquitectura, UI, persistencia, calidad, rendimiento y distribución de un proyecto JavaFX. Una auditoría produce diagnóstico; no modifica aplicación ni datos sin autorización de implementación. Para implementar diseño, usar [javafx-ui-designer.md](javafx-ui-designer.md).

## Preparación y alcance

1. Leer [AGENTS.md](../AGENTS.md) y [PROJECT_CONTEXT.md](../PROJECT_CONTEXT.md). Identificar tecnologías reales, decisiones justificadas y tareas incluidas; no clasificar ampliaciones fuera del alcance como defectos.
2. Para UI, aplicar [criterios compartidos](references/javafx-ui-criteria.md), [prompt 60: auditoría de usabilidad](../prompts/60-auditoria-usabilidad-interaccion.md) y [prompt 80: claridad visual](../prompts/80-claridad-visual-y-reduccion-texto.md). Para ventas y teclado, usar también [prompt 70](../prompts/70-optimizacion-ventas-teclado.md).
3. Consultar el [mapa de habilidades externas](javafx-external-skills.md) según la especialidad. No cargar guías sin relación con la revisión.

## Áreas técnicas

| Área | Qué revisar y señales que requieren investigación |
| --- | --- |
| Arquitectura | MVC y capas, paquetes y componentes reutilizables; controladores con negocio, SQL desde UI, dependencias circulares, servicios/repositorios duplicados, cohesión y acoplamiento. Un archivo grande es una señal, no por sí solo un defecto. |
| JavaFX | Carga y relación FXML/controlador/CSS, composición y navegación. Investigar estilos inline excesivos, posicionamiento frágil, AnchorPane sin ventaja, nodos/componentes repetidos y FXML difícil de mantener. Aplicar los criterios compartidos para confirmar el impacto. |
| Persistencia | Revisar la [guía de datos](javafx-data-layer.md): SQLite/Flyway según contexto, migraciones, validación, transacciones, rutas, recuperación y manejo de errores; detectar SQL duplicado o acceso que salta capas. |
| Distribución | Revisar la [guía de empaquetado](javafx-packaging.md): jlink/jpackage, runtime, módulos, iconos, arranque, portabilidad, actualizaciones y datos fuera de instalación. Detectar rutas del equipo de desarrollo y dependencia no prevista de Java instalado. |
| Calidad | Nombres ambiguos, código muerto, comentarios obsoletos, excepciones, duplicación, complejidad y métodos/clases difíciles de mantener. Inspeccionar consumidores antes de proponer eliminar código. |
| Rendimiento | Consultas o carga de datos innecesarias, listeners redundantes, exceso de nodos y operaciones que bloquean UI. Comprobar Task/Service y retorno al hilo JavaFX cuando corresponda; no afirmar lentitud solo por lectura de código. |

## Hallazgos y evidencia

Seguir la acción desde etiqueta, evento y controlador hasta servicio y efecto persistente cuando corresponda. Separar apariencia, composición y comportamiento. Clasificar si un botón parece bloqueado por estilo, está bloqueado correctamente, tiene condición incorrecta o no produce el resultado esperado.

Registrar identificador, tarea/estado/disparador, comportamiento, impacto, archivo/línea, causa comprobada o hipótesis, propuesta y criterio de aceptación. Distinguir evidencia de código, captura, prueba de interacción y validación pendiente. Una auditoría documental indica reglas faltantes o ya cubiertas; no presenta recomendaciones como arreglos implementados.

Priorizar por impacto demostrado: **Crítica**, daño grave o pérdida de datos; **Alta**, bloqueo importante o riesgo que debe resolverse antes de producción; **Media**, confusión o esfuerzo evitable; **Baja**, acabado. No elevar una hipótesis a fallo confirmado ni prometer ausencia de errores por una revisión parcial.

## Entrega

Guardar el informe fechado en `.ai/reviews/`, conforme al formato del prompt 60 cuando sea una auditoría de usabilidad. Incluir alcance y límites, fortalezas y riesgos, archivos analizados, matriz de acciones/estados cuando aplique, hallazgos sin duplicar causas y plan de corrección con archivos prioritarios y criterios verificables.

Distinguir verificaciones automáticas, inspección visual y pruebas con usuarios/hardware pendientes. No inventar contraste, porcentajes, tiempos ni precisión OCR. Si no cambió código, no repetir una suite de aplicación solo para validar documentación.
