# Pruebas

## Tipos de pruebas

### Pruebas locales

Se encuentran en `Equilibra/app/src/test/java` y se ejecutan en la JVM sin Android.

Incluyen lógica que no necesita `Context`, recursos ni una base Room real:

- cálculo de progreso de metas;
- lógica de notificaciones;
- modelos y utilidades Java;
- pruebas unitarias de ejemplo.

### Pruebas instrumentadas

Se encuentran en `Equilibra/app/src/androidTest/java` y requieren un emulador o dispositivo Android.

Se utilizan para comprobar Room, contexto Android, ViewModels, recursos y integración entre componentes.

Las pruebas de base de datos usan una instancia Room en memoria.

## Ejecución

Desde `Equilibra/` en Windows:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

Para ejecutar ambas tareas:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:connectedDebugAndroidTest
```

La segunda tarea requiere un emulador iniciado o un dispositivo conectado y autoriza las comunicaciones necesarias del entorno Android.
