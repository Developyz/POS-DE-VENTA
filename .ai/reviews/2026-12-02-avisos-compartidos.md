# Avisos del sistema: revisión con cuatro subagentes

Fecha: 2026-12-02

Diseño UX/UI definió una presentación compartida; ventas revisó cobro y stock; catálogo revisó categorías, productos y lectura del proveedor; historial revisó reembolsos y recuperación.

Se añadió AppDialogs y dialogs.css. Los avisos tienen cuerpo legible, contenido envuelto, acciones con altura uniforme y foco visible. Las decisiones destructivas reciben énfasis rojo y nombres de acción explícitos. Se conservaron los propietarios de ventanas, resultados, botones predeterminados, cancelación y confirmación con Enter. Los mensajes ordinarios permanecen dentro de la pantalla.

Verificación específica: cinco pruebas correctas de estilo compartido, stock con dos Enter, cancelación, reintentos y recuperación. Capturas de confirmación, error, advertencia, información y acción destructiva revisadas. La comprobación completa forma parte del empaquetado 1.0.3.