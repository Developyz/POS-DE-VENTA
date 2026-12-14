# Historial de cambios

## Sin publicar

- PIN de encargado opcional (PBKDF2, bloqueo temporal tras 5 intentos) para
  reembolsos, cambios de precio, movimientos de stock y restauración.
- Respaldo automático diario en `%APPDATA%\demo\backups\automaticos`,
  conservando las últimas 14 copias.
- Registro de errores con rotación en `%APPDATA%\demo\logs`.
- Las conexiones SQLite esperan hasta 5 s ante bloqueos en lugar de fallar.
- Formato único para las fechas guardadas (`Timestamps`).
- Los controladores obtienen servicios desde `Services`, sin crear repositorios.
- Migración V5: columnas del PIN y eliminación del índice duplicado de
  `ticket_number`. Se retiró `TransactionService`, que no se usaba.
- Integración continua en GitHub Actions (Windows, Java 25, `mvn verify`).

## 1.0.2 - 2026-11-25

- Se corrigieron los literales de iconos incompatibles con Ikonli 12.4.0 que
  hacian fallar la carga de FXML y mostraban el mensaje generico
  `Failed to launch JVM`.
- Se conservaron las claves de icono de categoria ya guardadas y se separaron
  de los literales usados para dibujarlas.
- Se agregaron pruebas para los iconos en FXML y para las claves persistidas.
- Se genero un MSI con runtime Java 25 incluido y se verifico el inicio de la
  pantalla principal.

## 1.0.1

- Se agrego `pos.Launcher` como punto de entrada explicito para iniciar
  correctamente JavaFX desde el ejecutable empaquetado.
- La primera instalacion revelo un fallo de carga de iconos que quedo corregido
  en 1.0.2.

## 1.0.0

- Se preparo el primer instalador MSI de Windows con `jlink` y `jpackage`.
- Se establecio Java 25 como runtime y nivel de compilacion.
- Se incorporaron validaciones aritmeticas exactas para evitar desbordamientos
  en calculos de ventas.
- Se implemento la busqueda asincrona de productos con debounce y descarte de
  resultados obsoletos.
