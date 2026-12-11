# Autenticación y sincronización con Firebase

## Flujo de autenticación

1. El usuario elige vincular una cuenta de Google.
2. Credential Manager obtiene un ID token de Google.
3. Firebase Authentication valida el token y devuelve un UID.
4. WorkManager ejecuta `CloudSyncWorker` cuando existe conexión.
5. `CloudSyncRepository.syncAll(uid)` sincroniza los datos locales y remotos.
6. Si el usuario no conecta Google, la aplicación sigue funcionando con Room.

La aplicación no recibe ni almacena la contraseña de Google.

## Datos en Firestore

Los datos se guardan bajo `users/{uid}` y se organizan en colecciones o documentos para perfil, gastos, categorías, presupuestos, metas, logros, alternativas, rachas, experiencia e historiales.

El snapshot completo se fragmenta para respetar el límite de tamaño de los documentos de Firestore.

## Estados sin Google

Google Sign-In requiere Google Play Services instalado y actualizado.

Si no está disponible:

- Perfil y Ajustes muestran el estado correspondiente.
- Los datos siguen siendo utilizables desde la base Room.
- La sincronización en la nube permanece desactivada hasta que la cuenta pueda vincularse.

Diagrama PlantUML: [autenticacion_firebase.puml](../plantUML/autenticacion_firebase.puml).
