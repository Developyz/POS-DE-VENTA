# Carpeta .ai

Esta carpeta contiene reglas, contexto y prompts reutilizables para trabajar con Codex en proyectos JavaFX.

## Objetivo

Permitir iniciar cualquier proyecto JavaFX con una base consistente para:

* diseño de pantallas
* arquitectura
* persistencia local
* íconos
* empaquetado
* actualizaciones
* revisiones de código

## Cómo usar

Antes de pedir trabajo a Codex, indícale que lea:

1. `README.md`
2. `PROJECT_CONTEXT.md`
3. `AGENTS.md`
4. Los archivos de `skills/` que correspondan
5. Los prompts de `prompts/` según la tarea

## Configuración por proyecto

La única fuente de configuración específica del proyecto debe ser:

* `PROJECT_CONTEXT.md`

Al crear una nueva aplicación, actualiza únicamente la información de ese archivo, incluyendo:

* nombre de la aplicación
* descripción y propósito
* dominio o giro de negocio
* paquete base
* plataformas objetivo
* estilo visual deseado
* módulos principales
* entidades principales
* configuración de actualizaciones
* cualquier requisito especial del proyecto

Los demás archivos de la carpeta `.ai` deben mantenerse genéricos y reutilizables entre proyectos.

## Regla práctica

* `AGENTS.md` contiene reglas permanentes.
* `PROJECT_CONTEXT.md` contiene datos específicos del proyecto actual.
* `skills/` contiene capacidades especializadas reutilizables.
* `prompts/` contiene órdenes listas para ejecutar.

## Flujo recomendado

### 1. Arranque del proyecto

Usar `prompts/00-init-project.md`.

### 2. Pantallas

Usar `prompts/10-create-screen-from-reference.md`.

### 3. Persistencia

Usar `prompts/20-implement-crud.md`.

### 4. Empaquetado

Usar `prompts/30-package-app.md`.

### 5. Revisión y refactor

Usar `prompts/40-refactor-and-review.md`.


### 6. Usabilidad y atención rápida

Usar [60-auditoria-usabilidad-interaccion.md](prompts/60-auditoria-usabilidad-interaccion.md) para revisar coherencia y [70-optimizacion-ventas-teclado.md](prompts/70-optimizacion-ventas-teclado.md) para agilizar ventas con teclado, reducir clics y proteger el cobro. El prompt 70 es reutilizable: toma moneda, medios de pago, stock y atajos del contexto de cada proyecto.


### 7. Claridad visual obligatoria

Antes de cualquier trabajo de diseño o mensajes, leer [80-claridad-visual-y-reduccion-texto.md](prompts/80-claridad-visual-y-reduccion-texto.md). Complementa al prompt 60: evita saturación, párrafos persistentes y duplicaciones; conserva datos y advertencias necesarios. Está previsto para reutilizarlo en otros proyectos.
