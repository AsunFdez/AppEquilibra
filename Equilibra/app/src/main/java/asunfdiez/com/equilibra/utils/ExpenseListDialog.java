package asunfdiez.com.equilibra.utils;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;

/**
 * Utilidad encargada de mostrar un diálogo emergente con el listado detallado de gastos
 * correspondientes a una selección o periodo concreto.
 *
 * <p>Calcula el importe total acumulado en moneda euro (formato español), formatea cada
 * registro con su categoría, descripción, fecha y hora, y proporciona métodos auxiliares para
 * obtener los nombres completos de meses y días de la semana desde los recursos de la
 * aplicación. Esta clase no es instanciable.</p>
 */
public final class ExpenseListDialog {

    /**
     * Constructor privado para impedir la instanciación de la clase de utilidad.
     */
    private ExpenseListDialog() {
        throw new AssertionError("No se puede instanciar ExpenseListDialog");
    }

    /**
     * Construye y muestra un {@link androidx.appcompat.app.AlertDialog} de Material Design con el
     * resumen de los gastos proporcionados y su suma total en el título.
     *
     * <p>Si la lista es {@code null} o está vacía, muestra un mensaje informativo indicando que no
     * hay gastos disponibles para la selección.</p>
     *
     * @param context  Contexto necesario para resolver recursos y mostrar el diálogo.
     * @param title    Título base del diálogo al que se añadirá entre paréntesis el importe total.
     * @param expenses Lista de gastos con su categoría asociada a mostrar; puede ser {@code null}
     *                 o estar vacía.
     */
    public static void show(
            @NonNull Context context,
            @NonNull String title,
            @Nullable List<ExpenseWithCategory> expenses) {

        double total = 0.0;
        if (expenses != null) {
            for (ExpenseWithCategory item : expenses) {
                if (item.getExpense() != null) {
                    total += item.getExpense().getAmount();
                }
            }
        }
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "ES"));
        String finalTitle = title + " (" + currencyFormat.format(total) + ")";

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(finalTitle)
                .setPositiveButton(R.string.close, null);

        if (expenses == null || expenses.isEmpty()) {
            builder.setMessage(R.string.no_expenses_for_selection);
        } else {
            StringBuilder sb = new StringBuilder();

            for (ExpenseWithCategory item : expenses) {
                Expense expense = item.getExpense();
                if (expense == null) continue;

                String description = expense.getDescription();
                if (description == null || description.trim().isEmpty()) {
                    description = context.getString(R.string.expense_without_description);
                }

                String category = item.getCategoryName();
                if (category == null || category.trim().isEmpty()) {
                    category = context.getString(R.string.uncategorized);
                }

                String dateStr = DateUtils.formatDate(expense.getTimestamp()) + " " + DateUtils.formatTime(expense.getTimestamp());
                String amountStr = currencyFormat.format(expense.getAmount());

                sb.append("• ").append(amountStr).append(" - ").append(category).append("\n")
                  .append("  ").append(description).append("\n")
                  .append("  [").append(dateStr).append("]\n\n");
            }

            builder.setMessage(sb.toString().trim());
        }

        builder.show();
    }

    /**
     * Devuelve el nombre completo del mes correspondiente al índice indicado.
     *
     * @param context    Contexto necesario para obtener el recurso de texto.
     * @param monthIndex Índice del mes en base cero ({@code 0} para enero hasta {@code 11} para
     *                   diciembre).
     * @return Nombre completo del mes, o una cadena vacía si el índice está fuera de rango.
     */
    @NonNull
    public static String getUnabbreviatedMonthLabel(@NonNull Context context, int monthIndex) {
        int[] resIds = new int[]{
                R.string.month_jan_l,
                R.string.month_feb_l,
                R.string.month_mar_l,
                R.string.month_apr_l,
                R.string.month_may_l,
                R.string.month_jun_l,
                R.string.month_jul_l,
                R.string.month_aug_l,
                R.string.month_sep_l,
                R.string.month_oct_l,
                R.string.month_nov_l,
                R.string.month_dec_l
        };
        if (monthIndex >= 0 && monthIndex < resIds.length) {
            return context.getString(resIds[monthIndex]);
        }
        return "";
    }

    /**
     * Devuelve el nombre completo del día de la semana correspondiente al índice indicado.
     *
     * @param context  Contexto necesario para obtener el recurso de texto.
     * @param dayIndex Índice del día en base cero ({@code 0} para lunes hasta {@code 6} para
     *                 domingo).
     * @return Nombre completo del día, o una cadena vacía si el índice está fuera de rango.
     */
    @NonNull
    public static String getUnabbreviatedDayLabel(@NonNull Context context, int dayIndex) {
        int[] resIds = new int[]{
                R.string.day_mon_l,
                R.string.day_tue_l,
                R.string.day_wed_l,
                R.string.day_thu_l,
                R.string.day_fri_l,
                R.string.day_sat_l,
                R.string.day_sun_l
        };
        if (dayIndex >= 0 && dayIndex < resIds.length) {
            return context.getString(resIds[dayIndex]);
        }
        return "";
    }
}
