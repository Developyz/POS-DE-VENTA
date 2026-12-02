# Primera revisión con agentes: facilidad de uso y flujo — 28/11/2026

## Resultado y alcance

Tres agentes revisaron áreas independientes en paralelo; el coordinador integró sus hallazgos y realizó las correcciones y pruebas. Se aplicaron las reglas del proyecto y los prompts 60, 70 y 80. Los agentes revisaron también las primeras modificaciones, detectando casos adicionales antes de entregar.

Se corrigieron siete problemas concretos de interacción en cinco controladores. No es una afirmación de que toda la aplicación esté libre de problemas. Los nombres/importes recortados y la protección de ediciones de devolución aún sin agregar quedan expresamente pendientes.

No se crearon módulos nuevos ni se cambiaron precios, reglas de pago, límites del inventario, impresión o persistencia. Se conserva la política vigente: dos Enter separados, advertencia al vender con faltante, ticket automático después del guardado e impresión voluntaria. No se cerró la sesión del negocio ni se utilizaron sus datos para probar.

## Equipo y mapa revisado

| Agente | Responsabilidad | Componentes revisados | Integración |
| --- | --- | --- | --- |
| ventas_usabilidad | Búsqueda, selección, ayuda y cobro | NewSaleController, new-sale.fxml, ScreenShortcuts, ScrollFocus y estilos | Recuperación de lista al buscar y errores de búsqueda en su contexto |
| catalogo_usabilidad | Productos, categorías, stock e importaciones | Controladores y vistas de catálogo/formulario/stock/categorías, validaciones e importaciones | Motivo de stock, mensajes del formulario y acciones sobre categorías visibles |
| historial_usabilidad | Devoluciones, ticket y navegación | SaleHistoryController, history.fxml, TicketPreviewController, App | Cantidad parcial editable y reingreso explícito para cada producto |
| Coordinador | Prioridad, implementación y evidencia | Integración de cinco controladores y pruebas JavaFX | Suite completa, jornada aislada, capturas e informe |

Los agentes trabajaron en lectura y revisión para evitar escrituras simultáneas sobre los mismos archivos. Las correcciones se aplicaron de forma coordinada.

## Hallazgos corregidos

| ID / prioridad | Disparador y problema anterior | Corrección y resultado |
| --- | --- | --- |
| H1 / Alta | Historial: elegir una línea precargaba el máximo, pero Cantidad seguía deshabilitada desde FXML. Las pruebas con setText no detectaban que el cajero no podía escribir una devolución parcial. | selectLine habilita cantidad para unidades y gramos disponibles; bloquea y limpia el campo sin línea disponible. Se comprueban isDisabled/isEditable además del importe. |
| H2 / Alta | Marcar reingreso para A y elegir B conservaba la casilla; B podía heredarlo accidentalmente. | Nueva selección reinicia la casilla. Sin línea disponible se deshabilita. Los detalles pendientes ya agregados mantienen su booleano inmutable. |
| V1 / Media | Atajos ocultaba resultados; escribir/Enter/flecha abajo todavía intentaban enfocar la lista invisible. | Un método sincroniza ayuda, lista y botón. Al reanudar búsqueda se cierra la ayuda. resetSale también la cierra explícitamente aunque la consulta ya esté vacía. |
| V2 / Media | Fallar una búsqueda mostraba un error en el carrito y una recuperación satisfactoria podía dejarlo allí. | El fallo queda en el placeholder de búsqueda, con reintento mediante Enter. Una búsqueda nueva o satisfactoria retira ese estado; no limpia errores ajenos del carrito. |
| C1 / Media | Stock: un motivo de más de 200 caracteres deshabilitaba Guardar sin explicación. | Se muestra un mensaje breve y se marca el campo; corregirlo retira el error y rehabilita Guardar si el resto es válido. El servicio conserva su límite de 1–200. No se presenta el formulario vacío como error. |
| C2 / Media | Producto: modificar otro campo borraba la explicación de un error aún presente en precio/categoría/stock. | Se conserva la identidad del control que causó la validación y solo su corrección elimina ese mensaje. No se añaden párrafos permanentes. |
| C3 / Media | Categorías: el filtro podía ocultar la fila pero Eliminar/Desactivar conservaban la categoría anterior. | Disponibilidad y guardas exigen selección presente en resultados. Se conserva el editor. Cancelar un cambio restaura acciones si la categoría vuelve a estar visible; permanecen bloqueadas si sigue excluida por el filtro. |

Referencias principales: NewSaleController.scheduleProductSearch/chooseSearchResult/setKeyboardHelpVisible/searchAvailableProducts/resetSale; SaleHistoryController.selectLine; StockController.updatePreview; ProductFormController.clearError/validateInput; CategoryController.selectCategory/toggleCategoryStatus/deleteCategory.

## Matriz de acciones y validación

