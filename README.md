# POS de venta

Aplicacion de escritorio JavaFX para gestionar productos, categorias, ventas,
devoluciones e historial en una tienda. La primera plataforma objetivo es
Windows y los datos se almacenan localmente.

**Version actual:** 1.0.4; **Titulo visible actual:** `demo - POS`
**Estado:** MSI 1.0.4 generado; 135 pruebas correctas. Runtime incluido verificado con Excel, SQLite y OCR local.

## Funcionalidades

- Gestion de productos y categorias.
- Stock por unidades o gramos: conteo inicial, entradas, ajustes y movimientos.
- Advertencia por existencias insuficientes, permitiendo continuar la venta.
- Registro de ventas con distintos medios de pago.
- Busqueda de productos en segundo plano mientras se prepara una venta.
- Historial de ventas, devoluciones parciales y vista previa del ticket.
- Persistencia local SQLite con migraciones Flyway.
- PIN de encargado opcional para reembolsos, cambios de precio, stock y restauración.
- Respaldo automático diario y registro de errores en archivo.

El alcance funcional y las decisiones pendientes estan en
[.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md). El historial de trabajo y
los siguientes pasos conocidos estan en
[.ai/DEVELOPMENT_HISTORY.md](.ai/DEVELOPMENT_HISTORY.md).

## Requisitos de desarrollo

- JDK 25.
- Maven.
- Para generar el MSI de Windows: `jpackage` del JDK y WiX Toolset compatible.

Desde la carpeta `gestor`, ejecuta las pruebas con una carpeta de datos
temporal para no tocar la base de datos real:

```powershell
$previousAppData = $env:APPDATA
try {
    $env:APPDATA = Join-Path $PWD "target\test-data"
    mvn clean verify
} finally {
    $env:APPDATA = $previousAppData
}

# Para iniciar una revisión estable contra los datos del usuario, cierra antes el POS.
# Con el JAR generado y target/receipt-runtime-lib preparado:
.\scripts\start-preview.ps1
```

La suite de pruebas usa JUnit y debe ejecutarse antes de empaquetar.

## Empaquetado de Windows

Desde `gestor`, con `JAVA_HOME` apuntando al JDK 25 y Maven disponible:

```powershell
.\scripts\package-windows.ps1 -PackageType msi
```

El script compila, prueba con un `APPDATA` temporal, prepara un runtime
recortado con `jlink` y genera el MSI con `jpackage`. El artefacto se escribe en
`gestor/target/installer/`.

El MSI incluye su runtime Java; no requiere que el usuario instale Java por
separado. La distribucion actual se llama `demo-1.0.4.msi`.

## Arquitectura actual

```text
gestor/src/main/
├── java/pos/
│   ├── model/
│   ├── repository/
│   ├── service/
│   ├── database/
│   └── *Controller.java
└── resources/
    ├── pos/*.fxml
    ├── pos/styles.css
    └── db/migration/
```

Las vistas JavaFX estan en FXML bajo `src/main/resources/pos/`. El flujo de
datos previsto es:

```text
Vista (FXML) -> Controlador -> Servicio -> Repositorio -> SQLite
```

Los controladores de pantalla estan en `pos.controller`. La clase de
arranque `App` y `Launcher` permanecen en `pos`; las vistas FXML referencian
los controladores por su nuevo paquete.

## Datos locales

En Windows, la base de datos se guarda en:

```text
%APPDATA%\demo\pos_tienda.db
```

En la misma carpeta:

- `logs\pos-0.log` a `pos-4.log`: registro de errores con rotación (1 MB por archivo).
- `backups\automaticos\pos-auto-AAAA-MM-DD.db`: copia automática al abrir el POS,
  una por día; se conservan las últimas 14. Están en el mismo disco, así que
  conviene copiar alguna a un pendrive o a la nube de vez en cuando.

No se deben versionar bases de datos reales, archivos de usuario, instaladores
ni contenido de `target/`. El `.gitignore` del proyecto excluye esos artefactos.

## Documentacion de trabajo

- [Contexto funcional y tecnico](.ai/PROJECT_CONTEXT.md)
- [Reglas para agentes](.ai/AGENTS.md)
- [Historial de desarrollo y tareas pendientes](.ai/DEVELOPMENT_HISTORY.md)
- [Cambios por version](CHANGELOG.md)


## Carga de productos desde Excel

Se mantiene la carga manual. Para cargar varios productos: Productos > Importar
Excel > Guardar plantilla. Completa la hoja Productos con Nombre, Categoria,
Modalidad y Precio. Usa Unidad o Peso; para Peso, el precio es por kilogramo.
Los precios son importes de venta en guaranies enteros, sin simbolos ni
separadores. La hoja Ayuda incluye instrucciones y las categorias disponibles.

Luego selecciona Elegir Excel, revisa las filas y confirma la importacion.
Se admiten .xlsx y .xls, hasta 5000 productos y 10 MB. Las categorias deben
existir y estar activas. No se admiten formulas ni productos repetidos por
nombre, categoria y modalidad (incluidos inactivos). Si hay errores, corrige
el archivo y vuelve a cargarlo. Ningun producto se guarda hasta confirmar
un lote valido. El proceso crea productos nuevos; no cambia precios existentes.

