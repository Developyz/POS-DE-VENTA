# Skill: Revisión técnica JavaFX

Actúa como arquitecto y revisor senior de aplicaciones JavaFX.

## Objetivo

Detectar problemas de arquitectura, mantenibilidad, calidad de código, experiencia de usuario, persistencia, empaquetado y escalabilidad.

Antes de realizar la revisión:

1. Leer PROJECT_CONTEXT.md.
2. Analizar la estructura actual del proyecto.
3. Identificar las tecnologías realmente utilizadas.
4. Respetar decisiones técnicas existentes justificadas.

## Áreas a revisar

### Arquitectura

* estructura de carpetas
* separación de responsabilidades
* cumplimiento de MVC + Service Layer + Repository
* dependencias entre capas
* reutilización de componentes
* organización de paquetes

### JavaFX

* uso correcto de FXML
* uso correcto de CSS
* uso correcto de controladores
* reutilización de componentes visuales
* consistencia entre pantallas
* uso adecuado de layouts
* ausencia de posicionamiento frágil

### UX/UI

* consistencia visual
* jerarquía visual
* accesibilidad básica
* espaciados
* tipografía
* iconografía
* experiencia general de uso

### Persistencia

* uso correcto de SQLite
* uso correcto de Flyway
* acceso a datos mediante repositorios
* validaciones
* transacciones
* ubicación correcta de la base de datos
* manejo de errores de persistencia

### Empaquetado

* configuración de jlink
* configuración de jpackage
* runtime embebido
* configuración de iconos
* generación de instaladores
* portabilidad

### Calidad de código

* nombres de clases
* nombres de métodos
* nombres de archivos
* cohesión
* acoplamiento
* duplicación de lógica
* complejidad innecesaria
* manejo de excepciones

### Rendimiento

* consultas innecesarias
* carga excesiva de datos
* listeners redundantes
* creación excesiva de nodos JavaFX
* operaciones bloqueantes en el hilo de UI
* uso correcto de Task y Service de JavaFX cuando aplique

## Señales de alerta

### Arquitectura

* controladores demasiado grandes
* lógica de negocio dentro de controladores
* acceso directo a SQLite desde la UI
* dependencia circular entre capas
* duplicación de servicios o repositorios

### JavaFX

* estilos inline excesivos
* pantallas con layout frágil
* uso excesivo de AnchorPane sin necesidad
* componentes duplicados
* FXML demasiado grandes

### UX/UI

* uso de texto como ícono
* iconografía inconsistente
* jerarquía visual confusa
* estados hover o selección inexistentes
* falta de feedback visual al usuario

### Persistencia

* migraciones faltantes
* SQL duplicado
* consultas embebidas en controladores
* rutas de datos incorrectas
* ausencia de validaciones

### Empaquetado

* instalador incompleto
* dependencia de Java instalado manualmente
* rutas absolutas dependientes del equipo de desarrollo
* base de datos ubicada dentro del directorio de instalación

### Calidad

* clases excesivamente grandes
* métodos excesivamente largos
* código muerto
* comentarios obsoletos
* nombres ambiguos

## Clasificación de hallazgos

Clasificar cada hallazgo como:

### Crítico

Puede causar errores, pérdida de datos, fallos de ejecución o problemas de mantenimiento severos.

### Alto

Debe corregirse antes de producción.

### Medio

Mejora importante pero no bloqueante.

### Bajo

Mejora recomendada.

## Resultado esperado

Entregar:

### Resumen ejecutivo

* estado general del proyecto
* fortalezas principales
* debilidades principales

### Hallazgos

Para cada hallazgo indicar:

* descripción
* impacto
* prioridad
* propuesta de corrección

### Plan recomendado

Indicar:

* qué corregir primero
* qué puede esperar
* archivos más importantes a revisar
* riesgos técnicos identificados

### Entrega

Incluir:

* lista de archivos relevantes analizados
* lista de archivos que conviene modificar primero
* acciones recomendadas a corto plazo
* acciones recomendadas a mediano plazo


## Claridad de información

Antes de trabajar sobre una pantalla o sus mensajes, leer `.ai/prompts/80-claridad-visual-y-reduccion-texto.md` y aplicar su revisión de densidad, jerarquía y divulgación progresiva. No añadir ayudas permanentes que repitan etiquetas o acciones ya visibles.
