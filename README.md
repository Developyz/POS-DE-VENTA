# POS de venta

Aplicacion de escritorio JavaFX para gestionar productos, categorias, ventas,
devoluciones e historial en una tienda. La primera plataforma objetivo es
Windows y los datos se almacenan localmente.

**Version actual:** 1.0.2; **Titulo visible actual:** `demo - POS`
**Estado:** primera version empaquetada; el inicio del MSI 1.0.2 se verifico
con la pantalla principal y la base de datos conectada.

## Funcionalidades

- Gestion de productos y categorias.
- Registro de ventas con distintos medios de pago.
- Busqueda de productos en segundo plano mientras se prepara una venta.
- Historial de ventas, devoluciones parciales y vista previa del ticket.
- Persistencia local SQLite con migraciones Flyway.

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

# Para iniciar la aplicacion contra los datos del usuario:
mvn javafx:run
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
separado. La distribucion actual se llama `demo-1.0.2.msi`.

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

Los controladores de pantalla estan actualmente en el paquete `pos`, no en
`pos.controller`. Esa carpeta contiene `AppController`, que hoy no esta
referenciado por FXML ni por otras clases. La discrepancia esta documentada
para una posible limpieza futura; no impide ejecutar el sistema.

## Datos locales

En Windows, la base de datos se guarda en:

```text
%APPDATA%\demo\pos_tienda.db
```

No se deben versionar bases de datos reales, archivos de usuario, instaladores
ni contenido de `target/`. El `.gitignore` del proyecto excluye esos artefactos.

## Documentacion de trabajo

- [Contexto funcional y tecnico](.ai/PROJECT_CONTEXT.md)
- [Reglas para agentes](.ai/AGENTS.md)
- [Historial de desarrollo y tareas pendientes](.ai/DEVELOPMENT_HISTORY.md)
- [Cambios por version](CHANGELOG.md)
