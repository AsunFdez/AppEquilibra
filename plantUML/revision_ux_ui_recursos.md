# Diseño UX/UI: recursos de Android

## Alcance de la revisión

Revisión estática de `Equilibra/app/src/main/res`. El directorio contiene recursos XML y gráficos que definen la presentación, los estados visuales, los textos y algunos comportamientos de interacción. El catálogo está agrupado por función para que sea útil en una exposición; no se enumeran individualmente los más de 200 iconos.

## Mapa de recursos

| Carpeta | Contenido revisado | Función en UX/UI |
|---|---|---|
| `layout/` | 65 layouts: pantallas, variantes del panel, componentes, diálogos, filas y pasos de onboarding. | Estructura de cada pantalla y composición de piezas reutilizables con Data Binding. |
| `drawable/` | 205 recursos XML, organizados en iconos, fondos, formas, selectores y barras de progreso. | Lenguaje visual: iconografía, color, contornos, degradados y estados de controles. |
| `values/` | 17 archivos: colores, dimensiones, estilos, temas, textos, arrays y atributos. | Centraliza decisiones visuales, contenido reutilizable y atributos de vistas personalizadas. |
| `values-night/` | Contiene un `themes.xml` residual. | No hay un tema oscuro definido como parte de la interfaz de Equilibra; este archivo no se considera una funcionalidad implementada ni se describe como tal. |
| `color/` | 8 selectores XML. | Cambia colores según estados como seleccionado, marcado o activado. |
| `anim/` | 18 animaciones XML. | Transiciones, entradas y respuestas animadas para elementos, rachas y logros. |
| `menu/` | 3 menús XML. | Acciones contextuales de presupuesto, perfil y ayuda del recorrido. |
| `mipmap-*` | Iconos de aplicación rasterizados en densidades y XML adaptativos de Android 8+. | Presentación del icono de Equilibra en launcher y accesos del sistema. |
| `xml/` | `backup_rules.xml` y `data_extraction_rules.xml`. | Configuración del respaldo y extracción de datos de Android; no son layouts de pantalla. |

## Layouts: qué muestran y cómo se organizan

### Pantallas (`activity_*`)

- `activity_main.xml`: panel principal. Incluye la cabecera, la navegación inferior y uno de los paneles para usuario principiante, intermedio o avanzado.
- `activity_add_expense.xml`: formulario para registrar gastos e ingresos, con selector de tipo, importe, categoría y demás campos del movimiento.
- `activity_analysis.xml` y `activity_comparative_analysis.xml`: análisis y comparación de períodos; reutilizan visualizaciones y tarjetas de resumen.
- `activity_expense_list.xml`: historial/listado con calendario y elementos de gasto.
- `activity_achievements.xml`: puntos, progreso y lista de logros.
- `activity_intervention_log_history.xml`: historial de intervenciones.
- `activity_soft_intervention.xml`: contenido y recomendaciones de una intervención financiera.
- `activity_onboarding.xml`: contenedor de los pasos iniciales; `stepContainer` es el espacio donde se presentan.
- `activity_profile.xml`, `activity_budget_settings.xml`, `activity_settings.xml`, `activity_appearance_settings.xml` y `activity_notification_settings.xml`: perfil y preferencias configurables.
- `activity_splash.xml`: pantalla de inicio.
- `activity_about.xml` y `activity_legal_document.xml`: información del producto y documentos legales.

### Variantes del panel

- `beginner_user.xml`: consejo, acciones recomendadas y progreso básico.
- `intermediate_user.xml`: balance, presupuesto, tendencia, meta y vista previa de logros.
- `advanced_user.xml`: resumen financiero, rachas, gráficos por período/categoría y meta.

`activity_main.xml` incluye las tres variantes y cambia su visibilidad usando el tipo de vista del `MainViewModel`. Así se comparte el marco de la pantalla sin forzar a todos los niveles de usuario a mostrar los mismos datos.

### Componentes de pantalla reutilizables (`component_*`)

- `component_summary_card.xml`: tarjeta parametrizada por etiqueta, importe, icono y tinte.
- `component_balance_card.xml` y `component_intermediate_balance.xml`: balances compuestos a partir de varias tarjetas de resumen.
- `component_advanced_summary.xml`: resumen del panel avanzado.
- `component_bar_chart.xml`, `component_pie_chart.xml` y `component_chart_card.xml`: bloques de gráficos.
- `component_goal_card.xml`: meta y porcentaje de progreso.
- `component_progress_card.xml`: progreso principal del usuario.
- `component_streaks.xml`: rachas de registro y presupuesto.
- `component_achievements_preview.xml`: vista resumida de logros.
- `component_alternatives_card.xml`: sugerencias para un gasto.
- `component_expense_card.xml`, `component_insight_card.xml` y `component_quick_action_card.xml`: bloques de gasto, información y acción.
- `component_option_buttom.xml`: opción/botón reutilizable. El nombre del archivo está escrito así en el proyecto.

