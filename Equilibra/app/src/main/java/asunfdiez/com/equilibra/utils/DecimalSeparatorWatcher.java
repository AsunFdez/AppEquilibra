package asunfdiez.com.equilibra.utils;

import android.os.LocaleList;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

/**
 * Utilidad para reemplazar automáticamente la coma (,) por un punto (.)
 * en campos de entrada decimales.
 */
public class DecimalSeparatorWatcher implements TextWatcher {
    private final TextView textView;
    private boolean isFormatting = false;

    public DecimalSeparatorWatcher(TextView textView) {
        this.textView = textView;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable s) {
        if (isFormatting) return;
        String text = s.toString();
        if (text.contains(",")) {
            isFormatting = true;
            String newText = text.replace(',', '.');
            if (textView instanceof EditText) {
                EditText et = (EditText) textView;
                et.setText(newText);
                et.setSelection(Math.min(newText.length(), et.getSelectionEnd()));
            } else {
                textView.setText(newText);
            }
            isFormatting = false;
        }
    }

    public static void applyTo(TextView... textViews) {
        for (TextView tv : textViews) {
            if (tv != null) {
                // Prefer a keyboard locale that uses a comma as the decimal separator.
                tv.setImeHintLocales(LocaleList.forLanguageTags("es-ES"));
                tv.addTextChangedListener(new DecimalSeparatorWatcher(tv));
            }
        }
    }
}
