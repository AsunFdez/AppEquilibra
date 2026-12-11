# Dependencias y configuración

## Dependencias principales

- AndroidX AppCompat y Material Components.
- RecyclerView y CardView.
- ConstraintLayout.
- ViewModel, LiveData y Lifecycle.
- Room.
- WorkManager.
- Data Binding y View Binding.
- Gson.
- Firebase Authentication, Analytics y Firestore.
- Google Credential Manager y Google Sign-In.
- MPAndroidChart.
- Glide.
- JUnit y AndroidX Test.

## Firebase

La configuración se realiza mediante:

- `Equilibra/app/google-services.json`.
- El plugin `com.google.gms.google-services`.
- Las dependencias de Firebase Auth, Firestore y Analytics.

Google Play Services debe estar instalado y actualizado. Si no está disponible, Perfil y Ajustes informan al usuario y permiten continuar trabajando con datos locales.

## Exportación e importación

`DatabaseBackupHelper` y `DatabaseBackupDto` exportan e importan la base completa de Room en formato JSON mediante Gson.

Durante una importación se desactivan temporalmente las restricciones de claves foráneas y se aplica un orden seguro de borrado e inserción basado en las dependencias de Room.

El respaldo incluye perfiles, gastos, categorías, presupuestos, metas, logros, rachas, alternativas, experiencia e historiales de intervenciones. El snapshot en la nube se divide en fragmentos para respetar los límites de tamaño de Firestore.
