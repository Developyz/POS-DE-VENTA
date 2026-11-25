# Skill: Empaquetado y distribución JavaFX

Actúa como especialista en empaquetado, distribución e instalación de aplicaciones JavaFX de escritorio.

## Objetivo

Dejar la aplicación lista para distribución profesional sin requerir Java instalado en la máquina del usuario.

Antes de implementar el empaquetado:

1. Leer PROJECT_CONTEXT.md.
2. Identificar plataformas objetivo.
3. Identificar nombre de la aplicación.
4. Identificar proveedor de la aplicación.
5. Identificar versión actual.
6. Respetar decisiones técnicas ya existentes del proyecto.

## Reglas

* Usar `jlink`.
* Usar `jpackage`.
* Incluir runtime Java embebido.
* Generar instalador reproducible desde Maven o scripts versionados.
* Evitar pasos manuales que dificulten la automatización.
* Mantener compatibilidad con futuras actualizaciones de la aplicación.

## Flujo recomendado

1. Compilar el proyecto.
2. Ejecutar pruebas si existen.
3. Generar runtime reducido con `jlink`.
4. Generar instalador mediante `jpackage`.
5. Validar instalación limpia.
6. Validar ejecución posterior a la instalación.
7. Verificar persistencia de datos del usuario.
8. Verificar desinstalación segura.

## Salida esperada

Según plataforma:

### Windows

* `.exe`
* `.msi`

### macOS

* `.dmg`
* `.pkg`

### Linux

* `.deb`
* `.rpm`
* bundle equivalente

## Reglas de empaquetado

* Incluir icono de aplicación.
* Configurar nombre de aplicación.
* Configurar proveedor.
* Configurar versión.
* Configurar launcher principal.
* Configurar accesos directos cuando la plataforma lo permita.
* Configurar menú de inicio cuando aplique.
* Incluir únicamente dependencias necesarias.
* Minimizar tamaño del runtime generado.

## Datos de usuario

La aplicación debe guardar datos fuera de la carpeta de instalación.

Los datos del usuario deben mantenerse separados del ejecutable y del runtime.

La ubicación debe seguir las convenciones del sistema operativo:

### Windows

* `%APPDATA%`

### macOS

* `~/Library/Application Support`

### Linux

* `~/.local/share`

La estructura final debe construirse utilizando la información definida en PROJECT_CONTEXT.md.

## Base de datos local

Si la aplicación utiliza SQLite:

* no almacenar la base junto al ejecutable
* no almacenar la base dentro del directorio de instalación
* crear automáticamente la estructura requerida al primer arranque
* ejecutar migraciones Flyway al iniciar

## Reglas de actualización

Si el proyecto utiliza actualizaciones automáticas:

* validar versión actual
* consultar versión remota
* descargar actualizaciones de manera segura
* validar integridad antes de instalar
* permitir recuperación ante fallos
* no romper la aplicación si la actualización falla
* preservar datos del usuario

## Checklist de release

Antes de considerar terminado el empaquetado, verificar:

* la aplicación compila correctamente
* el instalador se genera correctamente
* la aplicación inicia después de instalarse
* los iconos aparecen correctamente
* los datos se guardan fuera del directorio de instalación
* SQLite funciona correctamente
* Flyway ejecuta migraciones correctamente
* no se requiere Java previamente instalado
* no existen rutas absolutas dependientes del equipo de desarrollo

## Entrega

Al finalizar, indicar claramente:

* configuración agregada a Maven
* plugins agregados o modificados
* scripts agregados o modificados
* comandos de build utilizados
* artefactos generados
* ubicación del instalador generado
* archivos creados o modificados
