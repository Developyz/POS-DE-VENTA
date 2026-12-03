# Evaluación de las guías JavaFX

Fecha: 2026-12-02. Alcance: instalación y evaluación documental; no se modificaron Java, FXML, CSS ni dependencias de la aplicación.

## Fuente y método

Se instaló mediante el instalador de habilidades de Codex una selección de seis SKILL.md de JohannesRabauer/javafx-skills, fijada al commit 0a6b8f197f52941d6bcbe799aa148e0942b5a4c4. Se leyeron las seis habilidades y las guías locales de diseño/revisión, contexto, prompts 60 y 80, AppDialogs, Confirmations y dialogs.css. No se instaló el catálogo completo de 31 habilidades.

## Evaluación

| Área | Situación y decisión |
| --- | --- |
| Layout y separación de responsabilidades | Ya cubiertos localmente; conservar FXML, MVC y navegación de trabajo en una ventana. |
| CSS e iconos | La guía local ya prescribe CSS e Ikonli. Faltaban reglas explícitas de roles visuales y diagnóstico de la cascada: añadidas. |
| Formularios | Conservar borradores, validación contextual y ayudas bajo demanda. El ejemplo externo muestra error con campo vacío: no adoptarlo literalmente. |
| Avisos | Faltaba diferenciar iconografía, composición y comportamiento del teclado: añadidos criterios de aceptación específicos. |
| Inspección | Añadir revisión de clases/estilos efectivos antes de probar selectores por intuición. Herramientas solo de desarrollo; ninguna biblioteca nueva. |
| Pruebas | Ya existe cobertura automatizada. Exigir además evidencia visual de estados afectados, tamaños y contenido realista. No se añadió TestFX solo por aparecer en un ejemplo. |

## Hallazgos sobre el aviso mostrado

- AV-01, media, observado en captura y confirmado por código: Confirmations usa AlertType.CONFIRMATION y encabezado nulo (Confirmations.java:20-23); el aviso conserva interrogación y la composición estándar. El CSS sí se aplica. Propuesta: encabezado breve, icono semántico y espaciado proporcionado. Aceptación: contenido claro sin recorte ni huecos desproporcionados, revisado con mensajes cortos y largos.
- AV-02, media, mejora propuesta: «Cancelar» en salida con borrador es menos explícito que «Seguir editando». Verificar foco, Enter y Esc antes de cambiar etiquetas; conservar resultados y borrador. No se afirmó ni reprodujo un fallo funcional del teclado en esta evaluación.
- AV-03, baja, confirmado por lectura: styles.css y dialogs.css contienen decisiones visuales separadas. Conviene definir roles compartidos sin perder el alcance del CSS de diálogos. No se ha demostrado una inconsistencia de contraste ni se midió cumplimiento de accesibilidad.

## Resultado y límites

Se reforzaron javafx-ui-designer.md y javafx-reviewer.md, se añadió el mapa javafx-external-skills.md y se conectó su consulta en las reglas del proyecto. La colección externa es una base técnica inicial y complementa las reglas locales; no entrega un rediseño automáticamente.

Verificación: existencia de los seis SKILL.md instalados, revisión de referencias y git diff --check. No se ejecutaron pruebas de aplicación porque solo cambió documentación. Las 134 pruebas de la versión 1.0.3 pertenecen a la validación anterior, no a esta revisión. Quedan pendientes implementación y comprobación visual de las propuestas AV-01/02/03; no se alteró el sistema abierto ni el MSI publicado.

Siguiente paso recomendado: mejorar primero la composición del aviso de descarte compartido, validar Cancelar/Esc/Enter y después extender el patrón a los demás avisos.