# Métodos clave de Equilibra

## Registro y acompañamiento

| Clase | Método | Responsabilidad |
|---|---|---|
| `MainActivity` | `setupObservers()` | Reacciona al estado publicado por los ViewModels y actualiza la interfaz. |
| `MainViewModel` | `refreshData()` | Actualiza resumen, bienestar, racha y progreso del panel principal. |
| `AddExpenseViewModel` | `validateForm()` | Valida importe y categoría según el tipo de movimiento. |
| `AddExpenseViewModel` | `saveExpense()` | Coordina el registro y decide si muestra confirmación o intervención. |
| `ExpenseController` | `isImportantExpense(double)` | Determina si un gasto requiere intervención. |
| `ExpenseController` | `detectExpensePattern(long, double)` | Detecta recurrencias por categoría y genera sugerencias. |
| `ExpenseController` | `calculateGoalImpact(double)` | Traduce un gasto al impacto estimado sobre una meta de ahorro. |
| `ExpenseController` | `saveExpenseSync(Expense)` | Guarda el movimiento y actualiza progreso, rachas y presupuesto. |
| `ExpenseRepository` | `insertExpenseSync(Expense)` | Persiste en Room y programa la sincronización. |

## Análisis y gamificación

| Clase | Método | Responsabilidad |
|---|---|---|
| `WellbeingController` | `shouldShowIntervention()` | Decide si corresponde mostrar una intervención suave. |
| `WellbeingController` | `getWellbeingScore()` | Calcula una puntuación de bienestar financiero. |
| `AnalyticsController` | `calculateTrend(double, double)` | Cuantifica la variación entre dos periodos. |
| `AnalyticsController` | `getGroupedCategoriesAnalysis(...)` | Agrupa categorías en el análisis y presenta las menores como «Resto». |
| `BudgetController` | `checkDailyBudgetStreak()` | Evalúa el gasto diario y actualiza la racha de presupuesto. |
| `AchievementController` | `checkAndUnlockAchievementsSync()` | Comprueba las condiciones de los distintos logros. |

## Hilo conductor

**Registrar -> evaluar -> guardar -> aprender del comportamiento.**

El ViewModel valida y decide qué interacción mostrar. El Controller aplica las reglas de negocio y coordina los efectos. El Repository persiste los datos y sincroniza con la nube. La interfaz consume los resultados mediante `LiveData`.

Diagrama complementario: [metodos_clave.puml](../plantUML/metodos_clave.puml).
