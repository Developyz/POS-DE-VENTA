# Consolidación de guías JavaFX por curandero

Fecha: 2026-12-02. Usuario autorizó consolidar las guías JavaFX. Trabajo limitado a documentación local; las habilidades globales y administradas permanecen intactas.

Fuentes de entrada conservadas: javafx-ui-designer.md (implementación) y javafx-reviewer.md (auditoría sin modificaciones). Los criterios compartidos de composición, reutilización, CSS, iconos, formularios, tablas, avisos, estados y comprobación pasan a skills/references/javafx-ui-criteria.md. El prompt80 sigue siendo canónico para claridad y el 70 para ventas/teclado; ambos se enlazan sin copiar sus casos completos.

La revisión técnica mantiene arquitectura, persistencia, empaquetado, calidad y rendimiento. Se conservaron distinciones de selección/casilla/editor, ButtonType, owner/modalidad, Cancelar/Esc, liberación de tecla, contraste medido y herramientas exclusivas de desarrollo. La entrada de implementación conserva análisis de referencias, elección del patrón de pantalla y entrega del cambio. No se fusionaron especialidades externas que resuelven tareas distintas.

Respaldo previo: C:/Users/danil/AppData/Local/demo/guide-backups/curandero-20261202-211943-834. Incluye los dos originales; para revertir, restaurarlos y retirar la referencia nueva tras comprobar consumidores.

Validación: 24 enlaces relativos revisados por curandero y comprobados de nuevo por el agente principal; git diff --check. Los nombres y rutas de entrada no cambian. Casos de enrutado: referencia visual -> diseñador; auditoría sin cambios -> revisor; cobro -> prompt70; datos/distribución -> sus guías especializadas. No se declararon habilidades inútiles por falta de uso conocido.