package asunfdiez.com.equilibra.utils;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;

public final class ExpenseListDialog {

    private ExpenseListDialog() {
        throw new AssertionError("No se puede instanciar ExpenseListDialog");
    }

    public static void show(
            Context context,
            String title,
            List<ExpenseWithCategory> expenses) {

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

    public static String getUnabbreviatedMonthLabel(Context context, int monthIndex) {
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

    public static String getUnabbreviatedDayLabel(Context context, int dayIndex) {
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
