# Diseño de avisos con las guías JavaFX consolidadas

Fecha: 2026-12-02. Alcance: aviso compartido de salida con cambios pendientes y acabado CSS de los avisos existentes. Guías aplicadas: diseñador local, criterios compartidos consolidados por curandero, prompts60/80 y habilidades de estilos, layouts y pruebas JavaFX.

El aviso de descarte ahora presenta «¿Descartar los cambios?», icono de advertencia Ikonli en una insignia discreta, consecuencia contextual breve y acciones «Descartar cambios»/«Seguir editando». Se retiraron preguntas duplicadas en los mensajes de categoría, producto, ticket, devolución y stock; se conservaron las consecuencias de cambiar de búsqueda y los productos ya agregados. La barra nativa de ventana se mantiene.

La opción predeterminada y el foco inicial son Seguir editando. Enter sobre esa opción vuelve a la tarea; Esc cancela; el descarte requiere seleccionar su acción. Este ajuste de seguridad se realiza explícitamente en Confirmations.discard, no como efecto del CSS ni alterando ButtonType. Las confirmaciones ordinarias y el flujo de dos Enter de stock conservan su implementación.

CSS: encabezados blancos, espaciado revisado, borde fino y estilo acotado del nuevo icono. No se agregaron bibliotecas ni se cambió persistencia. AppDialogs conserva contenido personalizado y acciones.

Verificación final: cuatro pruebas específicas correctas, sin omitidas: descarte con Enter/Esc/acción explícita, estilo compartido, stock con dos Enter y validaciones/cancelación. Capturas inspeccionadas de descarte y contenido estructurado. En el proceso se corrigieron problemas del nuevo test (limpieza tras cierre y pulsación/liberación sobre el mismo botón); la última ejecución pasó sin esas excepciones. Una ejecución más amplia anterior tuvo 60 casos, uno omitido por configuración; no se presenta como validación completa final.

JAR actualizado generado en carpeta de compilación aislada y copiado a gestor/target/gestor-1.0.3.jar. Capturas y resultado final en gestor/target/dialog-design-review. No se cerró ni reemplazó la instancia del usuario. El MSI y la release 1.0.3 publicados anteriormente no se regeneraron ni se subieron estos cambios.

Pendientes: revisión con usuario y escalados de pantalla adicionales. Esta entrega no rediseña todas las pantallas ni demuestra cumplimiento de contraste medido.