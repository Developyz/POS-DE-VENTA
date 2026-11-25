Lee primero:

- `.ai/README.md`
- `.ai/AGENTS.md`
- `.ai/PROJECT_CONTEXT.md`
- `.ai/skills/javafx-packaging.md`

Analiza el proyecto completo y configúralo para distribución profesional.

Objetivo:

- preparar la aplicación para producción
- generar runtime embebido
- generar instalador final
- evitar dependencias externas en la máquina del usuario

Reglas:

- usar jlink
- usar jpackage
- incluir icono de la app
- no requerir Java instalado
- mantener datos del usuario fuera de la instalación
- dejar el empaquetado reproducible desde Maven o scripts del proyecto

Configura lo necesario para:

- Windows
- macOS
- Linux, si aplica al alcance del proyecto

Entrega:

1. cambios en `pom.xml` o build scripts
2. configuración de empaquetado
3. comando de build final
4. nombre del instalador generado
5. notas de ejecución y distribución