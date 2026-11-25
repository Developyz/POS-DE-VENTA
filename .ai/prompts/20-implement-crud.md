Lee primero:

- `.ai/README.md`
- `.ai/AGENTS.md`
- `.ai/PROJECT_CONTEXT.md`
- `.ai/skills/javafx-data-layer.md`

Analiza la pantalla o módulo actual y agrega persistencia local completa.

Objetivo:

- implementar CRUD real para la entidad o módulo actual
- usar SQLite + Flyway
- conectar la UI con la capa de persistencia

Reglas:

- no acceder a la base de datos desde el controlador
- usar servicios y repositorios
- crear migraciones Flyway
- guardar la base en la carpeta del usuario
- mantener la UI sincronizada con la fuente de datos

Implementar, según aplique:

- crear entidad/modelo
- crear repositorio
- crear servicio
- crear migración Flyway
- conectar formulario con persistencia
- cargar datos al abrir la pantalla
- refrescar tabla o listas después de cambios
- editar y eliminar elementos
- validaciones mínimas de entrada

Si la entidad no existe todavía, crearla.

Entrega:

- archivos nuevos
- archivos modificados
- flujo de datos implementado
- resumen breve del CRUD