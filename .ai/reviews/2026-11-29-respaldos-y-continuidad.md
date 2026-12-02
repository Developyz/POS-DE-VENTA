# Continuidad, respaldos y lectura del POS — 29/11/2026

## Resultado implementado

Se aplicaron las prioridades aceptadas del análisis de replica-entrepreneur, manteniendo JavaFX, SQLite local, guaraníes enteros y las reglas monetarias existentes. Los cuatro especialistas revisaron ventas, catálogo, devoluciones y diseño; la integración y pruebas fueron centralizadas.

- **Respaldos** en la barra lateral de las cinco pantallas principales. Exporta una instantánea consistente de los datos guardados, incluso con operaciones SQLite ya confirmadas en WAL. No respalda formularios en memoria.
- **Restauración diferida**: elegir archivo, validar resumen, confirmar «Restaurar y cerrar», volver a abrir. La preparación no cambia la base actual. Antes de instalar el pendiente al iniciar se genera una copia del estado anterior en `%APPDATA%\demo\backups`. Si falla validación/consolidación/copia previa, no se instala el respaldo. Un pendiente inválido se aparta como `restore-rejected-*.db`.
- **Protecciones**: sin restaurar con borradores; sin salir durante tareas de respaldo; bloqueo de segunda instancia; integridad y relaciones SQLite; tablas y columnas operativas; migraciones compatibles sobre copia temporal; hash del archivo aprobado para detectar cambios entre revisión y preparación; rechazo de WAL/SHM huérfanos. No se sobrescribe un archivo de exportación existente.
- **Lectura de productos**: búsqueda y detalle de Historial agrupan nombre y sus datos relacionados, conservando importes en columna independiente. Selección distinguible al pasar a cantidad; nombres envueltos e importes medidos. Se retiraron columnas visualmente redundantes, conservando sus datos.
- **Devoluciones**: cantidad o reingreso editados antes de Agregar cuentan como borrador. Cancelar un cambio de fila/venta/búsqueda conserva selección y valores; navegar conserva sesión. La edición no agregada se resuelve antes de confirmar un reembolso. No hay recuperación del borrador tras apagar/cerrar.
- **Aceptación de importación**: recorrido real de revisión y guardado de filas controladas; costo 2.000 no se copia al precio de venta; precio revisado 3.500, solo fila incluida persistida y stock desconocido. Se conserva carga manual y Excel, con pruebas de duplicados y rollback.

## Diseño y mensajes

Se aplicaron prompts 60, 70 y 80. Dos tarjetas separan exportar de restaurar; el detalle de archivo aparece tras validación. Consecuencia de reemplazar y aplicar al reinicio permanece visible; el progreso y los errores tienen estado propio. Se corrigió texto heredado blanco sobre tarjeta blanca y se separó error rojo de éxito verde. No se añadieron instrucciones permanentes a Nueva venta ni ventanas de trabajo superpuestas. Selectores y confirmaciones siguen siendo diálogos puntuales.

Capturas revisadas a 1180×720 y 900×560: búsqueda con nombre largo/precio grande/selección, respaldo válido e inválido, protección de venta pendiente y productos de devolución. El panel de productos de Historial tiene altura preferida 260 para mostrar entero el primer registro largo al revelarlo con el scroll exterior. No se afirma una auditoría completa de accesibilidad ni mejora porcentual de rapidez.

## Verificación

Compilación aislada: `%LOCALAPPDATA%\demo\build-workspace\backups-verify-20261129-182757`. APPDATA de cada ejecución quedó dentro de `target`; no se usó la base del negocio ni se cerró la instancia real.

- `mvn -o -Dpos.shiftSimulation=true verify`: **121 pruebas, 120 correctas, cero fallos/errores y una foto opcional omitida**. Registro `release-build.log`.
- Nueve pruebas de integración de respaldos: datos, pagos/stock/configuración, restauración/copia previa, versión antigua, corrupción/versión futura, WAL, esquema incompleto, pendiente inválido y archivo cambiado.
- Una prueba con dos JVM confirma rechazo de segunda instancia sin cerrar la primera.
- Cincuenta pruebas JavaFX, incluida aceptación de ticket revisado y Respaldos. Jornada: 20 ventas, tres devoluciones, bruto 255.000, reembolsos 12.000 y neto 243.000.
- `RefundDraftReview` complementaria: PASSED, sin reembolsos nuevos; selección, borradores, cancelaciones y lectura a dimensiones reales. Evidencia original en `refund-draft-20261129-182010/target/refund-draft-review`.
- Verificación focal posterior del último estilo/mensajes de Respaldos y generación del JAR: registros `backup-style-build.log` y `backup-copy-build.log`: una prueba focal correcta en cada ejecución, cero fallos/errores. Se revisó la captura final con resumen y advertencia legibles.

Los dos fallos de restauración se reprodujeron con pruebas rojas antes de corregirlos (2 fallos en ocho casos iniciales); luego pasaron las regresiones. Las correcciones de pruebas de esta ronda incluyeron adjuntar Scene antes de probar confirmaciones, respetar el límite de 100 caracteres y leer correctamente la salida de Windows. No se atribuyeron esos tres ajustes al comportamiento del usuario.

## Archivos principales

- `pos/model/BackupInfo.java`, `pos/repository/BackupRepository.java`, `pos/service/BackupService.java`, `pos/controller/BackupController.java`, `pos/backups.fxml`.
- `DatabaseManager.java`, `App.java`, controladores y FXML de navegación.
- `NewSaleController.java`, `SaleHistoryController.java`, `history.fxml`, `styles.css`.
- `BackupIntegrationTest`, `DatabaseProcessLockTest`, `BackupUiReview`, `ReceiptAcceptanceReview`, `RefundDraftReview`, entradas de `FxmlLoadingTest`.
- Plan y fallos reproducidos: `replica/test-plan.md`, `replica/bugs.md`.

## Pendientes reales

Prueba con encargado/teclado físico, selector nativo de archivos y restauración guiada por el encargado sobre datos de ensayo; impresora y papel reales. La aceptación OCR no mide exactitud sobre todas las fotografías; la prueba opcional de foto se omitió por falta de su archivo. No se añadieron caja diaria, fiscalidad, lotes/vencimientos, nube ni cobro bancario. La recuperación supone el cierre normal de las conexiones del POS y no promete reparar una base físicamente dañada ni fallos del disco.

Artefacto preparado: `gestor/target/gestor-1.0.2.jar`. Capturas y registros de verificación copiados a `gestor/target/continuity-review/`. Los archivos de src de la copia verificada coinciden byte a byte con los del proyecto al entregar.
