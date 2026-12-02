# Lector de tickets: distribución por tareas y formulario lateral — 27/11/2026

## Problema observado

La captura del usuario mostraba una tabla encima de un formulario comprimido, una foto vacía ocupando una columna y varias herramientas sin contexto. Los botones eran visibles, pero la edición seguía siendo incómoda. Se aplicó el prompt 60 al estado con una fila manual seleccionada, además del estado inicial.

## Cambios

- Estado inicial con una bienvenida y dos opciones claras: elegir foto o agregar manualmente. No se presenta una tabla vacía junto a un formulario deshabilitado.
- Productos en una lista a la izquierda y formulario a la derecha, ambos aprovechando la altura disponible. Los cuatro campos se muestran en una columna; la inclusión queda en la cabecera del formulario y Guardar permanece fuera del scroll.
- La fila nueva muestra Producto sin nombre hasta que se escriba uno. La revisión usa estados breves: Completar, Ya existe, Repetido o Listo. Las explicaciones completas permanecen en el editor y en la ayuda de la celda.
- Foto, recorte, giro, zoom y texto avanzado en la pestaña Foto y herramientas. Esa pestaña aparece cuando hay foto. Cambiar entre pestañas no reemplaza filas ni correcciones.
- Alta manual sin referencias ni columnas de compra inexistentes. Cuando se revisa un ticket, los costos siguen siendo referencia de compra; no se convierten en precio de venta.
- En listas estrechas se priorizan nombre, costo unitario y revisión. Cantidad y total siguen accesibles en el panel del producto; en listas más anchas también aparecen en columnas.
- Herramientas deshabilitadas durante procesamiento, incluidos accesos manuales de la pestaña de foto. Se conservan validación, cancelación, transacción de guardado y protección de cambios al salir.
- El prompt 60 exige evaluar el área útil del formulario con datos, paneles comprimidos, scrolls competidores y separación por tarea. Guardar visible por sí solo no demuestra usabilidad.

## Matriz de acciones

| Acción | Condición | Jerarquía y resultado | Evidencia |
|---|---|---|---|
| Elegir foto inicial | Sin trabajo y sin operación activa | Principal; inicia lectura sin guardar | FXML/código y captura inicial |
| Agregar producto manual | Operación inactiva | Alternativa; abre una fila y su editor lateral | Prueba con fila manual |
| Añadir/Quitar fila | Sin operación; quitar requiere fila activa | Acciones locales del listado; conservan las otras filas | Suite de interacción |
| Incluir al guardar | Producto activo en el editor, sin operación | Misma selección que la casilla del listado | Pruebas de bindings y captura con datos |
| Guardar seleccionados | Selección válida y sin operación activa | Principal; escritura protegida y retorno al catálogo | Suite de validación/guardado |
| Foto y herramientas | Hay imagen cargada | Cambia de vista sin cambiar el borrador | Prueba de ida y vuelta entre pestañas |
| Leer selección | Foto y región válida, sin operación | Relee una región tras proteger correcciones | Código y regresiones conservadas; nuevo recorte real pendiente |
| Cancelar lectura | Lectura cancelable en curso | Conserva la revisión anterior y espera salida del trabajador | Regresiones de cancelación |
| Volver al catálogo/Esc | Operación terminada | Protege correcciones antes de descartar | Pruebas de salida y tamaño compacto con borrador |

No se declara que todos los estados hayan sido probados físicamente con ratón y teclado. Las pruebas de recorte y reconocimiento con nuevos tickets reales siguen pendientes.

## Verificación

Maven offline verify: BUILD SUCCESS. 66 pruebas encontradas, 65 satisfactorias, ninguna fallida y una opcional de foto real omitida. Datos aislados en `gestor/target/receipt-layout-final-data`.

Se añadieron pruebas para bienvenida y alta manual, formulario lateral con más de 300 px de altura en el tamaño habitual, fila sin nombre, referencias de compra ocultas en alta manual, etiqueta de inclusión dentro del formulario y conservación de correcciones entre foto y revisión. La prueba compacta ahora crea una fila, en lugar de limitarse al estado vacío, y responde a la confirmación real de descarte durante la limpieza de la prueba.

Se inspeccionaron `gestor/target/ui-review/receipt-organized-start.png` y `receipt-organized-manual.png`. La captura manual usa datos de prueba. Las acciones se comprobaron también a 1180×720, 1024×640 y 900×560. En tamaños reducidos el formulario conserva desplazamiento propio; no se declara que todos sus campos estén simultáneamente visibles ni se sustituye la prueba de escalado real de Windows.

## Archivos modificados

- `gestor/src/main/resources/pos/receipt-import.fxml`
- `gestor/src/main/resources/pos/styles.css`
- `gestor/src/main/java/pos/controller/ReceiptImportController.java`
- `gestor/src/test/java/pos/FxmlLoadingTest.java`
- `.ai/prompts/60-auditoria-usabilidad-interaccion.md`
- `.ai/PROJECT_CONTEXT.md` y `.ai/DEVELOPMENT_HISTORY.md`
- Este registro, creado en `.ai/reviews/2026-11-27-lector-formulario-lateral.md`.

El código y el JAR están actualizados. La instancia abierta requiere reinicio; no se cerró por la fuerza ni se modificaron datos reales. No se cambió el motor OCR ni se afirma mayor precisión del reconocimiento por este rediseño.