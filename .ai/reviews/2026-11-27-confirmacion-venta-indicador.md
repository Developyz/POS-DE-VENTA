# Confirmación de venta e indicador de lectura — 2026-11-27

Se corrigió el recorte vertical del botón de confirmar venta: altura estable de 52 px, texto «Confirmar venta», icono centrado y descripción accesible. El total conserva su altura preferida y ambos permanecen fuera del área desplazable del carrito y cobro.

Se eliminó el indicador redundante de la barra superior del espacio de productos. La lectura conserva su indicador central y el bloqueo de salida durante el procesamiento; la ayuda de Escape se oculta mientras volver está bloqueado. Los errores al volver siguen disponibles en la barra.

## Archivos modificados

- gestor/src/main/resources/pos/new-sale.fxml
- gestor/src/main/resources/pos/styles.css
- gestor/src/main/resources/pos/product-workspace.fxml
- gestor/src/main/java/pos/controller/ProductWorkspaceController.java
- gestor/src/test/java/pos/FxmlLoadingTest.java
- .ai/PROJECT_CONTEXT.md
- .ai/DEVELOPMENT_HISTORY.md
- Este informe.

## Verificación

20 pruebas satisfactorias: FxmlLoadingTest (19) e IconLiteralTest (1), con APPDATA aislado en target/confirmation-test-appdata. Se probó el botón con carrito poblado, cobro simple y dividido a 1180×720, 1024×640 y 900×560; altura, espacio para el texto y posición dentro de la ventana. Se verificó la ausencia del indicador superior y la protección de navegación durante la lectura.

Captura renderizada e inspeccionada: gestor/target/ui-review/new-sale-confirmation.png. Estas comprobaciones no sustituyen una revisión de escalado real de Windows. No se registraron ventas en la base del negocio.