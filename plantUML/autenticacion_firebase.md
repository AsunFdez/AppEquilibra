# Diagrama: autenticacion y sincronizacion con Firebase

El archivo [autenticacion_firebase.puml](./autenticacion_firebase.puml) representa el inicio de sesion con Google y la sincronizacion opcional de Equilibra con Firebase. El diagrama se ha preparado en orientacion horizontal para una diapositiva 16:9.

## Como renderizarlo

1. Abre `autenticacion_firebase.puml` en un editor con soporte para PlantUML, por ejemplo, la extension PlantUML de Visual Studio Code.
2. Usa la vista previa para comprobar que se ve el flujo completo.
3. Exporta el diagrama como SVG para conservar nitidez al cambiar el tamano, o como PNG si tu programa de presentaciones no admite SVG.
4. Crea una diapositiva panoramica 16:9 y ajusta la imagen a toda la diapositiva sin deformarla. Si el programa pide dimensiones en pixeles, usa 1600 x 900 o 1920 x 1080.
5. Comprueba que el texto de las cajas y las flechas se lean desde la distancia de presentacion.

## Como explicar el flujo

1. El usuario elige conectar una cuenta de Google y acepta los terminos.
2. Credential Manager y Google ID obtienen un ID token. La aplicacion no recibe ni envia la contrasena de Google.
3. Firebase Authentication valida ese token y proporciona el UID que identifica al usuario.
4. Tras autenticarse, WorkManager ejecuta `CloudSyncWorker` en segundo plano cuando hay conexion.
5. `CloudSyncRepository.syncAll(uid)` primero sube los datos locales de Room a Firestore y despues descarga los datos remotos para actualizar Room.
6. Si el usuario no conecta Google, la aplicacion puede seguir funcionando con los datos locales.

## Datos que aparecen en Firestore

Los documentos se guardan bajo `users/{uid}`: el perfil del usuario y las colecciones de gastos, categorias, presupuestos, metas de ahorro, logros, alternativas, rachas, experiencia/XP, historiales de intervenciones e historial de XP. No se envia la base SQLite como un unico archivo.

