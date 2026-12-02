# POS 1.0.3

- Gestión de productos, stock básico y devoluciones con conservación de borradores.
- Carga manual, Excel y lectura local de tickets del proveedor con revisión humana; costo unitario y total separados del precio de venta.
- Cobro y movimientos de stock con revisión y confirmación por dos Enter separados; protección de repetición y reintentos.
- Menú contextual de productos y orden fijo en las 52 columnas de las 11 tablas.
- Respaldos consistentes y restauración al reiniciar con copia previa.
- Avisos visuales compartidos, botones claros y énfasis explícito en decisiones destructivas.
- Distribución Windows x64 con runtime Java 25 incluido.

El negocio y sus datos permanecen en la carpeta de usuario APPDATA/demo. La base de datos, fotos privadas, compilaciones e instaladores no forman parte del código versionado.

La lectura OCR requiere revisión humana y las bibliotecas nativas requieren un runtime Microsoft Visual C++ x64 compatible. Siguen pendientes la prueba de impresora física y la validación en una computadora limpia; los tickets son internos, no facturas fiscales.
Verificación: 134 pruebas correctas, sin fallos ni omitidas; extracción administrativa del MSI y runtime incluido comprobados con Excel, SQLite/Flyway, formato es-PY y OCR local.
