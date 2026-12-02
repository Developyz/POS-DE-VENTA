# Errores reproducidos en la ronda de continuidad

No se crearon commits. Los cambios permanecen en el árbol de trabajo.

## B-01 — S1 — Restauración aceptaba esquema de stock incompleto
- Pasos: crear SQLite V4 compatible; eliminar stock_movement; preparar restauración.
- Esperado: rechazar antes de reemplazar datos.
- Resultado inicial: preparación aceptada. BackupIntegrationTest.missingStockTableMustBeRejectedBeforeRestoration falló en backups-first-20261129-182020.
- Corrección: comprobar columnas/tablas operativas según versión, antes y después de migrar copia temporal.
- Estado: corregido; regresión pasó en la verificación posterior.

## B-02 — S1 — Restauración sobre residuos WAL con principal ausente
- Pasos: preparar respaldo; principal ausente; dejar archivo -wal; aplicar pendiente.
- Esperado: no instalar datos sobre residuos de una base anterior.
- Resultado inicial: instalación aceptada. BackupIntegrationTest.orphanWalMustPreventInstallationEvenWithoutMainFile falló en la misma compilación.
- Corrección: rechazar presencia de WAL/SHM sin principal, apartando el pendiente y preservando residuos.
- Estado: corregido; regresión pasó.

## B-03 — S3 — Resumen de respaldo blanco sobre tarjeta blanca
- Pasos: abrir Respaldos, validar archivo y examinar captura con CSS real.
- Esperado: nombre, fecha y recuentos visibles.
- Resultado: el resumen tenía texto y espacio, pero heredaba color de Modena sobre fondo transparente.
- Corrección: estilos explícitos de lectura y prueba del color renderizado; estados de error separados del éxito.
- Estado: corregido en fuentes; verificación visual final documentada en informe de .ai/reviews.

Por comprobar con equipo real: impresión física y ergonomía del encargado. No se presentan como errores reproducidos.