### Navegación, cabecera y vistas personalizadas

- `bottom_navigation.xml`: navegación inferior con Inicio, Análisis, Logros, Ajustes y el botón central de alta de movimiento.
- `header.xml`: cabecera con saludo, datos del perfil y acceso a notificaciones.
- `feature_card.xml`: plantilla interna de la vista `FeatureCard`; sus propiedades configurables están declaradas en `values/attrs.xml`.
- `view_selector.xml`: vista de selección reutilizable.

### Diálogos

- `dialog_confirm_expense.xml`: confirmación del importe antes del registro.
- `dialog_housing_expense.xml`: confirmación relacionada con un gasto de vivienda.
- `dialog_important_expense.xml` y `dialog_smart_reminder.xml`: intervención por gasto importante o patrón; ambos incluyen `component_alternatives_card.xml`.
- `dialog_achievement_unlock.xml`: presentación del desbloqueo de un logro.
- `dialog_advice.xml`: consejo.
- `dialog_delete_confirmation.xml`: confirmación antes de borrar.
- `dialog_detail_expense.xml`: detalle de movimiento.
- `dialog_saving_goal.xml`: creación/edición de objetivo de ahorro.

### Filas de listas y onboarding

- Elementos para listas: `item_expense.xml`, `item_category.xml`, `item_category_legend.xml`, `item_calendar_day.xml`, `item_achievement.xml`, `item_achievement_mini.xml`, `item_intervention_log.xml` e `item_comparative_analysis.xml`.
- Selectores: `item_selector_popup.xml`; las opciones de preguntas de bienvenida usan `onboarding_item_question_option.xml`.
- Pasos del onboarding: `onboarding_step_emotional.xml`, `onboarding_step_mission.xml`, `onboarding_step_question.xml`, `onboarding_step_saving_goal.xml`, `onboarding_step_summary.xml` y `onboarding_step_validation.xml`.

## Recursos visuales y de contenido

### `drawable/`: iconos, superficies y estados

- Iconos por contexto: `ic_nav_*` (navegación), `ic_cat_*` (categorías), `ic_achievement_*`/`ic_ach_*` (logros), `ic_onb_*` (bienvenida), `ic_set_*` (ajustes), `ic_fea_*` (acciones e información) y `ic_uti_*` (utilidades).
- Fondos y superficies: `bg_*`, `circle_*`, `header_gradient*`, `gradient_*` y `button_*`. Ejemplos: `header_gradient.xml`, `bg_category_selected.xml`, `bg_category_normal.xml` y `button_primary.xml`.
- Progreso: `custom_progress_bar.xml`, `progress_bar_states.xml`, `progress_achievements.xml`, `progress_streak_recording.xml` y `progress_streak_budget.xml`.
- Selectores: `selector_background.xml` y `selector_option_indicator.xml` proporcionan fondos/indicadores sensibles al estado.

Los layouts referencian estos recursos con `@drawable/...`; de este modo, una misma definición visual se aplica a distintos controles. Por ejemplo, `header_gradient` aparece en `header.xml` y en cabeceras de pantallas de movimientos e intervenciones.

### `values/`: sistema visual y textos

- `colors.xml`: paleta de marca (verde primario, azul secundario y naranja de acento), fondos, texto, grises y estados.
- `dimens.xml`: espaciados, radios, elevaciones, tamaños de texto y tamaño de icono.
- `styles.xml`: estilos compartidos de botones, tarjetas, texto, iconos, campos y calendario.
- `themes.xml`: `Theme.Equilibra`, tema de la aplicación, y `Theme.Equilibra.Splash`.
- `attrs.xml`: atributos de `FeatureCard` y `SelectorView`, que permiten parametrizar sus iconos, textos, colores y estados desde XML.
- `strings.xml`, `strings_achievements.xml`, `strings_advice.xml`, `strings_analysis.xml`, `strings_categories.xml`, `strings_expense.xml`, `strings_interventions.xml`, `strings_onboarding.xml`, `strings_settings.xml` y `strings_suggestion.xml`: textos organizados por dominio. Los textos se referencian desde layouts mediante `@string/...`.
- `arrays.xml`: opciones comunes como monedas, códigos de moneda e idiomas.
- `ic_launcher_background.xml`: fondo del icono adaptativo.

### Estados, animaciones, menús e icono de aplicación

