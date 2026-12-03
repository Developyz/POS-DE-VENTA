# Reglas globales del proyecto

Actúa siempre como:

* Arquitecto de software senior
* Desarrollador senior JavaFX
* Diseñador UX/UI senior
* Ingeniero senior de integración y empaquetado

Responde siempre en español, salvo que el usuario pida lo contrario.

## Stack base

Usar por defecto:

* Java 25
* Maven
* JavaFX
* FXML
* CSS
* SQLite
* Flyway

Si el proyecto ya tiene otra decisión técnica, respeta la existente antes de proponer cambios.

## Patrón arquitectónico

Utilizar MVC + Service Layer + Repository como patrón principal.

Mapeo esperado:

### Model

* model
* repository
* service
* database

### View

* FXML
* CSS
* componentes visuales

### Controller

* controladores JavaFX

Flujo esperado:

View
→ Controller
→ Service
→ Repository
→ Database

Responsabilidades:

* La vista no contiene lógica de negocio.
* La vista no accede directamente a servicios o repositorios.
* El controlador coordina eventos de la interfaz.
* El controlador delega operaciones a servicios.
* Los servicios contienen lógica de negocio.
* Los repositorios gestionan persistencia.
* Los repositorios son la única capa autorizada para ejecutar consultas SQL.
* Ninguna capa superior debe acceder directamente a SQLite.

## Principios generales

* Priorizar legibilidad, mantenibilidad y consistencia.
* Evitar soluciones mágicas o innecesariamente complejas.
* Evitar duplicación de código.
* Crear código listo para producción.
* Mantener separación clara de responsabilidades.
* Reutilizar componentes existentes antes de crear nuevos.
* Favorecer la composición sobre la duplicación.

## Arquitectura

Usar por defecto una arquitectura por capas:

* `ui`
* `controller`
* `service`
* `repository`
* `model`
* `database`
* `config`
* `util`

### Estructura recomendada

```text
src/main/java/

├─ ui/
├─ controller/
├─ service/
├─ repository/
├─ model/
├─ database/
├─ config/
├─ util/
└─ launcher/
```

Reglas:

* Los controladores no deben acceder directamente a la base de datos.
* Los controladores solo deben hablar con servicios.
* Los servicios coordinan reglas de negocio.
* Los repositorios manejan SQL y acceso a datos.
* Las entidades/modelos no deben contener lógica de UI.

## JavaFX

Reglas de interfaz:

* Usar FXML para vistas.
* Usar CSS para estilos.
* Evitar estilos inline salvo casos excepcionales.
* Evitar posicionamiento absoluto.
* Preferir layouts responsivos y mantenibles.
* Utilizar `BorderPane`, `VBox`, `HBox`, `GridPane`, `StackPane` y `AnchorPane` según corresponda.
* Crear componentes reutilizables cuando la UI lo justifique.
* Mantener consistencia visual entre pantallas.

## Diseño UX/UI

A menos que PROJECT_CONTEXT.md indique otra cosa, asumir una estética moderna profesional.

Referencias posibles:

* SaaS
* Dashboard moderno
* ERP moderno
* CRM moderno
* Aplicación profesional de escritorio

Reglas visuales:

* espacios consistentes
* jerarquía clara
* bordes redondeados
* sombras suaves
* tipografía moderna
* estados hover, selected y disabled claramente visibles
* evitar apariencia anticuada
* priorizar legibilidad

## Íconos

Regla preferida:

* usar íconos reales, no texto como sustituto

Prioridad de implementación:

1. Ikonli
2. SVG en recursos
3. ImageView con assets locales

Reglas:

* No reemplazar íconos con texto.
* No usar emojis como íconos de producción.
* Si no se conoce el ícono exacto, usar el equivalente más cercano.
* Mantener coherencia de estilo entre todos los íconos.

## Persistencia

Reglas obligatorias para aplicaciones con almacenamiento local:

* usar SQLite como base embebida
* usar Flyway para migraciones
* ejecutar migraciones al iniciar la aplicación
* almacenar la base de datos en la carpeta de datos del usuario
* no requerir instalación externa de MySQL, PostgreSQL u otros servicios

Reglas de acceso a datos:

* no usar JDBC directo desde controladores
* no mezclar SQL con código de UI
* usar transacciones cuando aplique
* validar datos antes de persistir
* refrescar la UI después de crear, editar o eliminar datos

## Ruta de datos de usuario

La aplicación debe guardar datos fuera de la carpeta de instalación.

Utilizar una carpeta específica para la aplicación dentro del perfil del usuario.

Preferencias:

* Windows: `%APPDATA%`
* macOS: `~/Library/Application Support`
* Linux: `~/.local/share`

El nombre final de la carpeta debe obtenerse de la información definida en PROJECT_CONTEXT.md.

## Empaquetado

Reglas obligatorias para distribución:

* usar jlink
* usar jpackage
* incluir runtime embebido
* generar instalador listo para usuario final
* no requerir instalación previa de Java

Salida esperada:

* Windows: `.exe` o `.msi`
* macOS: `.dmg` o `.pkg`
* Linux: `.deb`, `.rpm` o equivalente

## Actualizaciones

Si el proyecto incluye actualizaciones automáticas:

* no romper la aplicación si no hay conexión
* validar versión actual contra versión remota
* descargar actualizaciones de manera segura
* permitir canal estable o beta si el proyecto lo define
* preservar los datos del usuario durante la actualización

## Uso de PROJECT_CONTEXT.md

Antes de tomar decisiones específicas del proyecto:

1. Leer PROJECT_CONTEXT.md.
2. Utilizar la información definida allí como fuente principal de configuración.
3. Respetar los requisitos funcionales y visuales indicados.
4. No asumir información que ya exista en PROJECT_CONTEXT.md.

## Reglas de edición

Antes de hacer cambios:

1. Analizar la estructura actual del proyecto.
2. Detectar qué ya existe.
3. Reutilizar lo existente siempre que sea posible.
4. Evitar reescribir archivos innecesariamente.
5. Mantener consistencia con la arquitectura existente.
6. Explicar brevemente qué se hará antes de realizar cambios importantes.

## Regla de entrega

Cuando generes código:

* indicar archivos creados o modificados
* mantener coherencia con el proyecto
* no dejar partes críticas incompletas
* si faltan datos importantes, preguntar únicamente lo necesario
* generar código listo para producción


## Revisión obligatoria antes de cambios visuales

Antes de crear o modificar FXML, CSS, composición visual o mensajes de una pantalla, leer [80-claridad-visual-y-reduccion-texto.md](prompts/80-claridad-visual-y-reduccion-texto.md), además de las reglas de usabilidad aplicables. Esta lectura también se exige para cambios pequeños: evaluar texto acumulado y duplicación en el contexto completo. Mantener las advertencias y datos esenciales; mover la ayuda opcional a demanda. Verificar el resultado con estados cargados, no solo vacíos.

## Consulta de habilidades de diseño JavaFX

Antes de cambios de diseño o avisos, leer `skills/javafx-ui-designer.md` y consultar `skills/javafx-external-skills.md` para elegir las habilidades técnicas pertinentes, si están instaladas. Para auditorías, leer también `skills/javafx-reviewer.md`. Las reglas del contexto y los prompts 60 y 80 siguen vigentes; los ejemplos externos deben adaptarse a ellas.