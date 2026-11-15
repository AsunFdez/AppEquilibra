# Licencias de software de terceros

**Aplicación:** Equilibra  
**Última revisión:** 08/11/2026

Equilibra utiliza bibliotecas y herramientas de terceros. Sus autores y titulares conservan sus respectivos derechos. Las bibliotecas se distribuyen bajo las licencias indicadas a continuación, sujetas a sus avisos y condiciones originales.

Esta lista resume las dependencias declaradas directamente en la configuración Gradle del proyecto. Puede no incluir todas las dependencias transitivas ni los componentes incorporados por herramientas de compilación. Consulta los repositorios oficiales enlazados para los textos completos, avisos de copyright y condiciones aplicables.

## Dependencias de la aplicación

| Biblioteca o grupo | Versión declarada | Licencia | Información y licencia oficial |
|---|---:|---|---|
| AndroidX / Jetpack: AppCompat, Activity, ConstraintLayout, Lifecycle, RecyclerView, WorkManager, Room y Concurrent Futures | Varias; ver Gradle | Apache-2.0 | [Licencia AndroidX](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| Jetpack Compose: Activity Compose, UI, UI Graphics, Material 3 y herramientas asociadas | Versiones gestionadas por Compose BOM `2026.02.01` | Apache-2.0 | [Licencia AndroidX](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| Material Components for Android | `1.11.0` | Apache-2.0 | [Repositorio oficial](https://github.com/material-components/material-components-android) |
| Gson | `2.13.2` | Apache-2.0 | [Licencia oficial](https://github.com/google/gson/blob/main/LICENSE) |
| MPAndroidChart | `v3.1.0` | Apache-2.0 | [Licencia oficial](https://github.com/PhilJay/MPAndroidChart/blob/master/LICENSE) |
| Glide | `4.16.0` | BSD-2-Clause; algunos componentes incluidos tienen avisos/licencias propios | [Licencia y avisos oficiales](https://github.com/bumptech/glide/blob/master/LICENSE) |
| Firebase Analytics, Authentication y Firestore | Versiones gestionadas por Firebase BOM `34.14.0` | Apache-2.0 | [Licencia del SDK Android de Firebase](https://github.com/firebase/firebase-android-sdk/blob/main/LICENSE) |
| Google Play Services Auth | `21.6.0` | Apache-2.0 | [Servicios de Google Play](https://developers.google.com/android/guides/overview) |
| Android Credential Manager y Credential Manager Play Services | `1.6.0` | Apache-2.0 | [AndroidX](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| Google Identity Services (`googleid`) | `1.1.1` | Apache-2.0 | [Repositorio de Google Identity](https://github.com/google/identity) |
| CommonMark Java y extensión GFM Tables | `0.24.0` | BSD-2-Clause | [Licencia oficial](https://github.com/commonmark/commonmark-java/blob/main/LICENSE.txt) |


## Componentes indirectos y avisos

Las bibliotecas anteriores pueden depender de otros componentes de terceros. Esos componentes pueden tener licencias o avisos propios, aunque no aparezcan como dependencias directas en esta lista.
