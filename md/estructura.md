# Estructura del proyecto

## Directorios principales

```text
AppEquilibra/
├── Equilibra/
│   └── app/
│       └── src/main/
│           ├── java/asunfdiez/com/equilibra/
│           ├── res/
│           └── AndroidManifest.xml
├── md/
├── plantUML/
├── Presentacion/
├── Documentacion/
└── readme.md
```

## Paquetes Java

El código principal se encuentra en `Equilibra/app/src/main/java/asunfdiez/com/equilibra/`:

- `activities`: pantallas y navegación.
- `viewmodels`: estado observable y coordinación de la interfaz.
- `controllers`: reglas de negocio y operaciones relacionadas.
- `repositories`: acceso a datos locales y remotos.
- `database`: entidades Room y DAOs.
- `models`: modelos usados por las capas de aplicación y presentación.
- `adapters`: adaptadores de RecyclerView y BindingAdapters.
- `utils`: validación, fechas, preferencias, animaciones y notificaciones.
- `workers`: tareas ejecutadas por WorkManager.
- `views`: vistas personalizadas reutilizables.

## Recursos Android

Los recursos se encuentran en `Equilibra/app/src/main/res/`:

- `layout`: pantallas, componentes, diálogos y elementos de listas.
- `drawable`: iconos, fondos, formas y estados visuales.
- `anim`: animaciones XML.
- `values`: colores, dimensiones, estilos, temas, cadenas y atributos.
- `color`: selectores de color por estado.
- `menu`: acciones contextuales.
- `mipmap-*`: iconos del launcher.
- `xml`: reglas de backup y extracción de datos.

## Elementos principales

### Activities

Pantallas de inicio, bienvenida, panel principal, registro de movimientos, análisis, logros, perfil, ajustes, presupuestos, notificaciones, intervenciones e información.

### ViewModels

Cada pantalla relevante dispone de un ViewModel que expone datos mediante `LiveData`, conserva el estado de UI y delega persistencia o sincronización a repositorios y controladores.

### Base de datos

`AppDatabase` centraliza entidades y DAOs de Room. Las entidades principales representan gastos e ingresos, categorías, perfil, presupuestos, logros, rachas, metas, intervenciones y experiencia.

### Sincronización

`CloudSyncRepository` y `CloudSyncWorker` forman la ruta de sincronización con Firebase. `ExpenseRepository` solicita sincronización después de modificar una transacción.
