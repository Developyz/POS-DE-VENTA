# Historial de desarrollo

Registro de los cambios principales y del estado conocido del POS para dar
continuidad a futuras sesiones.

## 2026-11-25 - Version 1.0.2

- Se diagnostico el error de inicio del MSI. El texto `Failed to launch JVM`
  era generico: la JVM iniciaba y JavaFX fallaba al cargar `primary.fxml`
  porque `fas-house` no existia en el pack Ikonli usado por el proyecto.
- Se validaron los literales de iconos de las vistas y se reemplazaron los
  nombres no admitidos por descriptores existentes en Ikonli 12.4.0.
- Las categorias conservan sus claves historicas en la base de datos; el
  controlador convierte esas claves a literales compatibles al renderizar.
- Se agregaron `IconLiteralTest` y `CategoryIconTest`.
- `mvn verify` finalizo con 16 pruebas aprobadas.
- Se genero `gestor/target/installer/demo-1.0.2.msi` con runtime Java 25.
- Se verifico el inicio del paquete de prueba: se abrio el dashboard y la base
  SQLite existente aparecio conectada; no se registraron ventas.

## Trabajo previo incorporado en la primera linea de versiones

- Se cambio el nivel de compilacion y runtime a Java 25 LTS.
- Se protegieron multiplicaciones y sumas de importes con operaciones exactas
  para detectar overflow en vez de guardar resultados incorrectos.
- Se agregaron casos de regresion para importes fuera del rango permitido.
- La busqueda de productos en Nueva venta se movio a segundo plano, con
  debounce de 250 ms y descarte de respuestas antiguas.
- Se creo `gestor/scripts/package-windows.ps1` para automatizar pruebas,
  dependencias de runtime, `jdeps`, `jlink` y `jpackage`.
- Se agrego `pos.Launcher` como bootstrap de JavaFX para los paquetes Windows.

## Arquitectura actual observada

- Vistas JavaFX: `gestor/src/main/resources/pos/*.fxml` y `styles.css`.
- Controladores de pantalla: clases `*Controller` en
  `gestor/src/main/java/pos/`.
- Modelo, persistencia y negocio: paquetes `model`, `repository`, `service` y
  `database`.
- Migraciones: `gestor/src/main/resources/db/migration/`.
- La carpeta `pos/controller/` solo contiene `AppController`, que no tiene
  referencias desde FXML ni desde otras clases. Confirmar su proposito antes
  de eliminarlo o mover controladores.
- La base local de Windows es `%APPDATA%\\demo\\pos_tienda.db`.
- El nombre tecnico y visible sigue siendo `demo`; el nombre final del producto
  no se ha cambiado.

## Pendientes conocidos

- Decidir el nombre comercial definitivo y actualizar el nombre tecnico
  `demo` si corresponde.
- Decidir si se reorganizan los controladores bajo `pos.controller` y revisar
  el `AppController` sin uso.
- Validar impresion con el modelo y ancho real de la impresora termica.
- Evaluar control de stock, caja, codigos de barras y facturacion, actualmente
  fuera del alcance inicial.
- Antes de publicar nuevas versiones, correr `mvn clean verify` y generar el
  MSI desde `gestor/scripts/package-windows.ps1`.
