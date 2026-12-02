# Jornada simulada — 28/11/2026

## Resultado

Simulación automatizada satisfactoria de 20 ventas consecutivas y tres devoluciones usando controles JavaFX, servicios reales y SQLite aislada. Suite completa: 100 pruebas, 99 satisfactorias y una prueba fotográfica opcional omitida. Sin fallos ni errores.

No se modificaron los datos del negocio. No se realizaron cobros externos ni impresiones físicas. Los eventos de teclado se generan desde la prueba; la comodidad de un cajero con teclado físico requiere una sesión manual.

## Conciliación

| Concepto | Guaraníes |
| --- | ---: |
| Ventas brutas | 255.000 |
| Efectivo aplicado a ventas | 108.000 |
| Efectivo recibido | 133.000 |
| Vuelto entregado | 25.000 |
| Tarjeta | 85.000 |
| Transferencia | 62.000 |
| Devoluciones | 12.000 |
| Ventas netas | 243.000 |

Devoluciones: 8.000 en efectivo y 4.000 por transferencia. Neto por medio: efectivo 100.000, tarjeta 85.000 y transferencia 58.000. Esto no constituye un cierre de caja con fondo inicial.

Existencias finales verificadas: yogur 12 unidades, galletas 6, torta 5.750 gramos y jugo -4 unidades. El saldo negativo fue provocado deliberadamente y aceptado con la advertencia explícita del sistema; actualmente no se bloquea la venta por faltante.

Se comprobaron 20 ventas únicas, 26 detalles, 24 registros de pago y 32 movimientos de stock. Las devoluciones sanas reponen existencias; la devolución dañada no las repone.

## Recorridos comprobados

- Venta por unidad y por peso; búsquedas, cantidades, edición y eliminación de líneas.
- Efectivo exacto, vuelto, tarjeta, transferencia y pagos divididos con efectivo como primer o segundo medio.
- Efectivo insuficiente y pago dividido incompleto bloquean la revisión.
- Primer Enter revisa; segundo Enter, después de soltar la tecla, guarda una sola venta. Mantener Enter no duplica el cobro.
- Esc permite corregir el pago; modificarlo exige revisar nuevamente.
- Al guardar se limpia el carrito y vuelve el foco a búsqueda para el siguiente cliente.
- Carrito cancelado: cancelar el diálogo lo conserva; aceptar lo vacía sin registrar venta ni descontar stock.
- Navegar al catálogo y volver conserva el borrador.
- Fallo de escritura SQLite provocado: no deja venta parcial, conserva el carrito y permite revisar y reintentar.
- Pago dividido en ventana de 900 × 560: el efectivo enfocado queda dentro del área visible.
- Stock agotado y negativo: advertencia visible antes de confirmar.
- Tres devoluciones; devolución excesiva bloqueada; cancelación y cambio de ticket protegen el borrador sin registrar un cuarto reembolso.
- Indicadores del panel y vista previa del último ticket; volver conserva la pantalla de venta sin crear otro registro.

No se detectó un defecto de producción en estos escenarios. Se ajustó la prueba para aplicar el layout antes de consultar el contenido de la vista previa del ticket.

## Evidencia y reproducción

Archivos en `gestor/target/shift-simulation`: `ventas.csv`, `conciliacion.csv`, `recorrido.txt`, `resultado.txt` y cinco capturas. Se inspeccionaron las capturas de pago compacto, advertencia de stock y último ticket.

Prueba añadida: `gestor/src/test/java/pos/ShiftSimulation.java`, invocada desde `FxmlLoadingTest`. Solo se ejecuta cuando se habilita la propiedad `pos.shiftSimulation`; permanece omitida en pruebas normales.

Desde `gestor`, con Java 25 y Maven disponibles, usar una carpeta nueva dentro de target y restaurar APPDATA al terminar:

```powershell
$previousAppData = $env:APPDATA
try {
    $env:APPDATA = Join-Path (Get-Location) ('target\jornada-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
    mvn '-Dpos.shiftSimulation=true' '-Dtest=FxmlLoadingTest#simulatedTradingDayReconcilesTwentyCustomersAndReturns' test
} finally {
    $env:APPDATA = $previousAppData
}
```

La prueba rechaza una base fuera del directorio target de su compilación. La ejecución entregada usó una compilación aislada en LOCALAPPDATA/demo/build-workspace y una base nueva en su target/full-simulation-data.

## Pendiente manual

Probar una fila de clientes con teclado físico, escala de Windows y monitor habituales; evaluar rapidez y comodidad con un cajero. Verificar impresión física en la impresora del negocio. Esta simulación no mide rendimiento sostenido durante horas ni sustituye esas comprobaciones.