| Pantalla / acción | Condición y respuesta | Verificado |
| --- | --- | --- |
| Venta / Atajos y búsqueda | Ayuda opcional, texto o Enter/flecha devuelve la lista visible y su foco | Eventos JavaFX y captura |
| Venta / Revisar y confirmar | Primer Enter no escribe; segundo separado guarda una vez y abre el ticket; Esc vuelve sin imprimir | Regresión completa y jornada |
| Venta / búsqueda fallida | Estado junto a resultados y reintento con Enter; respuesta antigua no reemplaza la actual ni roba foco | Pruebas existentes de búsqueda lenta/fallida |
| Stock / Guardar movimiento | 200 caracteres válidos; 201 bloquean con motivo visible; corregir no escribe automáticamente | Nueva prueba de frontera y captura a 900 × 560 |
| Producto / Guardar | Validación pendiente sigue explicada aunque cambie otro campo | Nueva prueba, sin guardar modificaciones |
| Categorías / Eliminar y Desactivar | Sin fila visible no operan; filtro y cancelación conservan borrador | Nueva prueba con filtro limpio y filtro que sigue excluyendo A |
| Historial / Agregar devolución | Cantidad editable en unidad/peso; reingreso no pasa a otra línea | Nueva prueba con unidad y gramos, subtotal parcial y detalle sin reingreso |
| Historial / Quitar y guardar devolución | Detalles pendientes, límites y cancelación siguen protegidos | Jornada y pruebas existentes |
| Ticket / Imprimir o salir | Apertura automática; impresión voluntaria; salir no vuelve a cobrar | Regresión y jornada; impresora física pendiente |

No se midieron tiempos, porcentajes de productividad ni contraste. La generación de eventos y las comprobaciones del foco no sustituyen una sesión de uso con teclado físico.

## Resultados

- Suite completa con jornada habilitada: **105 pruebas, 104 satisfactorias y una fotografía opcional omitida; cero fallos y errores**.
- Comprobación final adicional de seis recorridos: seis satisfactorios. Incluye capturas con el estilo real, cantidad de devolución visible y cierre de ayuda al terminar la venta.
- Jornada: 20 ventas y tres devoluciones; bruto 255.000 Gs, reembolsos 12.000 Gs y neto 243.000 Gs. Pagos, vuelto y existencias conciliados.
- Datos aislados en target/final-data y target/capture-data de la compilación bajo LOCALAPPDATA/demo/build-workspace/team-usability-20261128-160335.
- Capturas inspeccionadas: búsqueda restaurada, motivo demasiado largo, devolución parcial editable y borrador de categoría recuperado. Las capturas finales usan la hoja de estilos real; las primeras capturas sin CSS no se usan como validación estética.

Evidencia copiada a `gestor/target/team-usability-review/`: cuatro PNG, resultado y CSV de conciliación/ventas. JAR preparado en `gestor/target/gestor-1.0.2.jar`; se verá tras cerrar normalmente y volver a iniciar. No se reemplazaron recursos de una JVM abierta.

## Pendientes priorizados y siguiente etapa

1. **Importes y nombres en tablas (media, confirmado en captura y código).** En Historial, styles.css contiene una regla tardía `.history-list-panel` de mínimo 260 que contradice el ancho de FXML y la regla anterior de 330. El redimensionamiento restringido conserva Ticket/Fecha y puede comprimir Total/Neto hasta truncarlos. No está corregido. Unificar anchos y mínimos monetarios con desplazamiento de respaldo, comprobando 1180 × 720 y 900 × 560 sin perjudicar el panel de devolución. Revisar también nombres e importes del carrito y catálogo. No basta comprobar cellData ni agregar tooltips.
2. **Edición de devolución antes de Agregar (media, confirmado por código).** hasPendingWork no incluye cantidad editada o casilla marcada sin agregar. Distinguir cambios del usuario frente al máximo precargado y conservarlos o confirmar descarte al cambiar producto/ticket; no pedir confirmación solo por seleccionar una fila.
3. **Foco de errores en Historial (media).** Motivo, medio y cantidad inválidos requieren enfocar/revelar el campo correcto. Reutilizar ScrollFocus con validación específica, sin mover foco al navegar filas ni ocultar la única explicación del error.
4. **Catálogo vacío (baja).** Diferenciar catálogo sin productos y búsqueda sin coincidencias usando el mismo lugar de estado, sin duplicar Nuevo producto.
5. **Validación manual.** Teclado del cajero, escala habitual de Windows, ticket largo e impresora física. No comprobados en esta ronda.

Plan recomendado: siguiente ronda concentrada en tablas e importes, después protección de la edición todavía no agregada. Conservar la jerarquía y la ayuda bajo demanda; no añadir otro conjunto de instrucciones persistentes.

## Archivos cambiados en esta ronda

- `gestor/src/main/java/pos/controller/NewSaleController.java`
- `gestor/src/main/java/pos/controller/SaleHistoryController.java`
- `gestor/src/main/java/pos/controller/StockController.java`
- `gestor/src/main/java/pos/controller/ProductFormController.java`
- `gestor/src/main/java/pos/controller/CategoryController.java`
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- Este informe, contexto e historial del proyecto y enlace en README.

Reproducción: Java 25, Maven y APPDATA apuntando a una carpeta nueva dentro del target de una compilación aislada; ejecutar `mvn -Dpos.shiftSimulation=true verify`. Restaurar APPDATA al terminar. Nunca probar la jornada con la base del negocio; la simulación exige una ruta dentro de target.
