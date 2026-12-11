# Proyecto Equilibra

Equilibra es una aplicación Android nativa en Java para el seguimiento financiero personal y el bienestar económico.

Permite registrar ingresos y gastos, analizar el comportamiento mensual, consultar metas de ahorro, gestionar el perfil y la configuración, recibir intervenciones financieras suaves y sincronizar los datos locales con Firebase.

Este documento es una introducción breve al proyecto. La información detallada se encuentra en la carpeta [md](./md/).

## Estado

- Android nativo con Java 21 y Gradle Kotlin DSL.
- Arquitectura basada en Activities, ViewModels, Controllers, Repositories y Room.
- Persistencia local mediante SQLite/Room.
- Sincronización opcional con Firebase Authentication y Firestore.
- Operaciones periódicas y sincronización en segundo plano con WorkManager.
- Interfaz basada en XML, Data Binding y componentes reutilizables.

## Documentación

- [Arquitectura y datos](./md/arquitectura.md): capas, persistencia, Firebase y sincronización.
- [Estructura del proyecto](./md/estructura.md): paquetes Java, pantallas y recursos principales.
- [Navegación y flujos](./md/navegacion-y-flujos.md): recorrido de la aplicación y flujo de registro.
- [Pruebas](./md/pruebas.md): pruebas locales e instrumentadas y comandos Gradle.
- [Dependencias y configuración](./md/dependencias.md): tecnologías principales y Firebase.
- [Métodos clave](./md/metodos_clave.md): clases y colaboraciones más importantes.
- [Workers](./md/Workers_Equilibra.md): tareas de WorkManager y su propósito.
- [Animaciones](./md/animaciones_equilibra.md): animaciones de propiedades y recursos XML.
- [Autenticación y Firebase](./md/autenticacion_firebase.md): inicio de sesión y sincronización.
- [Revisión UX/UI](./md/revision_ux_ui_recursos.md): layouts, recursos visuales y accesibilidad.

Los archivos `.puml` asociados a los diagramas continúan en [plantUML](./plantUML/).

## Inicio rápido

Requisitos:

- Android Studio con soporte para Java 21.
- SDK Android compatible con la configuración del módulo `app`.
- Archivo `google-services.json` en `Equilibra/app/` para habilitar los servicios de Firebase.

Desde la raíz del repositorio:

```powershell
cd Equilibra
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

La última prueba requiere un emulador Android iniciado o un dispositivo conectado.

## Resumen de la arquitectura

```text
UI (Activities y layouts)
  -> ViewModels
  -> Controllers
  -> Repositories
  -> Room / Firebase
```

Las operaciones de datos no se ejecutan en el hilo principal. Los ViewModels exponen estado mediante `LiveData`; los repositorios centralizan el acceso a Room y, cuando corresponde, la sincronización remota.

## Seguridad y datos

- Firebase se usa para autenticación y sincronización.
- Google Sign-In es opcional: sin conexión disponible, la aplicación puede continuar con datos locales.
- Las copias JSON se exportan e importan de forma independiente.
- Un snapshot completo puede restaurarse desde Firestore después de vincular la misma cuenta de Google.
