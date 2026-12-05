package asunfdiez.com.equilibra.utils;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import java.text.NumberFormat;
import java.util.ArrayList;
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
        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle(title)
                .setPositiveButton(R.string.close, null);

        if (expenses == null || expenses.isEmpty()) {
            builder.setMessage(R.string.no_expenses_for_selection);
        } else {
            builder.setItems(formatExpenses(context, expenses), null);
        }

        builder.show();
    }

    private static String[] formatExpenses(Context context, List<ExpenseWithCategory> expenses) {
        List<String> rows = new ArrayList<>();
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "ES"));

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

            rows.add(context.getString(
                    R.string.expense_list_dialog_row,
                    DateUtils.formatDate(expense.getTimestamp()),
                    DateUtils.formatTime(expense.getTimestamp()),
                    category,
                    description,
                    currencyFormat.format(expense.getAmount())));
        }

        return rows.toArray(new String[0]);
    }
}
