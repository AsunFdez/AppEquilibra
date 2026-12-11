# Arquitectura y datos

## Arquitectura MVVM

Equilibra separa la interfaz, la lógica de aplicación y el acceso a datos:

- **Activities y layouts XML:** muestran la interfaz y envían acciones del usuario.
- **ViewModels:** preparan datos observables con `LiveData` y gestionan el estado de pantalla.
- **Controllers:** aplican reglas de negocio específicas, como presupuesto, rachas, logros y bienestar.
- **Repositories:** realizan operaciones de persistencia y coordinación con Firebase.
- **Workers:** ejecutan tareas periódicas o diferidas fuera de la interfaz.

Los ViewModels no mantienen una referencia a Context ni realizan operaciones de Room en el hilo principal.

## Tecnologías

- Android SDK y AndroidX.
- Java 21.
- Gradle Kotlin DSL.
- Room 2.6.1.
- ViewModel y LiveData.
- WorkManager.
- Firebase Authentication y Cloud Firestore.
- Gson para copias JSON.
- Data Binding y View Binding.
- MPAndroidChart, Glide y Material Components.

## Persistencia local

`AppDatabase` es la base de datos principal de Room. Contiene entidades y DAOs para perfil, gastos, categorías, presupuestos, logros, rachas, metas, alternativas, intervenciones y experiencia.

Las consultas y escrituras de Room se realizan fuera del hilo principal. Los datos iniciales se siembran en segundo plano y mediante transacciones para evitar duplicados o siembras concurrentes desde distintos repositorios.

Las llamadas síncronas a DAO se reservan para `Worker`, ejecutores y procesos de importación/exportación que ya se ejecutan fuera de la interfaz.

## Sincronización con Firebase

`CloudSyncRepository` gestiona la autenticación y la copia de datos locales a Firestore. `CloudSyncWorker` ejecuta la sincronización con WorkManager cuando existe conexión de red.

`ExpenseRepository` programa una sincronización inmediata después de insertar, actualizar o eliminar transacciones. Las eliminaciones pendientes se guardan en una tabla local para evitar que una descarga posterior restaure movimientos eliminados.

### Flujo

1. El usuario modifica una transacción.
2. El repositorio actualiza Room.
3. Se programa una sincronización inmediata.
4. WorkManager ejecuta `CloudSyncWorker`.
5. Firebase recibe o devuelve los datos sincronizados.

## Restauración

Existen dos rutas independientes:

- **Copia local:** exportar el JSON y importarlo desde Ajustes en el mismo dispositivo o en otro.
- **Copia en la nube:** vincular la misma cuenta de Google en un dispositivo nuevo y esperar a que se descargue el snapshot completo.

Si ya existe un snapshot de Firestore, prevalece sobre los datos locales durante la sincronización. No se realiza una combinación automática de ambos conjuntos.
