package asunfdiez.com.equilibra.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.animation.AnimationUtils;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.DataBindingUtil;


import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.ActivityAboutBinding;
import asunfdiez.com.equilibra.utils.AnimationHelper;

/**
 * Actividad "Acerca de" que muestra información detallada sobre la aplicación.
 * 
 * <p>Esta clase presenta la versión actual del software, enlaces a redes sociales (GitHub),
 * opciones de soporte por correo electrónico, licencias de código abierto y opciones 
 * para compartir o valorar la aplicación.</p>
 */
public class AboutActivity extends AppCompatActivity {

    // URLs
    private static final String GITHUB_URL = "https://github.com/AsunFdez";
    private static final String WEB_URL ="https://asunfdez.github.io/web-equilibra/";
    private static final String MANUAL_URL= "https://asunfdez.github.io/web-equilibra/assets/PDF/MANUAL_USUARIO_APP_EQUILIBRA.pdf";
    private static final String PRIVATE_POLICY ="https://github.com/AsunFdez/AppEquilibra/blob/main/politica_privacidad.md";
    private static final String COOKIES_POLICY ="https://github.com/AsunFdez/AppEquilibra/blob/main/cookies_y_tecnologias.md";
    private static final String TERMS_CONDITIONS ="https://github.com/AsunFdez/AppEquilibra/blob/main/terminos_y_condiciones.md";
    private static final String SUPPORT_EMAIL = "asunfdezdiez@gmail.com";

    // Vinculación de Datos (Data Binding)
    private ActivityAboutBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicializar Data Binding
        binding = DataBindingUtil.setContentView(this, R.layout.activity_about);
        binding.setLifecycleOwner(this);

        // Configurar UI
        setupToolbar();
        setupVersionInfo();
        setupListeners();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
                AnimationHelper.applyTransition(AboutActivity.this, false, R.anim.slide_in_left, R.anim.slide_out_right);
            }
        });

        // Animación de entrada
        binding.getRoot().startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in));
    }

    /**
     * Configura el Toolbar
     */
    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    /**
     * Configura la información de versión
     */
    private void setupVersionInfo() {
        try{
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            String versionName = pInfo.versionName;
            long versionCode;
            // A partir de API 28 se usa longVersionCode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                versionCode = pInfo.getLongVersionCode();
            } else {
                versionCode = pInfo.versionCode;
            }
            binding.tvVersion.setText(
                    getString(R.string.version_format, versionName, versionCode));

            Log.d("AppVersion", "Nombre: " + versionName + ", Código: " + versionCode);

        } catch (PackageManager.NameNotFoundException e) {
            binding.tvVersion.setText(R.string.version_unknown);
            e.printStackTrace();
        }
    }


    /**
     * Configura los listeners
     */
    private void setupListeners() {

        binding.cardWeb.setOnClickListener( v->
                openUrl(WEB_URL));
        binding.cardHowTo.setOnClickListener(v->
                openUrl(MANUAL_URL));


        binding.cardPrivatePolicy.setOnClickListener(v ->
                openLegalDocument(LegalDocumentActivity.DOCUMENT_PRIVACY));

        binding.cardCookies.setOnClickListener(v ->
                openLegalDocument(LegalDocumentActivity.DOCUMENT_COOKIES));

        binding.cardTermsConditions.setOnClickListener(v ->
                openLegalDocument(LegalDocumentActivity.DOCUMENT_TERMS));

        // GitHub
        binding.cardGithub.setOnClickListener(v ->
                openUrl(GITHUB_URL));

        // Contacto/Soporte
        binding.cardSupport.setOnClickListener(v ->
                sendEmail());

        // Licencias open source
        binding.cardLicenses.setOnClickListener(v ->
                showLicenses());

        // Compartir app
        binding.btnShareApp.setOnClickListener(v ->
                shareApp());

        // Valorar app
        binding.btnRateApp.setOnClickListener(v ->
                rateApp());
    }

    /**
     * Abre una URL en el navegador
     */
    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openLegalDocument(String document) {
        Intent intent = new Intent(this, LegalDocumentActivity.class);
        intent.putExtra(LegalDocumentActivity.EXTRA_DOCUMENT, document);
        startActivity(intent);
    }

    /**
     * Abre el cliente de email para enviar mensaje de soporte
     */
    private void sendEmail() {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:"));
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{SUPPORT_EMAIL});
        intent.putExtra(Intent.EXTRA_SUBJECT,
                getString(R.string.support_email_subject));

        try {
            startActivity(Intent.createChooser(intent,
                    getString(R.string.send_email)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Muestra las licencias de librerías de terceros
     */
    private void showLicenses() {
        openLegalDocument(LegalDocumentActivity.DOCUMENT_OPEN_SOURCE);
    }

    /**
     * Comparte la app
     */
    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name));
        shareIntent.putExtra(Intent.EXTRA_TEXT,
                getString(R.string.share_app_message));

        startActivity(Intent.createChooser(shareIntent,
                getString(R.string.share_app)));
    }

    /**
     * Abre la Play Store para valorar la app
     */
    private void rateApp() {
        try {
            String packageName = getPackageName();
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + packageName));
            startActivity(intent);
        } catch (Exception e) {
            // Si no tiene Play Store, abrir en navegador
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" +
                            getPackageName()));
            startActivity(intent);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}