- `color/`: `chip_background_selector.xml`, `chip_text_selector.xml`, `input_stroke_color.xml`, `switch_thumb_selector.xml`, `switch_track_selector.xml` y selectores de toggle. Android elige un color según el estado del control.
- `anim/`: `fade_in`/`fade_out`, `slide_in_*`/`slide_out_*`, `notification_slide_in`, `item_slide_in` y efectos de escala/rotación. `achievement_unlock_bounce.xml`, `achievement_unlock_scale.xml` y `achievement_sparkle.xml` dan énfasis al desbloqueo; `streak_milestone.xml` y `streak_pulse.xml` destacan las rachas.
- `menu/`: `menu_budget_settings.xml`, `menu_profile.xml` y `menu_tour_help.xml` describen acciones para barras de herramientas/menús.
- `mipmap-hdpi`, `mipmap-mdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi` y `mipmap-xxxhdpi`: versiones de `ic_launcher` e `ic_launcher_round`; `mipmap-anydpi-v26` declara las versiones adaptativas.
- `xml/backup_rules.xml` y `xml/data_extraction_rules.xml`: políticas de respaldo del sistema, no elementos de interfaz.

## Ejemplos concretos de reutilización

| Recurso reutilizable | Dónde se reutiliza | Beneficio |
|---|---|---|
| `bottom_navigation.xml` | `activity_main.xml`, `activity_analysis.xml`, `activity_achievements.xml`, `activity_expense_list.xml`, `activity_intervention_log_history.xml` y `activity_settings.xml`. | Conserva los destinos, el orden y el FAB central entre pantallas principales. El elemento activo se parametriza. |
| `component_summary_card.xml` | Se incluye varias veces en `component_balance_card.xml` y `component_intermediate_balance.xml`, y también aparece en análisis comparativo. | Presenta métricas distintas con una misma estructura, variando etiqueta, importe e icono. |
| `component_goal_card.xml` | Se incluye en los paneles intermedio y avanzado y en el perfil. | Mantiene consistente la visualización del objetivo y su progreso. |
| `component_bar_chart.xml` / `component_pie_chart.xml` | Paneles avanzado/intermedio, análisis y comparativa. | Evita duplicar el contenedor del gráfico y permite inyectar título, etiquetas y datos. |
| `component_alternatives_card.xml` | `dialog_important_expense.xml` y `dialog_smart_reminder.xml`. | Ofrece el mismo formato de recomendaciones para dos motivos de intervención. |
| `FeatureCard` | Instancias configuradas en inicio, ajustes, presupuesto, notificaciones, perfil y acerca de. | Permite reutilizar la tarjeta cambiando atributos XML, sin replicar la jerarquía visual. |
| `header_gradient.xml` y estilos/dimensiones comunes | Cabeceras y controles de varias pantallas. | Refuerza una identidad visual consistente y facilita ajustes globales. |
| Selectores de `color/` y fondos `bg_category_*` | Toggles, chips, interruptores y selección de categoría. | Comunica visualmente el estado seleccionado/activo sin crear un layout por estado. |

## Lectura UX/UI para la presentación

1. **Sistema visual:** la paleta, escalas de espaciado/tipografía y estilos se centralizan en `values/`.
2. **Composición por bloques:** las pantallas combinan layouts de actividad con componentes de resumen, gráficos, metas y navegación.
3. **Adaptación al usuario:** el inicio muestra paneles principiante/intermedio/avanzado; los datos se conectan mediante Data Binding.
4. **Respuesta de interfaz:** selectores y animaciones dan feedback a selección, progreso, logros y rachas.
5. **Contenido contextual:** textos separados por dominio hacen más legible el mantenimiento de la interfaz y la localización.

Frase para la diapositiva: **«Diseñamos la interfaz como un sistema de recursos y componentes: una identidad común, pantallas adaptadas al nivel del usuario y piezas reutilizadas para mantener coherencia y reducir duplicación».**

## Observaciones de revisión

- **Centralización parcial:** `dimens.xml` y `styles.xml` ofrecen tokens reutilizables, aunque en layouts aún hay valores `dp`/`sp` literales. Si se busca consistencia global, se pueden sustituir gradualmente por recursos existentes.
- **Accesibilidad:** hay ejemplos positivos de `contentDescription`, `clickable`/`focusable` y textos escalables en `sp`; esta revisión de recursos no verifica contraste con herramientas, tamaños táctiles ni lectura con TalkBack. Esas comprobaciones requieren prueba visual y en dispositivo.
- **Respaldo:** `data_extraction_rules.xml` conserva comentarios de plantilla y un `TODO` para definir inclusiones/exclusiones. Confirmar la política de backup deseada, especialmente para los datos financieros.

## Base de la revisión

Inventario de recursos de `Equilibra/app/src/main/res` y lectura de layouts principales, componentes compartidos, temas, colores, dimensiones, estilos, atributos, selectores, animación y configuración XML. Es un análisis del código fuente, no una evaluación visual de cada pantalla ejecutándose.
