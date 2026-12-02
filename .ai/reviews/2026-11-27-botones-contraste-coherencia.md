# Botones: contraste, jerarquía y revisión reutilizable — 27/11/2026

## Cambios aplicados

- Botones principales con azul sólido y borde definido; accesos de flujo con fondo azul claro, borde e iconos; secundarios con fondo blanco, texto firme y contorno visible.
- Estados hover y presionado diferenciados. Deshabilitados con fondo gris, texto legible e iconos coherentes, sin imitar acciones disponibles ni desaparecer por opacidad.
- Productos destaca Leer foto de ticket e Importar Excel con iconos. Editar conserva un peso secundario respecto de Nuevo producto.
- El lector destaca Agregar producto manual. Zoom usa iconos reales con nombre accesible y tooltip; se habilita al disponer de imagen y se bloquea durante procesamiento.
- Se amplió el prompt 60 para revisar intención, condición de habilitación, todos los estados, explicación de bloqueos, respuesta, seguridad, teclado y tamaño. Los prompts 10 y 40 remiten a esa lista para que el criterio también se aplique al crear y revisar pantallas.

## Verificación

Maven offline, selección FxmlLoadingTest e IconLiteralTest: 16 pruebas satisfactorias, ninguna fallida ni omitida. Incluye carga de vistas, navegación integrada, estados y acciones en tamaños compactos. Datos aislados en `gestor/target/button-review-data`.

Se inspeccionaron las capturas actualizadas de Productos y del lector integrado en `gestor/target/ui-review/`. Se verificó visualmente la diferencia entre acciones disponibles y deshabilitadas. No se midieron relaciones numéricas de contraste ni se declara conformidad completa de accesibilidad. No se repitió la suite de negocio por este cambio principalmente visual.

## Archivos

- `gestor/src/main/resources/pos/styles.css`
- `gestor/src/main/resources/pos/products.fxml`
- `gestor/src/main/resources/pos/receipt-import.fxml`
- `gestor/src/main/java/pos/controller/ReceiptImportController.java`
- `.ai/prompts/60-auditoria-usabilidad-interaccion.md`
- `.ai/prompts/10-create-screen-from-reference.md`
- `.ai/prompts/40-refactor-and-review.md`
- `.ai/PROJECT_CONTEXT.md`, `.ai/DEVELOPMENT_HISTORY.md` y este registro.

El cambio visual es compartido por los botones que utilizan estas clases en los demás módulos. Una instancia ya abierta requiere reinicio para cargar los estilos y controles actualizados. El nuevo criterio de auditoría no es una garantía de cero errores: obliga a indicar evidencia y estados pendientes.
