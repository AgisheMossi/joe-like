package com.joelike.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.JavascriptInterface;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;
import org.json.JSONArray;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MainActivity extends Activity {

    private static final String SITE_URL =
        "file:///android_asset/joelike/index.html";

    private static final String VERSION_URL =
        "https://joe-like.web.app/version.json";

    private static final String SITE_WEB =
        "https://joe-like.web.app/";

    private static final String PHOTOS_URL =
        "https://joe-like.web.app/photos.json";

    private static final String PREFS =
        "joelike_update_settings";

    private static final String KEY_DOWNLOAD_ID =
        "joelike_download_id";

    private static final String KEY_TARGET_VERSION =
        "joelike_target_version";

    private static final String KEY_APK_URL =
        "joelike_apk_url";

    private static final int REQUEST_NOTIFICATION_PERMISSION = 701;
    private static final int REQUEST_LOGIN = 702;

    private static final String NOTIFICATION_PREFS =
        "joelike_notification_settings";

    private static final String KEY_NOTIFICATION_ASKED =
        "notification_permission_asked";

    private static final String NOTIFICATION_CHANNEL_ID =
        "joelike_updates";

    private WebView webView;
    private FrameLayout root;
    private SharedPreferences preferences;
    private DownloadManager downloadManager;

    // Gestionnaire de connexion Firebase
    private AccountAuthManager accountAuthManager;

    private boolean receiverRegistered = false;
    private boolean installIntentLaunched = false;
    private boolean waitingForInstallPermission = false;

    // Contrôle de l'accès à l'application
    private boolean loginActivityOpen = false;
    private boolean appUnlocked = false;

    private final BroadcastReceiver downloadReceiver =
        new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                long completedId = intent.getLongExtra(
                    DownloadManager.EXTRA_DOWNLOAD_ID, -1
                );

                long savedId = preferences.getLong(
                    KEY_DOWNLOAD_ID, -1
                );

                if (completedId == savedId) {
                    checkDownloadedFile();
                }
            }
        };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);

        downloadManager = (DownloadManager)
            getSystemService(DOWNLOAD_SERVICE);

        // Initialiser l'authentification avant le WebView
        accountAuthManager = new AccountAuthManager(this);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(11, 31, 75));
        setContentView(root);

        // L'application ne s'ouvre qu'après une authentification Firebase.
        openAppOrRequireLogin();

        createNotificationChannel();
        requestNotificationPermissionIfNeeded();
        subscribeToNotifications();
        registerDownloadReceiver();
        checkForUpdates();
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Actualités JOE LIKE",
                NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                "Nouvelles chansons, photos, concerts et mises à jour"
            );

            NotificationManager manager =
                getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            SharedPreferences notificationPrefs =
                getSharedPreferences(NOTIFICATION_PREFS, MODE_PRIVATE);

            boolean alreadyAsked = notificationPrefs.getBoolean(
                KEY_NOTIFICATION_ASKED, false
            );

            if (!alreadyAsked) {

                notificationPrefs.edit()
                    .putBoolean(KEY_NOTIFICATION_ASKED, true)
                    .apply();

                requestPermissions(
                    new String[]{
                        Manifest.permission.POST_NOTIFICATIONS
                    },
                    REQUEST_NOTIFICATION_PERMISSION
                );
            }
        }
    }

    private void subscribeToNotifications() {

        FirebaseMessaging.getInstance()
            .subscribeToTopic("joelike_all")
            .addOnCompleteListener(task -> {
                if (!task.isSuccessful()) {
                    // Nouvel essai au prochain démarrage.
                }
            });
    }

    // Vérifier la session Firebase avant de charger le contenu.
    private void openAppOrRequireLogin() {

        if (accountAuthManager != null &&
            accountAuthManager.isConnected()) {

            appUnlocked = true;
            createWebView();

        } else {
            launchLoginActivity();
        }
    }

    private void launchLoginActivity() {

        if (loginActivityOpen || isFinishing()) return;

        loginActivityOpen = true;

        Intent intent = new Intent(this, LoginActivity.class);
        startActivityForResult(intent, REQUEST_LOGIN);
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_LOGIN) return;

        loginActivityOpen = false;

        if (resultCode == RESULT_OK &&
            accountAuthManager != null &&
            accountAuthManager.isConnected()) {

            appUnlocked = true;

            if (webView == null) {
                createWebView();
            }

            refreshAccountState();

        } else {
            // Aucun accès sans compte connecté.
            finishAffinity();
        }
    }

    // Appelée dès que l'utilisateur se déconnecte depuis Mon compte.
    public void onUserSignedOut() {

        if (!appUnlocked) return;

        appUnlocked = false;

        if (webView != null) {
            try {
                webView.stopLoading();
                webView.loadUrl("about:blank");
                webView.removeAllViews();
                webView.destroy();
            } catch (Exception ignored) {
                // Le WebView est déjà fermé.
            }

            webView = null;
        }

        if (root != null) {
            root.removeAllViews();
        }

        launchLoginActivity();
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

        webView.addJavascriptInterface(
            new AudioBridge(),
            "JoeLikeAndroid"
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            );
        }

        webView.setBackgroundColor(Color.rgb(11, 31, 75));

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request
            ) {
                return handleNavigation(view, request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                String url
            ) {
                return handleNavigation(view, Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                // Ajouter le bouton de compte uniquement dans l'APK
                injectAccountMenu();
                refreshAccountState();
            }
        });

        webView.setWebChromeClient(new WebChromeClient());

        root.removeAllViews();
        root.addView(webView);
        webView.loadUrl(SITE_URL);
    }

    // Ajouter le bouton Mon compte dans le menu Android
    private void injectAccountMenu() {

        if (webView == null) return;

        String script =
            "(function(){" +
                "var menu=document.getElementById('menu');" +
                "if(!menu)return;" +
                "if(document.getElementById('mAccount'))return;" +

                "var b=document.createElement('button');" +
                "b.type='button';" +
                "b.className='it';" +
                "b.id='mAccount';" +
                "b.setAttribute('role','menuitem');" +
                "b.textContent='Mon compte';" +

                "b.addEventListener('click',function(){" +
                    "if(window.JoeLikeAndroid&&" +
                    "window.JoeLikeAndroid.openAccountDialog){" +
                        "window.JoeLikeAndroid.openAccountDialog();" +
                    "}" +
                "});" +

                "menu.insertBefore(b,menu.firstChild);" +
            "})();";

        webView.evaluateJavascript(script, null);
    }

    // Actualiser l'état de connexion dans l'interface Android
    public void refreshAccountState() {

        if (webView == null || accountAuthManager == null) return;

        boolean connected = accountAuthManager.isConnected();

        // Une déconnexion doit immédiatement verrouiller l'application.
        if (!connected && appUnlocked) {
            onUserSignedOut();
            return;
        }

        String email = "";

        if (connected && accountAuthManager.getCurrentUser() != null) {
            email = accountAuthManager.getCurrentUser().getEmail();

            if (email == null) email = "";
        }

        String safeEmail = JSONObject.quote(email);

        String script =
            "(function(){" +
                "var b=document.getElementById('mAccount');" +
                "if(b){" +
                    "b.textContent=" +
                    (connected
                        ? "'Mon compte · ' + " + safeEmail
                        : "'Connexion requise'") +
                    ";" +
                "}" +

                "window.dispatchEvent(new CustomEvent(" +
                    "'joelike:account-state'," +
                    "{detail:{connected:" + connected +
                    ",email:" + safeEmail + "}}" +
                "));" +
            "})();";

        webView.evaluateJavascript(script, null);
    }

    private class AudioBridge {

        @JavascriptInterface
        public void onAudioPlay() {
            runOnUiThread(() -> {
                Intent intent = new Intent(
                    MainActivity.this,
                    BackgroundPlaybackService.class
                );

                intent.setAction(
                    BackgroundPlaybackService.ACTION_START
                );

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent);
                } else {
                    startService(intent);
                }
            });
        }

        @JavascriptInterface
        public void onAudioPause() {
            runOnUiThread(() -> {
                Intent intent = new Intent(
                    MainActivity.this,
                    BackgroundPlaybackService.class
                );

                intent.setAction(
                    BackgroundPlaybackService.ACTION_STOP
                );

                startService(intent);
            });
        }

        @JavascriptInterface
        public void downloadPhoto(String filename) {
            runOnUiThread(() -> startPhotoDownload(filename));
        }

        @JavascriptInterface
        public void loadRemotePhotos() {
            fetchRemotePhotos();
        }

        // Ouvrir la fenêtre de connexion native Android
        @JavascriptInterface
        public void openAccountDialog() {
            runOnUiThread(() -> {
                if (accountAuthManager != null) {
                    accountAuthManager.showAccountDialog();
                }
            });
        }
    }

    // Récupération de la liste des photos depuis Firebase
    private void fetchRemotePhotos() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                    PHOTOS_URL + "?v=" + System.currentTimeMillis()
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setUseCaches(false);
                connection.connect();

                if (connection.getResponseCode() != 200) return;

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONArray photos = new JSONArray(response.toString());
                JSONArray validPhotos = new JSONArray();

                for (int i = 0; i < photos.length(); i++) {

                    String name = photos.optString(i, "");

                    if (name.matches("photo-[0-9]+\\.jpg")) {
                        validPhotos.put(name);
                    }
                }

                runOnUiThread(() -> {

                    if (webView != null) {

                        webView.evaluateJavascript(
                            "if(window.joeLikeApplyRemotePhotos){" +
                            "window.joeLikeApplyRemotePhotos(" +
                            validPhotos.toString() +
                            ");}",
                            null
                        );
                    }
                });

            } catch (Exception e) {
                // La galerie locale reste disponible en cas d'erreur.
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // Téléchargement des photos
    private void startPhotoDownload(String filename) {

        if (filename == null ||
            !filename.matches("photo-[0-9]+\\.jpg")) {

            Toast.makeText(
                this,
                "Photo non autorisée.",
                Toast.LENGTH_SHORT
            ).show();

            return;
        }

        try {
            Uri photoUri = Uri.parse(SITE_WEB + filename);

            DownloadManager.Request request =
                new DownloadManager.Request(photoUri);

            request.setTitle("JOE LIKE - " + filename);
            request.setDescription("Téléchargement de la photo");
            request.setMimeType("image/jpeg");

            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);

            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_PICTURES,
                "JOE LIKE/" + filename
            );

            downloadManager.enqueue(request);

            Toast.makeText(
                this,
                "Téléchargement lancé. Consulte tes notifications.",
                Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                this,
                "Impossible de télécharger cette photo.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private boolean handleNavigation(WebView view, Uri uri) {

        if (uri == null) return true;

        String scheme = uri.getScheme();
        String host = uri.getHost();
        String path = uri.getPath();

        if ("file".equalsIgnoreCase(scheme)) {

            if (path != null && path.endsWith("/presse.html")) {
                view.loadUrl(SITE_WEB + "presse.html");
                return true;
            }

            if (path != null &&
                path.startsWith("/android_asset/joelike/")) {
                return false;
            }

            return true;
        }

        if ("https".equalsIgnoreCase(scheme) ||
            "http".equalsIgnoreCase(scheme)) {

            if (host != null &&
                (host.equals("joe-like.web.app") ||
                 host.endsWith(".joe-like.web.app"))) {
                return false;
            }
        }

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            // Aucun navigateur compatible.
        }

        return true;
    }

    private void registerDownloadReceiver() {

        IntentFilter filter = new IntentFilter(
            DownloadManager.ACTION_DOWNLOAD_COMPLETE
        );

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                downloadReceiver,
                filter,
                Context.RECEIVER_EXPORTED
            );
        } else {
            registerReceiver(downloadReceiver, filter);
        }

        receiverRegistered = true;
    }

    // Vérification des mises à jour de l'application
    private void checkForUpdates() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(VERSION_URL);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setUseCaches(false);
                connection.connect();

                if (connection.getResponseCode() != 200) return;

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject data = new JSONObject(response.toString());

                int serverVersion = data.getInt("versionCode");
                String apkUrl = data.getString("apkUrl");
                int installedVersion = getInstalledVersion();

                runOnUiThread(() -> processUpdate(
                    serverVersion, installedVersion, apkUrl
                ));

            } catch (Exception e) {
                // Une connexion indisponible ne bloque pas l'application.
            } finally {
                if (connection != null) connection.disconnect();
            }

        }).start();
    }

    private int getInstalledVersion() {

        try {
            android.content.pm.PackageInfo info =
                getPackageManager().getPackageInfo(getPackageName(), 0);

            if (Build.VERSION.SDK_INT >= 28) {
                return (int) info.getLongVersionCode();
            }

            return info.versionCode;

        } catch (Exception e) {
            return 0;
        }
    }

    private void processUpdate(
        int serverVersion,
        int installedVersion,
        String apkUrl
    ) {

        if (serverVersion <= installedVersion) {
            clearUpdateData();
            return;
        }

        Uri parsedUrl = Uri.parse(apkUrl);

        if (!"https".equalsIgnoreCase(parsedUrl.getScheme())) return;

        preferences.edit()
            .putInt(KEY_TARGET_VERSION, serverVersion)
            .putString(KEY_APK_URL, apkUrl)
            .apply();

        startOrResumeDownload(apkUrl, serverVersion);
    }

    private void startOrResumeDownload(String apkUrl, int version) {

        long savedId = preferences.getLong(KEY_DOWNLOAD_ID, -1);

        if (savedId != -1) {

            int status = getDownloadStatus(savedId);

            if (status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PAUSED) {
                return;
            }

            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                checkDownloadedFile();
                return;
            }

            downloadManager.remove(savedId);
        }

        try {
            DownloadManager.Request request =
                new DownloadManager.Request(Uri.parse(apkUrl));

            request.setTitle("Mise à jour JOE LIKE");
            request.setDescription(
                "Téléchargement automatique de la version " + version
            );

            request.setMimeType(
                "application/vnd.android.package-archive"
            );

            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);

            request.setDestinationInExternalFilesDir(
                this,
                Environment.DIRECTORY_DOWNLOADS,
                "joelike-update.apk"
            );

            long downloadId = downloadManager.enqueue(request);

            preferences.edit()
                .putLong(KEY_DOWNLOAD_ID, downloadId)
                .apply();

            Toast.makeText(
                this,
                "Téléchargement de la mise à jour en cours…",
                Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                this,
                "Impossible de télécharger la mise à jour.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private int getDownloadStatus(long downloadId) {

        try {
            DownloadManager.Query query =
                new DownloadManager.Query();

            query.setFilterById(downloadId);

            android.database.Cursor cursor =
                downloadManager.query(query);

            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        return cursor.getInt(
                            cursor.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_STATUS
                            )
                        );
                    }
                } finally {
                    cursor.close();
                }
            }

        } catch (Exception e) {
            // Téléchargement introuvable.
        }

        return -1;
    }

    private void checkDownloadedFile() {

        long downloadId = preferences.getLong(KEY_DOWNLOAD_ID, -1);

        if (downloadId == -1) return;

        int status = getDownloadStatus(downloadId);

        if (status == DownloadManager.STATUS_SUCCESSFUL) {
            installDownloadedApk();

        } else if (status == DownloadManager.STATUS_FAILED) {

            downloadManager.remove(downloadId);

            preferences.edit()
                .remove(KEY_DOWNLOAD_ID)
                .apply();

            Toast.makeText(
                this,
                "Le téléchargement a échoué. Réessaie.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private void installDownloadedApk() {

        if (installIntentLaunched) return;

        long downloadId = preferences.getLong(KEY_DOWNLOAD_ID, -1);
        if (downloadId == -1) return;

        Uri apkUri =
            downloadManager.getUriForDownloadedFile(downloadId);

        if (apkUri == null) return;

        if (Build.VERSION.SDK_INT >= 26 &&
            !getPackageManager().canRequestPackageInstalls()) {

            waitingForInstallPermission = true;

            new AlertDialog.Builder(this)
                .setTitle("Autoriser l'installation")
                .setMessage(
                    "Pour installer la nouvelle version de JOE LIKE, " +
                    "autorise cette application à installer des APK."
                )
                .setCancelable(false)
                .setPositiveButton("Continuer", (dialog, which) -> {
                    try {
                        Intent settingsIntent = new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + getPackageName())
                        );

                        startActivity(settingsIntent);

                    } catch (Exception e) {
                        waitingForInstallPermission = false;
                    }
                })
                .setNegativeButton("Plus tard", (dialog, which) -> {
                    waitingForInstallPermission = false;
                })
                .show();

            return;
        }

        try {
            Intent installIntent = new Intent(Intent.ACTION_VIEW);

            installIntent.setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            );

            installIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            installIntentLaunched = true;
            startActivity(installIntent);

        } catch (Exception e) {

            installIntentLaunched = false;

            Toast.makeText(
                this,
                "Impossible d'ouvrir l'installation.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private void clearUpdateData() {

        long downloadId = preferences.getLong(KEY_DOWNLOAD_ID, -1);

        if (downloadId != -1) {
            downloadManager.remove(downloadId);
        }

        preferences.edit()
            .remove(KEY_DOWNLOAD_ID)
            .remove(KEY_TARGET_VERSION)
            .remove(KEY_APK_URL)
            .apply();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (waitingForInstallPermission) {

            waitingForInstallPermission = false;

            if (Build.VERSION.SDK_INT >= 26 &&
                getPackageManager().canRequestPackageInstalls()) {
                installDownloadedApk();
            }
        }

        // Ne jamais recréer le WebView si la session a été fermée.
        if (appUnlocked && accountAuthManager != null &&
            !accountAuthManager.isConnected()) {
            onUserSignedOut();
            return;
        }

        refreshAccountState();
    }

    @Override
    protected void onDestroy() {

        if (receiverRegistered) {
            try {
                unregisterReceiver(downloadReceiver);
            } catch (Exception e) {
                // Déjà désenregistré.
            }
        }

        super.onDestroy();
    }

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
