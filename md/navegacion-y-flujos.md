# Navegación y flujos

## Pantallas principales

- Splash: controla la primera ejecución y las rutas hacia Onboarding o el panel principal.
- Onboarding: recopila la información inicial del usuario.
- Main: resume ingresos, gastos, presupuesto, rachas y metas.
- Add Expense: registra gastos e ingresos.
- Expense List: consulta, filtra, edita y elimina movimientos.
- Analysis: muestra gráficos y estadísticas.
- Comparative Analysis: compara periodos financieros.
- Achievements: presenta nivel, puntos y logros.
- Settings: ofrece perfil, presupuesto, apariencia, notificaciones y sincronización.
- Intervention: muestra avisos financieros suaves e historial.

## Flujo de navegación

```mermaid
flowchart TD
    Splash -->|Primera vez| Onboarding
    Splash -->|Usuario registrado| Main
    Onboarding --> Main

    Main --> AddExpense
    Main --> ExpenseList
    Main --> Analysis
    Main --> Achievements
    Main --> Settings
    Main --> Profile

    Analysis --> ComparativeAnalysis
    Settings --> Budget
    Settings --> Notifications
    Settings --> Appearance
    Settings --> About
    Settings --> GoogleSignIn

    Main -->|Gasto elevado| SoftIntervention
    SoftIntervention --> InterventionHistory
```

## Registro de gasto

```mermaid
sequenceDiagram
    actor Usuario
    participant Activity as AddExpenseActivity
    participant VM as AddExpenseViewModel
    participant Controller as ExpenseController
    participant Repository as ExpenseRepository
    participant Room

    Usuario->>Activity: Introduce datos y guarda
    Activity->>VM: saveExpense()
    VM->>VM: Valida formulario
    VM->>Controller: Evalúa gasto importante y patrones
    Controller-->>VM: Decide confirmación o intervención
    VM->>Repository: Guarda la transacción
    Repository->>Room: Inserta y actualiza rachas/progreso
    Repository-->>VM: Publica resultado
    VM-->>Activity: Navega o muestra feedback
```

## Consejos diarios

`AdviceManager` genera un consejo determinista por día y `AdviceViewModel` lo entrega a la interfaz mediante Data Binding. `NotificationWorker` también puede publicar el consejo como notificación.
