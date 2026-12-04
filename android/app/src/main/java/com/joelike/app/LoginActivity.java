package com.joelike.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends Activity {

    private FirebaseAuth auth;
    private CredentialManager credentialManager;

    private Button googleButton;
    private ProgressBar progress;

    private final int navy = Color.rgb(11, 31, 75);
    private final int pink = Color.rgb(255, 46, 136);
    private final int white = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        credentialManager = CredentialManager.create(this);

        if (auth.getCurrentUser() != null) {
            completeLogin();
            return;
        }

        buildLoginPage();
    }

    private void buildLoginPage() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(navy);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(30), dp(28), dp(30));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        // Logo officiel JOE LIKE
        ImageView logoImage = new ImageView(this);
        logoImage.setImageResource(R.drawable.photo_01);
        logoImage.setContentDescription("Logo officiel JOE LIKE");
        logoImage.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams imageParams =
            new LinearLayout.LayoutParams(dp(120), dp(120));

        imageParams.bottomMargin = dp(20);
        logoImage.setLayoutParams(imageParams);

        // Nom JOE LIKE
        TextView logoText = new TextView(this);

        SpannableString brand =
            new SpannableString("JOE LIKE");

        brand.setSpan(
            new ForegroundColorSpan(white),
            0,
            3,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        brand.setSpan(
            new ForegroundColorSpan(pink),
            4,
            8,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        logoText.setText(brand);
        logoText.setTextSize(32);
        logoText.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logoText.setGravity(Gravity.CENTER);

        TextView official = new TextView(this);
        official.setText("APPLICATION OFFICIELLE");
        official.setTextColor(Color.LTGRAY);
        official.setTextSize(11);
        official.setLetterSpacing(0.12f);
        official.setGravity(Gravity.CENTER);
        official.setPadding(0, dp(5), 0, dp(30));

        TextView heading = new TextView(this);
        heading.setText("Bienvenue");
        heading.setTextColor(white);
        heading.setTextSize(24);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 0, 0, dp(10));

        TextView subtitle = new TextView(this);
        subtitle.setText(
            "Connecte-toi avec ton compte Google " +
            "pour accéder à JOE LIKE."
        );
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(28));

        // Bouton Google rose vif avec logo officiel multicolore.
        googleButton = new Button(this);
        googleButton.setText("Continuer avec Google");
        googleButton.setTextColor(Color.WHITE);
        googleButton.setTextSize(16);
        googleButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        googleButton.setAllCaps(false);

        googleButton.setCompoundDrawablesWithIntrinsicBounds(
            R.drawable.google_logo, 0, 0, 0
        );

        googleButton.setCompoundDrawablePadding(dp(12));

        googleButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(pink)
        );

        LinearLayout.LayoutParams buttonParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            );

        googleButton.setLayoutParams(buttonParams);
        googleButton.setOnClickListener(v -> signInWithGoogle());

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);

        LinearLayout.LayoutParams progressParams =
            new LinearLayout.LayoutParams(dp(42), dp(42));

        progressParams.topMargin = dp(22);
        progress.setLayoutParams(progressParams);

        TextView footer = new TextView(this);
        footer.setText("Connexion sécurisée avec Google");
        footer.setTextColor(Color.LTGRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(24), 0, 0);

        content.addView(logoImage);
        content.addView(logoText);
        content.addView(official);
        content.addView(heading);
        content.addView(subtitle);
        content.addView(googleButton);
        content.addView(progress);
        content.addView(footer);

        root.addView(
            content,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        );

        scroll.addView(root);
        setContentView(scroll);
    }

    private void signInWithGoogle() {

        setLoading(true);

        try {

            GetGoogleIdOption option =
                new GetGoogleIdOption.Builder()
                    .setServerClientId(
                        getString(R.string.default_web_client_id)
                    )
                    .setFilterByAuthorizedAccounts(false)
                    .build();

            GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build();

            credentialManager.getCredentialAsync(
                this,
                request,
                null,
                getMainExecutor(),

                new androidx.credentials.CredentialManagerCallback<
                    GetCredentialResponse,
                    GetCredentialException
                >() {

                    @Override
                    public void onResult(
                        GetCredentialResponse response
                    ) {
                        handleGoogleCredential(
                            response.getCredential()
                        );
                    }

                    @Override
                    public void onError(
                        GetCredentialException error
                    ) {
                        setLoading(false);

                        showMessage(
                            "Connexion Google : " +
                            error.getType()
                        );
                    }
                }
            );

        } catch (Exception error) {

            setLoading(false);

            showMessage(
                "Erreur Google : " +
                error.getClass().getSimpleName()
            );
        }
    }

    private void handleGoogleCredential(
        Credential credential
    ) {

        if (!(credential instanceof CustomCredential)) {

            setLoading(false);
            showMessage("Identifiant Google non reconnu.");
            return;
        }

        CustomCredential custom =
            (CustomCredential) credential;

        if (!GoogleIdTokenCredential
            .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            .equals(custom.getType())) {

            setLoading(false);
            showMessage("Type de connexion Google non reconnu.");
            return;
        }

        try {

            GoogleIdTokenCredential googleCredential =
                GoogleIdTokenCredential.createFrom(
                    custom.getData()
                );

            AuthCredential firebaseCredential =
                GoogleAuthProvider.getCredential(
                    googleCredential.getIdToken(),
                    null
                );

            auth.signInWithCredential(firebaseCredential)
                .addOnCompleteListener(this, task -> {

                    setLoading(false);

                    if (task.isSuccessful()) {

                        completeLogin();

                    } else {

                        showMessage(
                            getAuthErrorMessage(
                                task.getException()
                            )
                        );
                    }
                });

        } catch (Exception error) {

            setLoading(false);

            showMessage(
                "Vérification Google impossible : " +
                error.getClass().getSimpleName()
            );
        }
    }

    private String getAuthErrorMessage(Exception exception) {

        if (exception instanceof FirebaseAuthException) {

            String code =
                ((FirebaseAuthException) exception).getErrorCode();

            switch (code) {

                case "ERROR_USER_DISABLED":
                    return "Ce compte a été désactivé.";

                case "ERROR_TOO_MANY_REQUESTS":
                    return "Trop de tentatives. Réessaie plus tard.";

                case "ERROR_NETWORK_REQUEST_FAILED":
                    return "Vérifie ta connexion Internet.";

                case "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL":
                    return "Ce compte utilise une autre méthode de connexion.";

                default:
                    return "Erreur Firebase : " + code;
            }
        }

        return "Connexion impossible. Réessaie.";
    }

    private void setLoading(boolean loading) {

        if (progress != null) {
            progress.setVisibility(
                loading ? View.VISIBLE : View.GONE
            );
        }

        if (googleButton != null) {
            googleButton.setEnabled(!loading);
            googleButton.setAlpha(loading ? 0.6f : 1f);
        }
    }

    private void completeLogin() {

        setResult(RESULT_OK);
        finish();
    }

    private void showMessage(String message) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show();
    }

    private int dp(int value) {

        return (int) (
            value *
            getResources().getDisplayMetrics().density +
            0.5f
        );
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }
}