La plantilla se puede completar con la lista propia de la tienda. No requiere
un Excel del proveedor ni debe confundirse precio de compra con precio de venta.


## Leer productos desde una foto de ticket (sin Internet)

Productos > Leer foto de ticket > Elegir foto. Se admiten JPG y PNG, hasta
20 MB y 20 megapixeles. El motor Tesseract y el modelo espanol estan incluidos;
no se envian fotos a servicios externos ni se descarga un modelo al leer.
En Windows x64 se requiere el runtime Microsoft Visual C++ compatible con
las bibliotecas nativas de Tess4J. La falta del runtime se informa en pantalla.

Revisa la foto con Acercar/Alejar. Puedes girarla 90 grados y releerla.
Detectar papel sugiere un recorte de zonas claras. La imagen se amplifica
si es pequena y se corrigen inclinaciones leves. El detector puede fallar: usa
Foto completa para recuperar la imagen. Arrastra sobre la foto para rodear
solo la tabla de productos y pulsa Leer solo el area seleccionada. El recorte
usa la imagen mostrada. Si ya editaste filas, se pide confirmar antes de
reemplazarlas al releer. Los controles quedan fijos al desplazar la foto.
Si el resultado sigue siendo pobre, toma una foto mas nitida, con el papel
plano y sin pantallas o texto de fondo. No se corrige la curvatura del papel.

La tabla muestra nombre, cantidad, precio unitario de compra y total detectados.
Se comprueba cantidad x precio contra total. Un importe coherente no garantiza
que todo el texto sea correcto. Las cifras ambiguas se senalan para revisar.

Selecciona una fila y usa el formulario debajo para corregir el nombre, elegir
categoria y modalidad y escribir tu precio de venta. Los campos se conservan
al cambiar de fila; no es necesario hacer doble clic ni confirmar cada celda.
Marca Incluir al guardar en las filas listas. Guardar seleccionados muestra
el numero de productos y se habilita cuando todas las filas marcadas tienen
datos completos. Agregar producto manual abre una fila vacia sin heredar
precios ni categorias. Quitar fila solo retira esa propuesta de la revision.

El texto reconocido se puede corregir y reinterpretar. Si editaste productos,
se pide confirmacion antes de reemplazar esas filas. La linea original queda
disponible para contrastar importes. No se copia el costo al precio de venta.
Si una fila seleccionada falla al guardar, no se guarda el lote.

Esta herramienta no registra compras, existencias ni costos contables.
No guarda un archivo historico de la foto. No se actualizan productos
existentes y la lectura requiere revision humana. Modelo y licencia:
gestor/src/main/resources/ocr/NOTICE.txt.


## Stock básico

En Productos, la columna Disponible muestra unidades, gramos o «Sin registrar».
Selecciona un producto y pulsa Gestionar stock para registrar su conteo inicial,
una entrada de mercadería o un ajuste con motivo. El conteo físico reemplaza el
saldo; las entradas se suman y las pérdidas se restan. Al crear un producto puedes
indicar su stock inicial o dejarlo vacío. Los productos de Excel y fotos requieren
un conteo físico posterior; no se infiere stock actual desde comprobantes antiguos.

Las ventas descuentan existencias solo al guardarse. Ante faltantes, el carrito
avisa y solicita confirmar Vender de todos modos; el saldo puede quedar negativo.
En Historial, marca por cada línea si la devolución está apta para volver al stock
antes de agregarla. Sin conteo registrado, una devolución no inventa el saldo.
Las operaciones conservan un historial de movimientos consultable en Gestionar stock.

Para revisar durante el desarrollo usa scripts/start-preview.ps1 con el JAR ya
compilado y las dependencias preparadas. Copia una versión estable fuera de target;
compilar después no modifica sus pantallas. No recompiles sobre una sesión iniciada
desde target/classes o javafx:run: podría mezclar clases antiguas y FXML nuevos.
El lanzador no fuerza cierres y conserva una copia de la base antes de iniciar.


## Cobro rápido con teclado

Completa el pago y pulsa Enter para revisar el cobro. Suelta la tecla y pulsa
Enter otra vez para guardar; Esc vuelve a corregir sin perder el carrito.
Con efectivo insuficiente o pago dividido incompleto no se permite avanzar.
Modificar importes o productos anula la revisión previa. Mantener Enter presionado
no confirma dos veces. El botón Revisar cobro ofrece el mismo flujo con el mouse.

Al guardar, se abre automáticamente la vista previa del ticket en la misma ventana.
Imprimir ticket abre la impresión; Nueva venta o Esc vuelve a la búsqueda para
el siguiente cliente, sin imprimir. Último ticket permite recuperar el comprobante. Si falta
stock, la revisión lo advierte y Confirmar con faltante permite continuar con saldo
negativo. Si falla el guardado se conserva el carrito y debe revisarse de nuevo.


