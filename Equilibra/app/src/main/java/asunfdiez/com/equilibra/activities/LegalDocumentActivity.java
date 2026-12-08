package asunfdiez.com.equilibra.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.commonmark.Extension;
import org.commonmark.parser.Parser;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.renderer.html.HtmlRenderer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

public class LegalDocumentActivity extends AppCompatActivity {

    public static final String EXTRA_DOCUMENT = "legal_document";
    public static final String DOCUMENT_PRIVACY = "privacy";
    public static final String DOCUMENT_COOKIES = "cookies";
    public static final String DOCUMENT_TERMS = "terms";
    public static final String DOCUMENT_OPEN_SOURCE = "open_source";

    private static final String TAG = "LegalDocumentActivity";

    private static final class DocumentInfo {
        final String title;
        final String assetName;

        DocumentInfo(String title, String assetName) {
            this.title = title;
            this.assetName = assetName;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        DocumentInfo document = getDocumentInfo(
                getIntent().getStringExtra(EXTRA_DOCUMENT));

        if (document == null) {
            finish();
            return;
        }

        setTitle(document.title);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setPadding(dp(16), dp(12), dp(16), dp(8));

        LinearLayout headingLayout = new LinearLayout(this);
        headingLayout.setOrientation(LinearLayout.HORIZONTAL);
        headingLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);
        headingLayout.setPadding(0, 0, 0, dp(12));

        TextView heading = new TextView(this);
        heading.setText(document.title);
        heading.setTextSize(20);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(Color.BLACK);
        headingLayout.addView(heading, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f));

        com.google.android.material.button.MaterialButton closeButton = new com.google.android.material.button.MaterialButton(this);
        closeButton.setText("Cerrar");
        closeButton.setOnClickListener(v -> finish());
        headingLayout.addView(closeButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(headingLayout, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        WebView webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.getSettings().setJavaScriptEnabled(false);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {

                if (!request.isForMainFrame()) {
                    return true;
                }

                Uri uri = request.getUrl();
                String scheme = uri.getScheme();

                if (scheme == null || scheme.isEmpty()) {
                    return false;
                }

                if ("https".equalsIgnoreCase(scheme)
                        || "http".equalsIgnoreCase(scheme)) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (ActivityNotFoundException e) {
                        Log.e(TAG, "No hay navegador disponible para abrir " + uri, e);
                    }
                }

                // No permite que enlaces externos sustituyan el documento en el WebView.
                return true;
            }
        });

        root.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f));

        setContentView(root);

        try {
            String markdown = readAsset(document.assetName);
            webView.loadDataWithBaseURL(
                    null,
                    markdownToHtml(markdown),
                    "text/html",
                    "UTF-8",
                    null);
        } catch (IOException e) {
            Log.e(TAG, "No se pudo leer el documento " + document.assetName, e);
            showLoadError(root, webView);
        }
    }

    private DocumentInfo getDocumentInfo(String documentId) {
        if (DOCUMENT_PRIVACY.equals(documentId)) {
            return new DocumentInfo(
                    "Política de privacidad",
                    "legal/politica_privacidad.md");
        }

        if (DOCUMENT_COOKIES.equals(documentId)) {
            return new DocumentInfo(
                    "Cookies y tecnologías",
                    "legal/cookies_y_tecnologias.md");
        }

        if (DOCUMENT_TERMS.equals(documentId)) {
            return new DocumentInfo(
                    "Términos y condiciones",
                    "legal/terminos_y_condiciones.md");
        }

        if (DOCUMENT_OPEN_SOURCE.equals(documentId)) {
            return new DocumentInfo(
                    "Licencias de código abierto",
                    "legal/open_source_licenses.md");
        }

        return null;
    }

    private String readAsset(String assetName) throws IOException {
        StringBuilder content = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        getAssets().open(assetName),
                        StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append('\n');
            }
        }

        return content.toString();
    }

    private String markdownToHtml(String markdown) {
        List<Extension> extensions =
                Collections.singletonList(TablesExtension.create());

        Parser parser = Parser.builder()
                .extensions(extensions)
                .build();

        HtmlRenderer renderer = HtmlRenderer.builder()
                .extensions(extensions)
                .escapeHtml(true)
                .build();

        String renderedMarkdown = renderer.render(parser.parse(markdown));

        return "<!doctype html>"
                + "<html lang=\"es\"><head>"
                + "<meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<style>"
                + "body{font-family:sans-serif;color:#202124;line-height:1.55;"
                + "overflow-wrap:anywhere;margin:8px;}"
                + "h1,h2,h3{line-height:1.25;}"
                + "table{border-collapse:collapse;display:block;overflow-x:auto;}"
                + "th,td{border:1px solid #bbb;padding:8px;text-align:left;}"
                + "a{color:#145dbf;}"
                + "</style></head><body>"
                + renderedMarkdown
                + "</body></html>";
    }

    private void showLoadError(LinearLayout root, WebView webView) {
        root.removeView(webView);

        TextView error = new TextView(this);
        error.setText("No se pudo cargar este documento. Inténtalo de nuevo más tarde.");
        error.setTextSize(16);
        error.setTextColor(Color.BLACK);

        root.addView(error, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}