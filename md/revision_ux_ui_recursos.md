# Revisión UX/UI y recursos

## Alcance

Esta revisión cubre los recursos Android de `Equilibra/app/src/main/res/` y su uso en la interfaz.

## Mapas de recursos

| Carpeta | Contenido | Función |
|---|---|---|
| `layout/` | Pantallas, componentes, diálogos y filas. | Estructura de la interfaz y Data Binding. |
| `drawable/` | Iconos, fondos, formas, selectores y barras de progreso. | Lenguaje visual y estados. |
| `values/` | Colores, dimensiones, estilos, temas y textos. | Sistema visual y contenido centralizado. |
| `color/` | Selectores de color. | Colores según seleccionado, activado o marcado. |
| `anim/` | Animaciones XML. | Entradas, feedback, logros y rachas. |
| `menu/` | Menús de acciones. | Presupuesto, perfil y ayuda. |
| `mipmap-*` | Iconos adaptativos y rasterizados. | Launcher del sistema. |
| `xml/` | Reglas de backup y extracción. | Configuración del sistema Android. |

## Composición

- `activity_main.xml` incluye variantes para usuarios principiante, intermedio y avanzado.
- Los componentes `component_*` reutilizan resúmenes, gráficos, metas y tarjetas.
- Los diálogos comparten formatos de confirmación e intervención.
- `bottom_navigation.xml` mantiene una navegación común entre las pantallas principales.
- `FeatureCard` y `SelectorView` son vistas personalizadas configurables desde XML.

## Sistema visual

La paleta, dimensiones y estilos están centralizados en `values/`. Los layouts reutilizan fondos, iconos, selectores y animaciones para mantener coherencia visual.

Los textos están separados por dominio en varios archivos `strings_*`, lo que facilita mantenimiento y futuras localizaciones.

## Accesibilidad y observaciones

- Conviene conservar `contentDescription`, textos escalables y áreas táctiles adecuadas.
- El contraste, el tamaño efectivo de controles y la lectura con TalkBack deben comprobarse en dispositivo.
- Algunos layouts todavía contienen valores literales de `dp` o `sp`; pueden migrarse progresivamente a dimensiones existentes.
- `data_extraction_rules.xml` conserva partes de plantilla y requiere una decisión explícita sobre qué datos pueden exportarse.

Diagrama complementario: [revision_ux_ui_recursos.puml](../plantUML/revision_ux_ui_recursos.puml).