## Carga de productos por teclado

Escribe el nombre y pulsa Enter: una coincidencia pasa a cantidad; varias permiten
elegir con flechas y Enter. Ingresa unidades o gramos y Enter agrega al carrito y
vuelve a buscar. Ctrl+F vuelve a la búsqueda. F4 lleva al primer dato pendiente del
cobro; no confirma. Continúa con la revisión de dos Enter y Esc para corregir.
Las búsquedas pendientes no seleccionan resultados anteriores ni quitan el foco
del cobro. Si una búsqueda falla, Enter permite reintentar.

Para otros proyectos, consulta [.ai/prompts/70-optimizacion-ventas-teclado.md](.ai/prompts/70-optimizacion-ventas-teclado.md).


## Criterio de diseño

Los cambios visuales y de mensajes requieren leer [.ai/prompts/80-claridad-visual-y-reduccion-texto.md](.ai/prompts/80-claridad-visual-y-reduccion-texto.md), como indica AGENTS.md. Priorizar datos claros y ayudas bajo demanda, evitando párrafos e instrucciones repetidas. En Nueva venta, Atajos muestra la ayuda opcional; los importes y las advertencias de confirmación siguen visibles.


En el carrito, selecciona una línea y pulsa Enter para editarla; Esc cierra esa
edición sin aplicar cambios. Actualizar y Quitar aparecen solo con una selección.
F4 y los errores de pago revelan el campo enfocado dentro del área desplazable,
incluso con pago dividido en una ventana compacta.

## Jornada simulada

La prueba opcional de 20 ventas y tres devoluciones se habilita con
`-Dpos.shiftSimulation=true`. Ejecutarla con APPDATA dirigido a una carpeta nueva
dentro de `gestor/target`, nunca con la base del negocio. Incluye pagos divididos,
vuelto, cancelaciones, errores de guardado y conciliación de stock.
Pasos, resultados y límites en [.ai/reviews/2026-11-28-jornada-simulada.md](.ai/reviews/2026-11-28-jornada-simulada.md).

Primera revisión coordinada con agentes y pendientes de usabilidad: [.ai/reviews/2026-11-28-equipo-usabilidad.md](.ai/reviews/2026-11-28-equipo-usabilidad.md).

Diseño y revisión con cuatro especialistas: [.ai/reviews/2026-11-28-cuatro-especialistas-diseno.md](.ai/reviews/2026-11-28-cuatro-especialistas-diseno.md).


### Respaldos locales
En **Respaldos**, usa **Guardar respaldo…** para copiar los datos ya guardados a un archivo `.db` nuevo. Para recuperar una copia, elige **Elegir respaldo…**, revisa el resumen y confirma **Restaurar y cerrar**. Vuelve a abrir el POS para aplicarla. Reemplaza los datos completos; antes se conserva una copia anterior en `%APPDATA%\demo\backups`. Los formularios en memoria no forman parte del respaldo; la restauración se bloquea si hay trabajo pendiente.

### PIN de encargado
En **Respaldos > PIN de encargado** se configura un PIN de 4 a 8 números. Mientras exista, el POS lo pide antes de registrar un reembolso, cambiar el precio de un producto, guardar un movimiento de stock o restaurar un respaldo. Tras 5 intentos fallidos espera 30 segundos. Se guarda cifrado (PBKDF2) en la base; para cambiarlo o quitarlo hace falta el PIN actual. Si se olvida, cierra el POS y, con una herramienta SQLite, ejecuta `UPDATE app_config SET manager_pin_hash=NULL, manager_pin_salt=NULL;` sobre `%APPDATA%\demo\pos_tienda.db`.


### Acciones sobre un producto
Haz clic derecho sobre la fila para **Gestionar stock**, **Editar producto** o **Desactivar/Reactivar producto**. También puedes seleccionar la fila y pulsar **Mayús+F10**. La desactivación conserva su confirmación y el historial.


### Stock por teclado y tablas
En Gestionar stock, completa la operación, cantidad y motivo. **Enter** abre el resumen; suelta la tecla y pulsa **Enter** otra vez para guardar. **Esc** cancela la confirmación conservando los datos. Las tablas mantienen el orden de sus columnas y se ajustan al tamaño de la ventana.

### imagenes
<img width="1365" height="697" alt="image" src="https://github.com/user-attachments/assets/a874ab3e-8e01-4e1a-813d-870618d7ac3f" />
<img width="1148" height="632" alt="image" src="https://github.com/user-attachments/assets/e6eff64b-ca90-450a-98fd-63861dafc41e" />
<img width="1365" height="685" alt="image" src="https://github.com/user-attachments/assets/f5e4ae4d-60cf-419b-846a-87b2a3ec269e" />
<img width="1162" height="625" alt="image" src="https://github.com/user-attachments/assets/d5da55f3-961d-42bd-85f0-b5411664d11d" />
<img width="1137" height="628" alt="image" src="https://github.com/user-attachments/assets/271ad51e-9d03-4d5a-a533-f24797b5d445" />





