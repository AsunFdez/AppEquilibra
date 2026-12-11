# Workers de Equilibra

## Clases, propósito y uso

| Clase | Propósito y funciones principales | Dónde y cuándo se usa |
|---|---|---|
| [`NotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/NotificationWorker.java) | `doWork()` obtiene el consejo del día con `AdviceManager.getDailyAdvice()` y lo envía como notificación. `sendNotification()` crea la notificación que abre `MainActivity`; `createNotificationChannel()` registra su canal. Si no obtiene consejo o hay una excepción, solicita reintento a WorkManager. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 08:00. |
| [`InactivityNotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/InactivityNotificationWorker.java) | `doWork()` lee las preferencias de notificaciones y la última conexión del perfil. Si el usuario no ha abierto la app durante el día, `sendNotification()` muestra un recordatorio. `createNotificationChannel()` prepara el canal. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 19:00. |
| [`BudgetNotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/BudgetNotificationWorker.java) | `doWork()` comprueba las preferencias y el presupuesto activo, calcula los gastos del día, semana y mes y genera el resumen. También evalúa el umbral mensual mediante `NotificationManager.notifyBudgetThresholdReached()`. `sendNotification()` publica el resumen y `createNotificationChannel()` registra su canal. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 21:30. |
| [`AutoIncomeWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/AutoIncomeWorker.java) | `doWork()` comprueba el perfil y el día configurado para el ingreso mensual. Cuando corresponde, verifica que no se haya registrado ya ese mes y crea el ingreso en el historial. | `UserProfileRepository.updateProfile()` lo programa cuando el perfil tiene importe mensual y día de ingreso configurados; si se eliminan esos datos, cancela el trabajo. Se ejecuta periódicamente, una vez al día, para detectar el día de registro. |
| [`CloudSyncWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/CloudSyncWorker.java) | `startWork()` gestiona la autenticación y ejecuta `CloudSyncRepository.syncAll(uid)` en un hilo de trabajo. Actualiza la fecha de última sincronización si termina bien y devuelve reintento si falla la autenticación o la sincronización. | `CloudSyncRepository.scheduleImmediateSync()` lo encola cuando se necesita sincronizar y establece como requisito que haya conexión de red. Si no hay una cuenta autenticada, termina sin sincronizar. |

## Flujo y notas para la diapositiva

- Los cinco son tareas gestionadas por **WorkManager**; las tres primeras son notificaciones diarias y las dos restantes automatizan datos.
- `NotificationManager.scheduleDailyNotifications()` se invoca desde `SplashActivity` y `NotificationSettingsViewModel`.
- El ingreso automatico y la sincronizacion se programan desde sus respectivos repositorios, no directamente desde una pantalla.
- Las horas indicadas son objetivos de inicio configurados por la aplicación. WorkManager puede ejecutarlos más tarde según las condiciones del dispositivo y del sistema.

**Explicación:** la interfaz o los repositorios programan el trabajo; WorkManager ejecuta cada Worker en segundo plano; el Worker consulta la información necesaria y produce una notificación o actualiza los datos.

## Fuentes de programacion

- [`NotificationManager.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/utils/NotificationManager.java): consejo diario, inactividad y resumen de presupuesto.
- [`UserProfileRepository.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/repositories/UserProfileRepository.java): programación y cancelación del ingreso automático.
- [`CloudSyncRepository.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/repositories/CloudSyncRepository.java): encolado de sincronización bajo demanda y requisito de red.
