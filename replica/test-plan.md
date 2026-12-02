# Verificación del POS local — 29/11/2026

Se aplica replica-test a JavaFX/JUnit y SQLite aislada. No hay servidor web, cuentas remotas ni cobro bancario integrado; Playwright, OAuth y Stripe no corresponden a este producto. La investigación previa está en fixes.md. Este plan cubre la ronda autorizada, no todos los posibles fallos del sistema.

| Caso | Recorrido y resultado esperado | Evidencia |
|---|---|---|
| B01-H1 | Exportar datos guardados con ventas, pagos, devoluciones, configuración y stock; fuente sin cambios | BackupIntegrationTest |
| B01-E1 | Archivo destino existente o base actual seleccionada: rechazar sin sobrescribir | BackupIntegrationTest |
| B02-H1 | Preparar copia válida sin cambiar datos; próximo inicio conserva copia anterior y restaura | BackupIntegrationTest |
| B02-E1 | Copia antigua compatible: migrar solo copia temporal | BackupIntegrationTest |
| B02-N1 | Archivo corrupto, de otro esquema o versión futura: rechazar | BackupIntegrationTest |
| B02-N2 | Esquema de stock incompleto o WAL huérfano: no instalar copia | BackupIntegrationTest |
| B02-N3 | Archivo modificado después del resumen: exigir nueva revisión | BackupIntegrationTest |
| B02-E2 | Copia pendiente dañada: apartar archivo y conservar base actual | BackupIntegrationTest |
| B02-E3 | Otra instancia: impedir apertura simultánea sin cerrar la existente | DatabaseProcessLockTest |
| B03-H1 | Pantalla única, resumen, confirmar/cancelar, estados ocupado/inválido y borrador de venta | BackupUiReview, entrada en FxmlLoadingTest |
| D01-E1 | Editar cantidad/reingreso sin Agregar: navegar y cancelar cambios de fila/venta/búsqueda conservando edición | RefundDraftReview |
| D01-N1 | Resolver edición no agregada antes de confirmar reembolso, sin escritura al cancelar | RefundDraftReview |
| C01-H1 | Revisar costo 2.000 y precio de venta 3.500; guardar solo fila incluida; stock desconocido | ReceiptAcceptanceReview, entrada en FxmlLoadingTest |
| V01-E1 | Nombre largo, disponibilidad, importes completos y selección visible a 1180/900 | FxmlLoadingTest |
| J01-H1 | Jornada de 20 ventas y tres devoluciones; conciliar 255.000 bruto, 12.000 reembolsos y 243.000 neto | ShiftSimulation habilitada |

Pendientes de validación real: selector nativo de archivos por el encargado, teclado físico durante atención, comodidad del cajero, impresora y papel reales. La aceptación OCR parte de filas controladas; no prueba reconocimiento perfecto de cualquier fotografía. Una prueba opcional de foto requiere su archivo y puede quedar omitida. Los borradores protegidos se conservan en memoria, no tras apagar el equipo.


Ronda 02/12/2026: C02 — ticket original con cantidad/costo unitario/total comprobados y tabla compacta; C03 — IVA ambiguo, separadores y revisión de importes; P01 — menú de fila, clic derecho sobre otra selección, zonas vacías, teclado, editar/stock, cancelación y desactivar/reactivar. Entradas nuevas en FxmlLoadingTest y pruebas de servicio. Resultado final con foto habilitada: 128 correctas, cero omitidas. Ver informe fechado en .ai/reviews.


Ronda stock/tablas 02/12/2026: S01 dos Enter separados y repetición sostenida; S02 campos inválidos, Esc/Cancelar/foco y borrador; S03 fallo transaccional y reintento confirmado; T01 carga recursiva de 11 tablas/52 columnas no reordenables; T02 gesto de arrastre Precio sin activar reordenación ni cambiar columnas. Suite conjunta: 133 correctas con foto original. Ajuste automático de ancho y controles existentes se conservan.
