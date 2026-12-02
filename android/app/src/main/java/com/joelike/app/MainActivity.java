
package com.joelike.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;

import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MainActivity extends Activity {

    // L'interface de l'application est maintenant embarquée dans l'APK.
    private static final String SITE_URL =
        "file:///android_asset/joelike/index.html";

    // Le contrôle des mises à jour reste en ligne.
    private static final String VERSION_URL =
        "https://joe-like.web.app/version.json";

    private static final String SITE_WEB =
        "https://joe-like.web.app/";

    private static final long DELAI_MISE_A_JOUR =
        5L * 24 * 60 * 60 * 1000;

    private static final String PREFS = "joelike_update_settings";
    private static final String KEY_FIRST_SEEN = "update_first_seen";
    private static final String KEY_TARGET_VERSION = "update_target_version";
    private static final String KEY_APK_URL = "update_apk_url";

    private WebView webView;
    private FrameLayout root;
    private SharedPreferences preferences;
    private boolean locked = false;

    private final Handler handler =
        new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(11, 31, 75));
        setContentView(root);

        int installedVersion = getInstalledVersion();
        int pendingVersion =
            preferences.getInt(KEY_TARGET_VERSION, 0);

        if (pendingVersion > 0 &&
            installedVersion >= pendingVersion) {
            clearPendingUpdate();
        } else if (pendingVersion <= 0) {
            clearPendingUpdate();
        }

        long firstSeen =
            preferences.getLong(KEY_FIRST_SEEN, 0);

        if (firstSeen > 0 &&
            System.currentTimeMillis() - firstSeen >=
                DELAI_MISE_A_JOUR) {
            showUpdateLock();
        } else {
            createWebView();
        }

        checkForUpdates();
    }

    private int getInstalledVersion() {
        try {
            android.content.pm.PackageInfo info =
                getPackageManager().getPackageInfo(
                    getPackageName(), 0
                );

            if (Build.VERSION.SDK_INT >= 28) {
                return (int) info.getLongVersionCode();
            }

            return info.versionCode;

        } catch (Exception e) {
            return 0;
        }
    }

    private void createWebView() {

        webView = new WebView(this);

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setBlockNetworkImage(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            );
        }

        webView.setBackgroundColor(Color.rgb(11, 31, 75));

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request) {

                return handleNavigation(
                    view,
                    request.getUrl()
                );
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                String url) {

                return handleNavigation(
                    view,
                    Uri.parse(url)
                );
            }
        });

        webView.setWebChromeClient(new WebChromeClient());

        root.removeAllViews();
        root.addView(webView);

        // Chargement de la copie locale de l'application.
        webView.loadUrl(SITE_URL);
    }

    private boolean handleNavigation(
        WebView view,
        Uri uri
    ) {

        if (uri == null) {
            return true;
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        String path = uri.getPath();

        // Les fichiers de l'interface embarquée restent locaux.
        if ("file".equalsIgnoreCase(scheme)) {

            // La page presse n'est pas embarquée :
            // elle s'ouvre depuis le site web.
            if (path != null &&
                path.endsWith("/presse.html")) {

                view.loadUrl(SITE_WEB + "presse.html");
                return true;
            }

            if (path != null &&
                path.startsWith("/android_asset/joelike/")) {
                return false;
            }

            return true;
        }

        // Les pages du site officiel restent dans l'application.
        if ("https".equalsIgnoreCase(scheme) ||
            "http".equalsIgnoreCase(scheme)) {

            if (host != null &&
                (host.equals("joe-like.web.app") ||
                 host.endsWith(".joe-like.web.app"))) {
                return false;
            }
        }

        // Les autres liens s'ouvrent à l'extérieur :
        // réseaux sociaux, e-mail, téléphone, etc.
        try {
            Intent intent = new Intent(
                Intent.ACTION_VIEW,
                uri
            );
            startActivity(intent);
        } catch (Exception e) {
            // Aucun navigateur ou application compatible.
        }

        return true;
    }

    private void checkForUpdates() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(VERSION_URL);

                connection =
                    (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setUseCaches(false);
                connection.connect();

                if (connection.getResponseCode() != 200) {
                    return;
                }

                BufferedReader reader =
                    new BufferedReader(
                        new InputStreamReader(
                            connection.getInputStream()
                        )
                    );

                StringBuilder response =
                    new StringBuilder();

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject data =
                    new JSONObject(response.toString());

                int serverVersion =
                    data.getInt("versionCode");

                String apkUrl =
                    data.getString("apkUrl");

                int installedVersion =
                    getInstalledVersion();

                handler.post(() -> processUpdate(
                    serverVersion,
                    installedVersion,
                    apkUrl
                ));

            } catch (Exception e) {
                // En cas de coupure Internet,
                // conserver le délai enregistré.
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void processUpdate(
        int serverVersion,
        int installedVersion,
        String apkUrl
    ) {

        int pendingVersion =
            preferences.getInt(KEY_TARGET_VERSION, 0);

        long firstSeen =
            preferences.getLong(KEY_FIRST_SEEN, 0);

        if (pendingVersion > 0 &&
            installedVersion >= pendingVersion) {

            clearPendingUpdate();
            pendingVersion = 0;
            firstSeen = 0;
        }

        if (serverVersion > installedVersion) {

            if (pendingVersion == 0) {

                preferences.edit()
                    .putLong(
                        KEY_FIRST_SEEN,
                        System.currentTimeMillis()
                    )
                    .putInt(
                        KEY_TARGET_VERSION,
                        serverVersion
                    )
                    .putString(
                        KEY_APK_URL,
                        apkUrl
                    )
                    .apply();

                firstSeen =
                    preferences.getLong(KEY_FIRST_SEEN, 0);

            } else {

                preferences.edit()
                    .putString(KEY_APK_URL, apkUrl)
                    .apply();
            }

            long elapsed =
                System.currentTimeMillis() - firstSeen;

            if (elapsed >= DELAI_MISE_A_JOUR) {
                showUpdateLock();
            } else if (!locked) {
                showUpdateDialog(serverVersion, apkUrl);
            }
        }
    }

    private void showUpdateDialog(
        int version,
        String apkUrl
    ) {

        if (isFinishing() || locked) {
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("Nouvelle version disponible")
            .setMessage(
                "La version " + version +
                " de JOE LIKE est disponible.\n\n" +
                "Tu peux continuer à utiliser l'application " +
                "pendant 5 jours avant la mise à jour obligatoire."
            )
            .setCancelable(false)
            .setPositiveButton(
                "Mettre à jour",
                (dialog, which) -> openDownload(apkUrl)
            )
            .setNegativeButton(
                "Plus tard",
                (dialog, which) -> dialog.dismiss()
            )
            .show();
    }

    private void showUpdateLock() {

        if (locked) {
            return;
        }

        locked = true;

        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        root.removeAllViews();
        root.setBackgroundColor(Color.rgb(11, 31, 75));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(32, 32, 32, 32);

        TextView title = new TextView(this);
        title.setText("JOE LIKE");
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);

        TextView message = new TextView(this);
        message.setText(
            "MISE À JOUR OBLIGATOIRE\n\n" +
            "Le délai de 5 jours est terminé.\n\n" +
            "Pour continuer à écouter la musique et " +
            "utiliser toutes les fonctionnalités, " +
            "installe la nouvelle version de JOE LIKE."
        );
        message.setTextColor(Color.WHITE);
        message.setTextSize(17);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 30, 0, 30);

        Button download = new Button(this);
        download.setText("TÉLÉCHARGER LA MISE À JOUR");

        download.setOnClickListener(v -> {
            String apkUrl = preferences.getString(
                KEY_APK_URL,
                "https://github.com/AgisheMossi/joe-like/releases/latest/download/app-release.apk"
            );

            openDownload(apkUrl);
        });

        Button retry = new Button(this);
        retry.setText("VÉRIFIER À NOUVEAU");
        retry.setOnClickListener(v -> checkForUpdates());

        page.addView(title);
        page.addView(message);
        page.addView(download);
        page.addView(retry);

        root.addView(page);
    }

    private void openDownload(String apkUrl) {

        try {
            Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(apkUrl)
            );

            startActivity(intent);

        } catch (Exception e) {

            new AlertDialog.Builder(this)
                .setTitle("Téléchargement impossible")
                .setMessage(
                    "Vérifie ta connexion Internet et réessaie."
                )
                .setPositiveButton("OK", null)
                .show();
        }
    }

    private void clearPendingUpdate() {

        preferences.edit()
            .remove(KEY_FIRST_SEEN)
            .remove(KEY_TARGET_VERSION)
            .remove(KEY_APK_URL)
            .apply();
    }

    @Override
    public void onBackPressed() {

        if (locked) {
            return;
        }

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
