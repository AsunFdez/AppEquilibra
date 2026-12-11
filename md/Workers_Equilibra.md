# Workers de Equilibra

## Clases, propósito y uso

| Clase | Propósito y funciones principales | Dónde y cuándo se usa |
|---|---|---|
| [`NotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/NotificationWorker.java) | Obtiene el consejo del día y crea una notificación que abre `MainActivity`. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 08:00. |
| [`InactivityNotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/InactivityNotificationWorker.java) | Comprueba la última conexión y recuerda al usuario que abra la aplicación si lleva un día sin hacerlo. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 19:00. |
| [`BudgetNotificationWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/BudgetNotificationWorker.java) | Calcula gastos diarios, semanales y mensuales y publica el resumen o el aviso de umbral. | `NotificationManager.scheduleDailyNotifications()` lo programa diariamente, con inicio previsto a las 21:30. |
| [`AutoIncomeWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/AutoIncomeWorker.java) | Comprueba el perfil y el día configurado, evita duplicados del mes y registra el ingreso automático. | `UserProfileRepository.updateProfile()` lo programa o cancela según la configuración del ingreso mensual. |
| [`CloudSyncWorker`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/workers/CloudSyncWorker.java) | Ejecuta la sincronización completa contra Firebase cuando existe conexión y una cuenta autenticada. | `CloudSyncRepository.scheduleImmediateSync()` lo encola bajo demanda. |

## Flujo

Las pantallas y repositorios solicitan la programación. WorkManager decide cuándo ejecutar cada tarea según red, carga del sistema y estado de batería.

El Worker consulta los datos necesarios y produce una notificación o una actualización de persistencia. Las tareas pueden solicitar reintento si falla su precondición o si se produce una excepción.

## Fuentes de programación

- [`NotificationManager.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/utils/NotificationManager.java): consejo diario, inactividad y presupuesto.
- [`UserProfileRepository.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/repositories/UserProfileRepository.java): ingreso automático.
- [`CloudSyncRepository.java`](../Equilibra/app/src/main/java/asunfdiez/com/equilibra/repositories/CloudSyncRepository.java): sincronización bajo demanda.

Diagrama PlantUML: [Workers_Equilibra.puml](../plantUML/Workers_Equilibra.puml).
