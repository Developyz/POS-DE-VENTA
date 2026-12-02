# Atajos de Nueva venta — 28/11/2026

Aplicados los prompts 60, 70 y 80 y la guía javafx-reviewer. Alcance: componente de ayuda de teclado en Nueva venta; no auditoría completa de todos los módulos.

## Hallazgo confirmado y solución

Prioridad media. La captura del usuario y el FXML mostraban una sola Label con múltiples líneas, comprimida por el layout hasta mostrar puntos suspensivos. La ayuda no permitía aprender el flujo y ocupaba espacio sin comunicarlo.

Se reemplazó por siete filas alineadas de tecla y acción: buscar, elegir, agregar, ir al cobro, revisar/confirmar, corregir y editar carrito. Cada texto admite su altura necesaria. La ayuda permanece cerrada inicialmente; Atajos cambia a Ocultar atajos al abrirla. No se agregaron combinaciones de teclas ni se alteraron reglas de dinero o stock.

La primera composición expandida comprimía la tabla en 900 × 560; se detectó al inspeccionar su captura y se corrigió antes de entregar. La ayuda ahora ocupa temporalmente el espacio de la lista. Ocultarla devuelve la lista conservando sus datos y selección. Cantidad, producto seleccionado, carrito, cobro y total conservan su lugar. No abre otra ventana.

## Matriz de acciones

| Acción | Disponibilidad y resultado | Evidencia |
| --- | --- | --- |
| Atajos | Abre ayuda, sustituye lista; no escribe datos | Prueba y captura |
| Ocultar atajos | Cierra ayuda, restaura lista | Prueba |
| Enter / F4 / Esc | Conservan el recorrido existente y sus bloqueos | Regresión JavaFX |
| Revisar / confirmar | Sin cambios financieros | Regresión previa completa y JavaFX final |

## Verificación

Suite completa tras convertir la etiqueta a filas: 100 pruebas, 98 satisfactorias y dos opcionales omitidas, sin errores. Tras el ajuste final para sustituir la lista: suite JavaFX de 39 pruebas, 38 satisfactorias y simulación de jornada opcional omitida. La prueba existente también verifica apertura/cierre, ausencia de ventanas nuevas y altura del texto a 900 × 560. Capturas inspeccionadas a 1180 × 720 y 900 × 560. No se midió contraste ni rapidez de un cajero.

Archivos: `new-sale.fxml`, `NewSaleController.java`, `styles.css`, `FxmlLoadingTest.java`. Evidencia: `gestor/target/ui-review/sale-shortcuts-expanded.png` y `sale-shortcuts-compact.png`.

Compilación y pruebas con SQLite aislada. JAR actualizado en gestor/target; la instancia abierta no fue cerrada ni reemplazada en ejecución. El cambio se verá al cerrar normalmente y volver a iniciar.

## Próximos pasos según los prompts

1. Nombres e información de tablas (60/80): en la captura se recortan nombres y a tamaño compacto también algunos importes. El producto seleccionado ya dispone de nombre completo; revisar el carrito para identificar claramente lo que se cobra sin depender de un tooltip. Comprobar nombres largos, categoría, stock e importes grandes.
2. Cobro compacto (60/70): el resumen permanece visible pero el formulario usa desplazamiento. Validar con teclado físico que F4 y los errores revelan el campo correcto sin búsqueda visual; no inferir comodidad solo de la prueba automatizada.
3. Estados y mensajes (80): evaluar duración de Venta guardada al comenzar el siguiente cliente, sin ocultar errores o advertencias vigentes. Es una propuesta, no un fallo confirmado de persistencia.
4. Consistencia (60): aplicar la misma evaluación de jerarquía, selección, ayuda opcional y estados a Historial, Stock y revisión de tickets con datos cargados. No asumir que están libres de problemas por haber pasado la prueba de venta.

Priorizar identificación de productos y legibilidad de importes antes de nuevos botones o más atajos. Quedan validación con cajero, teclado físico y escala habitual de Windows.
