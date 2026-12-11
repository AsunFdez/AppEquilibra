# Métodos clave de Equilibra

Se priorizan el registro de movimientos, el análisis financiero, las intervenciones de bienestar y la gamificación.

## Flujo de registro y acompañamiento

| Clase | Método | Por qué destaca |
|---|---|---|
| `MainActivity` | `setupObservers()` | Reacciona a los cambios publicados por los ViewModels: actualiza la pantalla, abre intervenciones y presenta logros. |
| `MainViewModel` | `refreshData()` | Coordina la actualización del panel principal: preferencias, bienestar, racha diaria, resumen y análisis. |
| `AddExpenseViewModel` | `validateForm()` | Valida el importe y aplica reglas distintas a gastos e ingresos; los gastos requieren categoría. |
| `AddExpenseViewModel` | `saveExpense()` | Orquesta el registro: detecta gastos de vivienda/importantes y patrones repetidos, y decide si solicita confirmación o guarda directamente. |
| `ExpenseController` | `isImportantExpense(double)` | Determina si un gasto merece una intervención según su proporción de los ingresos; aplica un umbral alternativo cuando no hay ingresos. |
| `ExpenseController` | `detectExpensePattern(long, double)` | Detecta recurrencia semanal por categoría y genera un recordatorio inteligente con el total y sugerencias. |
| `ExpenseController` | `calculateGoalImpact(double)` | Traduce el importe de un gasto a una demora estimada en el objetivo de ahorro activo. |
| `ExpenseController` | `saveExpenseSync(Expense)` | Centraliza la persistencia y sus efectos de negocio: progreso semanal, rachas, logros y notificación de presupuesto. |
| `ExpenseRepository` | `insertExpenseSync(Expense)` | Persiste en Room, valida usuario y categoría, y programa la sincronización en la nube. |

## Análisis, bienestar y progreso

| Clase | Método | Por qué destaca |
|---|---|---|
| `WellbeingController` | `shouldShowIntervention()` | Decide si corresponde mostrar una intervención, considerando si ya se vio hoy, el último movimiento y el nivel de gasto. |
| `WellbeingController` | `getWellbeingScore()` | Resume la relación entre ingresos y gastos en una puntuación de bienestar financiero. |
| `AnalyticsController` | `calculateTrend(double, double)` | Cuantifica el cambio porcentual de gastos entre dos períodos. |
| `AnalyticsController` | `getGroupedCategoriesAnalysis(long, long, double)` | Prepara el análisis por categorías y agrupa las restantes bajo «Resto» cuando hay más de cinco. |
| `BudgetController` | `checkDailyBudgetStreak()` | Evalúa el gasto del día anterior frente al presupuesto diario y actualiza la racha correspondiente. |
| `AchievementController` | `checkAndUnlockAchievementsSync()` | Comprueba varias familias de logros y procesa los desbloqueos asociados. |

## Hilo conductor

**Registrar → evaluar → guardar → aprender del comportamiento.** El ViewModel valida y decide qué interacción mostrar; el controlador aplica reglas de negocio y coordina persistencia y progreso; el repositorio guarda los datos. El panel consume los resultados mediante `LiveData`.

El diagrama complementario de [metodos_clave.puml](./metodos_clave.puml) muestra las clases y colaboraciones principales de esta selección.
