package com.joelike.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageButton;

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
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends Activity {

    private FirebaseAuth auth;
    private CredentialManager credentialManager;
    private EditText emailInput;
    private EditText passwordInput;
    private Button emailButton;
    private Button googleButton;
    private ProgressBar progress;
    private ImageButton passwordVisibilityButton;
    private boolean passwordVisible = false;

    private final int navy = Color.rgb(11, 31, 75);
    private final int yellow = Color.rgb(255, 204, 0);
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
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(navy);
        root.setPadding(dp(28), dp(28), dp(28), dp(28));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView logo = new TextView(this);
        logo.setText("JOE LIKE");
        logo.setTextColor(yellow);
        logo.setTextSize(32);
        logo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);

        TextView heading = new TextView(this);
        heading.setText("Bienvenue");
        heading.setTextColor(white);
        heading.setTextSize(23);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, dp(22), 0, dp(6));

        TextView subtitle = new TextView(this);
        subtitle.setText("Connecte-toi pour accéder à JOE LIKE.");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(24));

        emailInput = new EditText(this);
        emailInput.setSingleLine(true);
        emailInput.setHint("Adresse e-mail");
        emailInput.setTextColor(white);
        emailInput.setHintTextColor(Color.LTGRAY);
        emailInput.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        styleInput(emailInput);

        // Champ mot de passe avec bouton afficher/masquer
        LinearLayout passwordContainer = new LinearLayout(this);
        passwordContainer.setOrientation(LinearLayout.HORIZONTAL);
        passwordContainer.setGravity(Gravity.CENTER_VERTICAL);
        passwordContainer.setBackgroundTintList(null);
        passwordContainer.setBackgroundColor(Color.TRANSPARENT);

        passwordInput = new EditText(this);
        passwordInput.setSingleLine(true);
        passwordInput.setHint("Mot de passe");
        passwordInput.setTextColor(white);
        passwordInput.setHintTextColor(Color.LTGRAY);
        passwordInput.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        passwordInput.setPadding(dp(14), dp(12), dp(8), dp(12));
        passwordInput.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(yellow)
        );

        LinearLayout.LayoutParams passwordParams =
            new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1
            );
        passwordParams.bottomMargin = dp(12);
        passwordInput.setLayoutParams(passwordParams);

        passwordVisibilityButton = new ImageButton(this);
        passwordVisibilityButton.setImageResource(
            android.R.drawable.ic_menu_view
        );
        passwordVisibilityButton.setContentDescription(
            "Afficher le mot de passe"
        );
        passwordVisibilityButton.setBackgroundColor(Color.TRANSPARENT);
        passwordVisibilityButton.setColorFilter(yellow);

        LinearLayout.LayoutParams eyeParams =
            new LinearLayout.LayoutParams(
                dp(48),
                dp(50)
            );
        eyeParams.bottomMargin = dp(12);
        passwordVisibilityButton.setLayoutParams(eyeParams);

        passwordVisibilityButton.setOnClickListener(v ->
            togglePasswordVisibility()
        );

        passwordContainer.addView(passwordInput);
        passwordContainer.addView(passwordVisibilityButton);

        emailButton = makeButton("Se connecter", yellow, navy);
        emailButton.setOnClickListener(v -> signInWithEmail());

        googleButton = makeButton("Continuer avec Google", white, navy);
        googleButton.setOnClickListener(v -> signInWithGoogle());

        TextView forgot = new TextView(this);
        forgot.setText("Mot de passe oublié ?");
        forgot.setTextColor(yellow);
        forgot.setTextSize(14);
        forgot.setGravity(Gravity.CENTER);
        forgot.setPadding(0, dp(18), 0, dp(10));
        forgot.setOnClickListener(v -> resetPassword());

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);

        content.addView(logo);
        content.addView(heading);
        content.addView(subtitle);
        content.addView(emailInput);
        content.addView(passwordContainer);
        content.addView(emailButton);
        content.addView(googleButton);
        content.addView(forgot);
        content.addView(progress);

        root.addView(content, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        setContentView(root);
    }

    private void togglePasswordVisibility() {
        int cursorPosition = passwordInput.getSelectionStart();

        if (passwordVisible) {
            passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            );
            passwordVisibilityButton.setImageResource(
                android.R.drawable.ic_menu_view
            );
            passwordVisibilityButton.setContentDescription(
                "Afficher le mot de passe"
            );
            passwordVisible = false;
        } else {
            passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            );
            passwordVisibilityButton.setImageResource(
                android.R.drawable.ic_menu_view
            );
            passwordVisibilityButton.setContentDescription(
                "Masquer le mot de passe"
            );
            passwordVisible = true;
        }

        passwordInput.setSelection(
            Math.max(0, Math.min(cursorPosition,
                passwordInput.getText().length()))
        );
    }

    private void styleInput(EditText input) {
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(yellow)
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.bottomMargin = dp(12);
        input.setLayoutParams(params);
    }

    private Button makeButton(
        String text,
        int background,
        int foreground
    ) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(foreground);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(background)
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            );

        params.topMargin = dp(8);
        button.setLayoutParams(params);

        return button;
    }

    private void signInWithEmail() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            showMessage("Remplis l'adresse e-mail et le mot de passe.");
            return;
        }

        setLoading(true);

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                setLoading(false);

                if (task.isSuccessful()) {
                    completeLogin();
                } else {
                    showMessage(
                        "Connexion impossible. Vérifie tes identifiants."
                    );
                }
            });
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
                            "Connexion Google annulée ou indisponible."
                        );
                    }
                }
            );

        } catch (Exception error) {
            setLoading(false);
            showMessage(
                "Impossible de démarrer la connexion Google."
            );
        }
    }

    private void handleGoogleCredential(Credential credential) {
        if (!(credential instanceof CustomCredential)) {
            setLoading(false);
            showMessage("Identifiant Google non reconnu.");
            return;
        }

        CustomCredential custom = (CustomCredential) credential;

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
                            "La connexion Google a échoué."
                        );
                    }
                });

        } catch (Exception error) {
            setLoading(false);
            showMessage(
                "Impossible de vérifier le compte Google."
            );
        }
    }

    private void resetPassword() {
        String email = emailInput.getText().toString().trim();

        if (email.isEmpty()) {
            showMessage("Entre d'abord ton adresse e-mail.");
            return;
        }

        setLoading(true);

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener(this, task -> {
                setLoading(false);

                if (task.isSuccessful()) {
                    showMessage(
                        "E-mail de réinitialisation envoyé si le compte existe."
                    );
                } else {
                    showMessage(
                        "Impossible d'envoyer le lien. Vérifie l'adresse."
                    );
                }
            });
    }

    private void setLoading(boolean loading) {
        if (progress != null) {
            progress.setVisibility(
                loading ? View.VISIBLE : View.GONE
            );
        }

        if (emailButton != null) {
            emailButton.setEnabled(!loading);
        }

        if (googleButton != null) {
            googleButton.setEnabled(!loading);
        }

        if (passwordVisibilityButton != null) {
            passwordVisibilityButton.setEnabled(!loading);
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
            value * getResources().getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }
}
