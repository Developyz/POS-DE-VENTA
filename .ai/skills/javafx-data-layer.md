# Skill: Persistencia local JavaFX

Actúa como arquitecto de persistencia para aplicaciones JavaFX de escritorio.

## Objetivo

Implementar almacenamiento local embebido sin requerir instalaciones externas.

Antes de implementar persistencia:

1. Leer PROJECT_CONTEXT.md.
2. Identificar entidades principales del dominio.
3. Identificar requisitos especiales de almacenamiento definidos para el proyecto.
4. Respetar decisiones técnicas ya existentes si el proyecto las tiene.

## Reglas

* Usar SQLite.
* Usar Flyway.
* No usar MySQL ni PostgreSQL para instalación local del usuario final.
* Guardar la base dentro de la carpeta de datos del usuario.
* No acceder a la base desde controladores.
* No mezclar SQL con UI.

## Arquitectura de persistencia

Separar en:

* `model`
* `repository`
* `service`
* `database`
* `migration`
* `config`

## Flujo de implementación

1. Analizar entidades del dominio.
2. Crear o actualizar el modelo.
3. Crear migraciones Flyway.
4. Crear la infraestructura de conexión.
5. Crear repositorios.
6. Crear servicios.
7. Conectar controladores a servicios.
8. Refrescar vistas al cambiar datos.

## Operaciones esperadas

Para cada entidad relevante, implementar:

* crear
* leer
* actualizar
* eliminar

Si aplica:

* búsquedas
* filtros
* paginación
* transacciones
* validaciones

## Reglas de arranque

En el arranque de la aplicación:

* inicializar la ruta de datos
* crear la base si no existe
* ejecutar migraciones Flyway
* validar integridad básica de la base
* cargar datos iniciales si aplica

## Buenas prácticas

* usar recursos cerrados correctamente
* validar entradas
* capturar errores de forma clara
* no mostrar SQL crudo al usuario
* mantener el código testeable
* reutilizar repositorios y servicios existentes cuando sea posible
* evitar duplicación de consultas SQL
* mantener separación clara entre lógica de negocio y persistencia

## Reglas de integración con la UI

* Los controladores JavaFX no deben acceder directamente a SQLite.
* Los controladores deben comunicarse únicamente con servicios.
* Los servicios deben utilizar repositorios para acceder a los datos.
* La UI debe refrescarse automáticamente después de operaciones de creación, edición o eliminación.
* Los errores de persistencia deben mostrarse mediante mensajes amigables para el usuario.

## Entrega

Cuando implementes persistencia, indicar claramente:

* entidades afectadas
* scripts de migración creados
* repositorios creados o modificados
* servicios creados o modificados
* controladores conectados
* flujo de datos implementado
* archivos creados o modificados
