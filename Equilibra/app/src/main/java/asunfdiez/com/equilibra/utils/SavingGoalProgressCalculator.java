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
     * Usa ingresos registrados y si no existen, el presupuesto mensual
     * El total de ingresos, se considera mensual y se prorratea.
     * Se restan los gastos hasta la fecha.
     */
    public static double calculate(
            double recordedIncome,
            double expenses,
            double monthlyBudget,
            long createdAt,
            long calculatedAt) {

        if (recordedIncome <=0 && monthlyBudget <=0 ) {
            return 0;
        }

        double income = recordedIncome;
        if (income <= 0 && monthlyBudget > 0 ) {
            income = monthlyBudget;
        }
        if (calculatedAt > createdAt) {
            income = income * (calculatedAt - createdAt) / AVERAGE_MONTH_MILLIS;
        }

        double savings = Math.max(0, income - Math.max(0, expenses));
        return Math.round(savings * 100.0) / 100.0;
    }
}
