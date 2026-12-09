package asunfdiez.com.equilibra.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.ActivityLegalDocumentBinding;

/**
 * Actividad encargada de mostrar documentos legales y licencias en formato Markdown
 * renderizados dentro de un {@link WebView}.
 */
public class LegalDocumentActivity extends AppCompatActivity {

    public static final String EXTRA_DOCUMENT = "legal_document";
    public static final String DOCUMENT_PRIVACY = "privacy";
    public static final String DOCUMENT_COOKIES = "cookies";
    public static final String DOCUMENT_TERMS = "terms";
    public static final String DOCUMENT_OPEN_SOURCE = "open_source";

    private static final String TAG = "LegalDocumentActivity";
    private static final String ASSET_PRIVACY = "legal/politica_privacidad.md";
    private static final String ASSET_COOKIES = "legal/cookies_y_tecnologias.md";
    private static final String ASSET_TERMS = "legal/terminos_y_condiciones.md";
    private static final String ASSET_OPEN_SOURCE = "legal/open_source_licenses.md";
    private static final String SCHEME_HTTP = "http";
    private static final String SCHEME_HTTPS = "https";
    private static final String MIME_TYPE_HTML = "text/html";
    private static final String ENCODING_UTF8 = "UTF-8";
    private static final String BLANK_URL = "about:blank";

    @Nullable
    private ActivityLegalDocumentBinding binding;
    @Nullable
    private ExecutorService executorService;

    private record DocumentInfo(@StringRes int titleResId, @NonNull String assetName) {
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String documentId = getIntent() != null ? getIntent().getStringExtra(EXTRA_DOCUMENT) : null;
        DocumentInfo document = getDocumentInfo(documentId);
        if (document == null) {
            finish();
            return;
        }

        binding = ActivityLegalDocumentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String title = getString(document.titleResId);
        setTitle(title);

        setupToolbar(title);
        setupWindowInsets();
        setupWebView();
        loadDocumentAsync(document.assetName);

        binding.getRoot().startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        if (executorService != null) {
            executorService.shutdownNow();
            executorService = null;
        }
        if (binding != null) {
            binding.webView.stopLoading();
            binding.webView.loadUrl(BLANK_URL);
            binding.webView.clearHistory();
            binding.webView.removeAllViews();
            binding.webView.destroy();
            binding = null;
        }
        super.onDestroy();
    }

    private void setupToolbar(@NonNull String title) {
        if (binding == null) {
            return;
        }
        binding.toolbar.setTitle(title);
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupWindowInsets() {
        if (binding == null) {
            return;
        }
        final int appBarTopPadding = binding.appBarLayout.getPaddingTop();
        final int containerLeftPadding = binding.contentContainer.getPaddingLeft();
        final int containerRightPadding = binding.contentContainer.getPaddingRight();
        final int containerBottomPadding = binding.contentContainer.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, windowInsets) -> {
            if (binding == null) {
                return windowInsets;
            }
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            binding.appBarLayout.setPadding(
                    binding.appBarLayout.getPaddingLeft(),
                    appBarTopPadding + systemBars.top,
                    binding.appBarLayout.getPaddingRight(),
                    binding.appBarLayout.getPaddingBottom());
            binding.contentContainer.setPadding(
                    containerLeftPadding + systemBars.left,
                    binding.contentContainer.getPaddingTop(),
                    containerRightPadding + systemBars.right,
                    containerBottomPadding + systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    private void setupWebView() {
        if (binding == null) {
            return;
        }
        binding.webView.setBackgroundColor(ContextCompat.getColor(this, R.color.background_card));
        binding.webView.getSettings().setJavaScriptEnabled(false);
        binding.webView.getSettings().setAllowFileAccess(false);
        binding.webView.getSettings().setAllowContentAccess(false);
        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    @NonNull WebView view,
                    @NonNull WebResourceRequest request) {

                if (!request.isForMainFrame()) {
                    return true;
                }

                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if (scheme == null || scheme.isEmpty()) {
                    return false;
                }

                if (SCHEME_HTTPS.equalsIgnoreCase(scheme)
                        || SCHEME_HTTP.equalsIgnoreCase(scheme)) {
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
    }

    private void loadDocumentAsync(@NonNull String assetName) {
        executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            try {
                String markdown = readAsset(assetName);
                String html = markdownToHtml(markdown);
                runOnUiThread(() -> renderHtml(html));
            } catch (IOException e) {
                Log.e(TAG, "No se pudo leer el documento " + assetName, e);
                runOnUiThread(this::showLoadError);
            }
        });
    }

    private void renderHtml(@NonNull String html) {
        if (isFinishing() || isDestroyed() || binding == null) {
            return;
        }
        binding.tvError.setVisibility(View.GONE);
        binding.webView.setVisibility(View.VISIBLE);
        binding.webView.loadDataWithBaseURL(
                null,
                html,
                MIME_TYPE_HTML,
                ENCODING_UTF8,
                null);
    }

    private void showLoadError() {
        if (isFinishing() || isDestroyed() || binding == null) {
            return;
        }
        binding.webView.setVisibility(View.GONE);
        binding.tvError.setVisibility(View.VISIBLE);
    }

    @Nullable
    private DocumentInfo getDocumentInfo(@Nullable String documentId) {
        if (DOCUMENT_PRIVACY.equals(documentId)) {
            return new DocumentInfo(R.string.privacy_policy, ASSET_PRIVACY);
        }
        if (DOCUMENT_COOKIES.equals(documentId)) {
            return new DocumentInfo(R.string.cookies_conditions, ASSET_COOKIES);
        }
        if (DOCUMENT_TERMS.equals(documentId)) {
            return new DocumentInfo(R.string.terms_conditions, ASSET_TERMS);
        }
        if (DOCUMENT_OPEN_SOURCE.equals(documentId)) {
            return new DocumentInfo(R.string.open_source_licenses, ASSET_OPEN_SOURCE);
        }
        return null;
    }

    @NonNull
    private String readAsset(@NonNull String assetName) throws IOException {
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

    @NonNull
    private String markdownToHtml(@NonNull String markdown) {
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
}
