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
            int selectionStart = textView instanceof EditText
                    ? ((EditText) textView).getSelectionStart()
                    : -1;
            int selectionEnd = textView instanceof EditText
                    ? ((EditText) textView).getSelectionEnd()
                    : -1;
            isFormatting = true;
            try {
                s.replace(0, s.length(), text.replace(',', '.'));
                if (textView instanceof EditText && selectionStart >= 0 && selectionEnd >= 0) {
                    EditText editText = (EditText) textView;
                    int textLength = s.length();
                    editText.setSelection(
                            Math.min(selectionStart, textLength),
                            Math.min(selectionEnd, textLength));
                }
            } finally {
                isFormatting = false;
            }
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
