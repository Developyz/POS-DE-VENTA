# Mejoras de interacción implementadas — 27/11/2026

## Resultado

Se implementó la primera intervención recomendada: protección del trabajo durante la sesión, recuperación después de guardar ventas y reorganización del catálogo. También se corrigieron accesos y mensajes relacionados. La auditoría original se conserva como diagnóstico histórico; este documento registra el estado posterior.

### Comportamiento disponible

- La navegación reutiliza las pantallas durante la sesión. Conserva carrito, cobro pendiente, formularios, búsqueda y selección. Al regresar, refresca consultas sin borrar borradores modificados. Cerrar la aplicación pregunta si hay trabajo pendiente.
- La transacción de venta devuelve identificador y número de ticket juntos. Ya no se consulta el número después de guardar para decidir si se limpia el carrito. Un fallo al abrir la vista previa se comunica como venta guardada.
- Cambiar de venta o buscar en Historial solicita descartar una devolución pendiente. Cancelar mantiene su información y restaura la selección anterior.
- El OCR protege el cierre por botón y por X. También considera modificaciones del texto reconocido y eliminación de propuestas. El cierre posterior al guardado exitoso funciona dentro de la tarea de importación.
- Productos usa toda la anchura del catálogo. «Nuevo producto» abre un formulario y «Editar producto» trabaja sobre la selección explícita. Cancelar protege cambios; guardar conserva filtros y refresca el catálogo.
- Borrar la búsqueda vuelve a mostrar el catálogo correspondiente al filtro de inactivos, incluso después de recargar. Las celdas permiten consultar el texto completo mediante tooltip.
- Categorías mantiene el vínculo entre el formulario y su entidad aunque un filtro la oculte. Cambiar de entidad o reiniciar el formulario protege la edición pendiente.
- Vaciar carrito solicita confirmación. Si el catálogo cambia mientras una venta está pendiente, antes de cobrar se comprueban disponibilidad y modalidad; cambios de importe actualizan el carrito y requieren revisar el cobro y confirmar nuevamente.
- El ticket vuelve a su pantalla de origen. Desde una venta guardada ofrece «Nueva venta»; desde una consulta vuelve al historial conservado.
- La campana se reemplazó por «Estado», y el acceso rápido ahora dice «Historial y devoluciones» sin duplicar destinos bajo promesas distintas. El resumen se actualiza al volver al panel.
- El alta y edición manual rechazan la combinación duplicada nombre/categoría/modalidad, incluidos productos inactivos, de acuerdo con la importación existente.
- El OCR conserva sus instrucciones al terminar una lectura y detecta nombres mayores de 100 caracteres antes de habilitar el guardado.

## Estado respecto de la auditoría

| Hallazgo | Estado de esta intervención |
|---|---|
| UX-01 | Conservación durante sesión y confirmación de cierre. No incluye recuperación tras caída del equipo. |
| UX-02 | Corregido el camino de consulta posterior al commit; resultado de guardado separado de vista previa. |
| UX-03 | Protección de devolución pendiente y restauración al cancelar. |
| UX-04 | Protección de ambos cierres del OCR. |
| UX-05 | Alta y edición explícitas mediante diálogo. |
| UX-06 | Selección de catálogo ya no sustituye un formulario abierto. |
| UX-07 | Búsqueda sobre el conjunto completo del filtro de inactivos. |
| UX-08 | Editor ligado a su entidad; protección al cambiar. |
| UX-09 | Confirmación antes de vaciar. |
| UX-10 | Retorno según origen con estado conservado. |
| UX-11 | Acceso consolidado con nombre correspondiente al destino. |
| UX-12 | Campana sustituida por estado del sistema. |
| UX-13 | Regla de duplicados aplicada al alta/edición manual. Falta prevalidación completa por fila en OCR. |
| UX-14 | Instrucciones de lectura separadas del contador de selección. |
| UX-15 | Límite del nombre anticipado. Falta compartir todas las reglas y conflictos por fila. |
| UX-16 | Pendiente: cancelación de lecturas y medición/traslado de operaciones lentas. |
| UX-17 | Formulario nuevo con etiquetas asociadas, foco inicial y botones Enter/Escape. Revisión global de teclado, DPI y accesibilidad pendiente. |
| UX-18 | Más espacio y texto completo en catálogo. Extracción de navegación compartida y revisión global de estilos pendientes. |

## Verificación

`mvn -o verify` terminó con BUILD SUCCESS: 52 pruebas encontradas, 51 ejecutadas satisfactoriamente, ninguna fallida y una omitida. La omitida es `ReceiptPhotoReviewTest`, que requiere proporcionar una foto mediante `ocr.sample`. Esta entrega no afirma una mejora nueva en precisión del motor OCR.

Las pruebas usaron APPDATA en `gestor/target/ux-final-test-data`, separado de la base del negocio. No se ejecutaron migraciones nuevas ni se modificaron datos reales.

Siete regresiones nuevas cubren conservación de carrito/formulario, búsqueda después de recarga, modo y guardado del diálogo, duplicados inactivos, identidad del ticket devuelta por la transacción, cancelación de ambos cierres del OCR y cancelación del cambio de venta con devolución pendiente. Se mantiene la prueba existente de carga/renderizado FXML.

Se inspeccionaron las capturas generadas de Productos a 1180 px, el formulario de producto y el panel principal. Las verificaciones automáticas también generan vistas a 1366 px. No equivalen a una prueba física de impresora o a validar todas las escalas de Windows.

## Archivos de esta intervención

Nuevos:

- `gestor/src/main/java/pos/ui/WorkspaceScreen.java`
- `gestor/src/main/java/pos/ui/Confirmations.java`
- `gestor/src/main/java/pos/model/SavedSale.java`
- `gestor/src/main/java/pos/controller/ProductFormController.java`
- `gestor/src/main/resources/pos/product-form.fxml`
- Este registro de implementación.

Modificados:

- `gestor/src/main/java/pos/App.java`
- Controladores `CategoryController`, `NewSaleController`, `PrimaryController`, `ProductController`, `ReceiptImportController`, `SaleHistoryController` y `TicketPreviewController` dentro de `gestor/src/main/java/pos/controller/`.
- `gestor/src/main/java/pos/repository/SaleRepository.java`
- `gestor/src/main/java/pos/service/ProductService.java`
- `gestor/src/main/java/pos/service/SaleService.java`
- Vistas `products.fxml`, `primary.fxml`, `ticket-preview.fxml` y `styles.css` dentro de `gestor/src/main/resources/pos/`.
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`.

Los demás cambios que ya existían en el árbol de trabajo se conservaron.

## Para probar y continuar

Los cambios están en el código y en `gestor/target/gestor-1.0.2.jar`, generado con esta verificación. Reiniciar la aplicación desde el proyecto para cargarlos. Una ventana que ya estaba abierta mantiene la versión anterior; el instalador previo requiere un nuevo empaquetado. No se cerró la aplicación del usuario ni se creó un instalador nuevo.

La conservación de borradores es en memoria durante la sesión. El aviso al cerrar permite cancelar o descartar; no guarda automáticamente productos, ventas ni devoluciones incompletas. Respaldo/restauración y recuperación ante caída siguen siendo trabajos separados.

Siguiente intervención recomendada: validación completa por fila del OCR y cancelación segura de lecturas. Después, pruebas de teclado/DPI y habilitación de respaldo/restauración antes del uso operativo definitivo.