# Ticket: selección explícita y pantalla de procesamiento — 27/11/2026

## Problemas y evidencia

El usuario pidió que los datos aparecieran solo al seleccionar productos y mostró una lectura en curso que seguía presentando la bienvenida.

Se reprodujo además un fallo concreto con `checkingReceiptRowOpensItsOwnEditor`: se abrió la primera fila y se accionó la casilla de la segunda. La inclusión cambió, pero el editor siguió asociado a la primera fila. La prueba falló antes de la corrección por identidad de fila incorrecta y pasa con el nuevo manejador del control real. Esto confirma un fallo de interacción; no se atribuyen a esa causa otros síntomas no reproducidos.

## Cambios

- La lectura y reinterpretación dejan las filas sin selección activa y el editor cerrado. Se muestra una indicación para elegir un producto.
- El clic de una casilla abre los datos de la misma fila. Elegir una fila para editar y marcarla para guardar siguen siendo estados diferentes: abrir no marca automáticamente para guardar.
- Añadir una fila manual la abre porque esa es la acción solicitada. Quitar una fila limpia la selección y el editor; no abre otra de forma implícita.
- Plano central de procesamiento en lugar de bienvenida, lista y formulario durante la operación. Se identifica Cargando imagen, Leyendo la selección, Interpretando el texto o Guardando productos según corresponda.
- El plano muestra el contexto/nombre del archivo e indicador indeterminado. La lectura ofrece Cancelar; el guardado no permite cancelación a medias. Cancelando lectura se mantiene hasta que el trabajador sale.
- Cancelación y fallo restauran la revisión anterior. No se modifica la foto/ruta anterior hasta completar con éxito el reemplazo.

## Matriz de estados

| Estado | Vista y acciones | Editor |
|---|---|---|
| Inicio | Elegir foto o agregar manualmente | Oculto |
| Lectura | Procesamiento y Cancelar lectura | Oculto; borrador anterior conservado |
| Resultado sin elección | Listado y explicación para elegir | Oculto, con indicación contextual |
| Fila elegida o casilla accionada | Listado y datos del mismo producto | Visible |
| Fila manual creada | Nueva fila preparada para editar | Visible para esa fila |
| Fila quitada | Listado restante y selección limpia | Oculto hasta nueva elección |
| Guardado | Procesamiento protegido | Oculto; sin interrupción de escritura |
| Cancelación/fallo de lectura | Revisión anterior y mensaje de resultado | Se restaura si había una fila elegida |

## Verificación

Maven offline verify: BUILD SUCCESS. 67 pruebas encontradas: 66 satisfactorias, ninguna fallida y una opcional de foto real omitida. Base aislada en `gestor/target/receipt-selection-final-data`.

- Regresión con la casilla real de la segunda fila: corrige la identidad del producto mostrado.
- Resultado de lectura sin selección ni editor automático; edición posterior mediante selección explícita.
- Limpieza del editor al quitar una fila y conservación de precios al elegir las restantes.
- Visibilidad excluyente entre plano de carga, bienvenida y resultados.
- Título Cargando imagen y nombre del archivo de la nueva solicitud, sin cambiar los metadatos previos al fallar.
- Regresiones de cancelación, escritura protegida, validación por fila y cambios de pestaña conservadas.

Se inspeccionó `gestor/target/ui-review/receipt-loading-image.png`. La captura proviene de una prueba de reemplazo fallido con un nombre ficticio; no es una nueva evaluación de OCR real. No se modificaron servicios de reconocimiento ni se declara una mejora nueva de precisión.

## Archivos modificados

- `gestor/src/main/java/pos/controller/ReceiptImportController.java`
- `gestor/src/main/resources/pos/receipt-import.fxml`
- `gestor/src/main/resources/pos/styles.css`
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `.ai/prompts/60-auditoria-usabilidad-interaccion.md`
- `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`
- Este registro, creado en `.ai/reviews/2026-11-27-ticket-seleccion-y-carga.md`.

El código y el JAR están actualizados. La instancia abierta debe reiniciarse para cargar los cambios; no se forzó su cierre ni se alteraron datos del negocio.
