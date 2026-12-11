# Animaciones implementadas

Equilibra utiliza dos mecanismos principales:

- Animaciones por propiedades de Android con `View.animate()`, `ObjectAnimator`, `ValueAnimator` y `AnimatorSet`.
- View Animations cargadas desde `res/anim` mediante `AnimationUtils`.

## Splash

El inicio combina desvanecimientos, escalado, rotación, rebote, movimiento de moneda y entrada escalonada del título y subtítulo. La navegación hacia Onboarding o Main también utiliza transiciones personalizadas.

## Onboarding

Los pasos usan desplazamiento horizontal, transparencia, escala y aparición escalonada de opciones. También incluyen progreso animado y feedback al seleccionar respuestas o confirmar acciones.

## Navegación y feedback

Las pantallas usan entradas suaves, desplazamientos laterales y transiciones entre Activities. Los controles pueden pulsarse, sacudirse ante errores o escalarse al ser seleccionados.

El proyecto centraliza gran parte de este comportamiento en `AnimationHelper`.

## Logros y rachas

Los desbloqueos incluyen un diálogo escalado y con rebote, chispas, vibración breve y actualización progresiva de barras y contadores.

Las rachas utilizan pulso visual, chips animados y hitos especiales. `AchievementUnlockHelper` controla las celebraciones y `StreakBindingAdapter` conecta los cambios del modelo con la interfaz.

## Recursos XML

- Entradas: `fade_in`, `slide_in_left`, `slide_in_right`, `item_slide_in`.
- Salidas: `fade_out`, `slide_out_left`, `slide_out_right`.
- Feedback: `bounce`, `scale_up`, `rotate_360`.
- Logros: `achievement_unlock_scale`, `achievement_unlock_bounce`, `achievement_sparkle`.
- Rachas: `streak_pulse`, `streak_milestone`, `chip_pop_in`.

Las animaciones XML están en `Equilibra/app/src/main/res/anim/`.

Diagrama complementario: [animaciones_equilibra.puml](../plantUML/animaciones_equilibra.puml).
