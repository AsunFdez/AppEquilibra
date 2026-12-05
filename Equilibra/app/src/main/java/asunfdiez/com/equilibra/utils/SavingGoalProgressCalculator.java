package asunfdiez.com.equilibra.utils;

/**
 * Calcula el ahorro acumulado de una meta desde su fecha de creación.
 */
public final class SavingGoalProgressCalculator {
    private static final double AVERAGE_MONTH_MILLIS = 30.436875 * 24 * 60 * 60 * 1000;

    private SavingGoalProgressCalculator() {
        throw new AssertionError("No se pueden instanciar calculadoras");
    }

    /**
     * Usa ingresos registrados; si no existen, prorratea el presupuesto mensual y resta los gastos.
     */
    public static double calculate(
            double recordedIncome,
            double expenses,
            double monthlyBudget,
            long createdAt,
            long calculatedAt) {
        double income = recordedIncome;
        if (income <= 0 && monthlyBudget > 0 && calculatedAt > createdAt) {
            income = monthlyBudget * (calculatedAt - createdAt) / AVERAGE_MONTH_MILLIS;
        }

        double savings = Math.max(0, income - Math.max(0, expenses));
        return Math.round(savings * 100.0) / 100.0;
    }
}
