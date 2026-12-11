# Animaciones implementadas en AppEquilibra

## Alcance

Se han revisado las animaciones reales implementadas en `Equilibra/app/src/main/java` y `Equilibra/app/src/main/res/anim`.

Hay dos formas principales de animacion en el proyecto:

- **Animaciones por propiedades de Android**, creadas con `View.animate()`, `ObjectAnimator`, `ValueAnimator` y `AnimatorSet`.
- **View Animations mediante XML**, cargadas con `AnimationUtils.loadAnimation()` desde `res/anim`.

## 1. Presentacion inicial: Splash

En `SplashActivity`, `AnimationHelper` inicia varias animaciones coordinadas:

- Desvanecimiento del fondo.
- Entrada del contenedor del logo mediante escala y rotacion.
- Rebote infinito de la hucha.
- Movimiento, escala, transparencia y giro de la moneda.
- Chispas con desplazamientos y retrasos distintos.
- Entrada escalonada del titulo y subtitulo.
- Transicion `fade` al navegar hacia Onboarding o Main.

Se usan retrasos y duraciones para que los elementos aparezcan como una escena completa, no como movimientos independientes sin relacion.

## 2. Recorrido de bienvenida

El onboarding usa animaciones para ayudar al usuario a percibir el avance entre pasos:

- Entrada y salida de vistas con desplazamiento horizontal y transparencia.
- Escala de fondos e iconos.
- Aparicion escalonada de opciones.
- Compresion y recuperacion de tarjetas y botones al seleccionar.
- Animacion progresiva de la barra de progreso.
- Secuencia de entrada para los iconos de emociones, chispas, rayos y confirmacion.

Estas animaciones comunican cambio de paso, seleccion y confirmacion antes de ejecutar la siguiente accion.

## 3. Navegacion y feedback general

El proyecto usa entradas y transiciones para mantener una continuidad visual entre pantallas:

- `fade_in.xml` y `fade_out.xml` para aperturas y cierres suaves.
- `slide_in_right.xml`, `slide_out_left.xml`, `slide_in_left.xml` y `slide_out_right.xml` para desplazamiento entre Activities.
- Entrada escalonada de tarjetas en Inicio, Ajustes y listado de gastos.
- Escala breve al pulsar categorias, botones de guardar y campos.
- Sacudida horizontal para indicar una validacion en el nombre del perfil.
- Compresion del FAB y posterior navegacion.
- Giro mientras se sincroniza informacion y regreso al estado normal al terminar.

Las transiciones de Activity estan encapsuladas en `AnimationHelper` y tienen compatibilidad con API antiguas y con Android 14 o superior.

## 4. Logros y rachas

Los logros tienen una respuesta visual mas celebrativa:

- Dialogo personalizado con escala y desvanecimiento.
- Rebote sobre el contenedor del logro.
- Chispas con par de fases de alpha y rotacion.
- Vibracion breve al desbloquear.
- Pulso visual al actualizar una racha.
- Animacion especial al alcanzar hitos.
- Barra de progreso llena de forma progresiva.
- Chips de racha con efecto pop-in.
- Contador numerico animado entre valores.

`AchievementUnlockHelper` controla el dialogo y la secuencia de celebracion. `StreakBindingAdapter` conecta los cambios del modelo de racha con las animaciones mediante Data Binding.

## Tecnologias y clases utilizadas

| Tecnologia | Uso en el proyecto |
|---|---|
| `ViewPropertyAnimator` | Alpha, escala, rotacion, traslacion y retrasos de vistas |
| `ObjectAnimator` | Movimiento, giro, transparencia y propiedades numericas |
| `ValueAnimator` | Escala progresiva y contador de valores |
| `AnimatorSet` | Ejecucion coordinada de varios animadores |
| `AnimationUtils` | Carga de las 18 animaciones XML de `res/anim` |
| `ScaleAnimation` y `TranslateAnimation` | Pulso de controles y sacudida de campos |
| `Handler` | Retrasos, secuencias y reproduccion diferida |
| `Animation Listener` | Encadenar acciones al finalizar una animacion |
| `BindingAdapter` | Lanzar animaciones al cambiar datos de rachas o progreso |
| `overridePendingTransition` / `overrideActivityTransition` | Transiciones personalizadas entre Activities |

## Efectos de los recursos XML

Los recursos XML permiten componer escalado, desplazamiento, transparencia y rotacion:

- Entradas: `fade_in`, `slide_in_left`, `slide_in_right`, `item_slide_in`.
- Salidas: `fade_out`, `slide_out_left`, `slide_out_right`.
- Feedback: `bounce`, `scale_up`, `rotate_360`.
- Logros: `achievement_unlock_scale`, `achievement_unlock_bounce`, `achievement_sparkle`.
- Rachas: `streak_pulse`, `streak_milestone`, `chip_pop_in`.
- Progreso y notificaciones: `progress_bar_fill`, `notification_slide_in`.


**«Equilibra utiliza animaciones de propiedades y XML para reforzar el recorrido del usuario: celebra los logros, comunica el progreso, confirma las acciones y aporta continuidad entre pantallas.»**
