package com.joelike.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.Executor;

public class AccountAuthManager {

    private final Activity activity;
    private final FirebaseAuth auth;
    private final CredentialManager credentialManager;
    private final Executor mainExecutor;

    public AccountAuthManager(Activity activity) {
        this.activity = activity;
        this.auth = FirebaseAuth.getInstance();
        this.credentialManager = CredentialManager.create(activity);
        this.mainExecutor = activity.getMainExecutor();
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isConnected() {
        return auth.getCurrentUser() != null;
    }

    public void showAccountDialog() {

        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            showConnectedDialog(user);
        } else {
            showLoginDialog();
        }
    }

    private void showLoginDialog() {

        String[] choices = {
            "Se connecter avec e-mail",
            "Continuer avec Google",
            "Continuer en mode invité"
        };

        new AlertDialog.Builder(activity)
            .setTitle("JOE LIKE - Mon compte")
            .setItems(choices, (dialog, which) -> {

                if (which == 0) {
                    showEmailLoginDialog();
                } else if (which == 1) {
                    signInWithGoogle();
                } else {
                    Toast.makeText(
                        activity,
                        "Tu utilises JOE LIKE en mode invité.",
                        Toast.LENGTH_SHORT
                    ).show();
                }
            })
            .setNegativeButton("Fermer", null)
            .show();
    }

    private void showEmailLoginDialog() {

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (20 *
            activity.getResources().getDisplayMetrics().density);

        layout.setPadding(padding, padding, padding, 0);

        EditText emailInput = new EditText(activity);
        emailInput.setHint("Adresse e-mail");
        emailInput.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        EditText passwordInput = new EditText(activity);
        passwordInput.setHint("Mot de passe");
        passwordInput.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        layout.addView(emailInput);
        layout.addView(passwordInput);

        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Connexion par e-mail")
            .setView(layout)
            .setPositiveButton("Se connecter", null)
            .setNeutralButton("Mot de passe oublié", null)
            .setNegativeButton("Annuler", null)
            .create();

        dialog.setOnShowListener(ignored -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {

                    String email = emailInput.getText()
                        .toString().trim();

                    String password = passwordInput.getText()
                        .toString();

                    if (email.isEmpty() || password.isEmpty()) {
                        showMessage("Remplis l'e-mail et le mot de passe.");
                        return;
                    }

                    signInWithEmail(email, password, dialog);
                });

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(view -> {

                    String email = emailInput.getText()
                        .toString().trim();

                    if (email.isEmpty()) {
                        showMessage("Entre d'abord ton adresse e-mail.");
                        return;
                    }

                    resetPassword(email);
                });
        });

        dialog.show();
    }

    private void signInWithEmail(
        String email,
        String password,
        AlertDialog dialog
    ) {

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(activity, task -> {

                if (task.isSuccessful()) {
                    dialog.dismiss();
                    showMessage("Connexion réussie.");
                    notifyWebApp();
                } else {
                    showMessage(
                        "Connexion impossible. Vérifie tes identifiants."
                    );
                }
            });
    }

    private void resetPassword(String email) {

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener(activity, task -> {

                if (task.isSuccessful()) {
                    showMessage(
                        "Si cette adresse est enregistrée, " +
                        "un e-mail de réinitialisation sera envoyé."
                    );
                } else {
                    showMessage(
                        "Impossible d'envoyer le lien. Vérifie l'adresse."
                    );
                }
            });
    }

    public void signInWithGoogle() {

        try {

            GetGoogleIdOption googleOption =
                new GetGoogleIdOption.Builder()
                    .setServerClientId(
                        activity.getString(
                            com.joelike.app.R.string.default_web_client_id
                        )
                    )
                    .setFilterByAuthorizedAccounts(false)
                    .build();

            GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build();

            credentialManager.getCredentialAsync(
                activity,
                request,
                null,
                mainExecutor,
                new androidx.credentials.CredentialManagerCallback<
                    GetCredentialResponse,
                    GetCredentialException
                >() {

                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleGoogleCredential(response.getCredential());
                    }

                    @Override
                    public void onError(GetCredentialException error) {
                        showMessage(
                            "Connexion Google annulée ou indisponible."
                        );
                    }
                }
            );

        } catch (Exception error) {
            showMessage("Impossible de démarrer la connexion Google.");
        }
    }

    private void handleGoogleCredential(Credential credential) {

        if (!(credential instanceof CustomCredential)) {
            showMessage("Identifiant Google non reconnu.");
            return;
        }

        CustomCredential custom = (CustomCredential) credential;

        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            .equals(custom.getType())) {

            showMessage("Type de connexion Google non reconnu.");
            return;
        }

        try {

            GoogleIdTokenCredential googleCredential =
                GoogleIdTokenCredential.createFrom(custom.getData());

            AuthCredential firebaseCredential =
                GoogleAuthProvider.getCredential(
                    googleCredential.getIdToken(),
                    null
                );

            auth.signInWithCredential(firebaseCredential)
                .addOnCompleteListener(activity, task -> {

                    if (task.isSuccessful()) {
                        showMessage("Connexion Google réussie.");
                        notifyWebApp();
                    } else {
                        showMessage("La connexion Google a échoué.");
                    }
                });

        } catch (Exception error) {
            showMessage("Impossible de vérifier le compte Google.");
        }
    }

    private void showConnectedDialog(FirebaseUser user) {

        String email = user.getEmail();

        new AlertDialog.Builder(activity)
            .setTitle("Mon compte JOE LIKE")
            .setMessage(
                email == null ? "Compte connecté" : email
            )
            .setPositiveButton("Déconnexion", (dialog, which) -> {
                auth.signOut();
                showMessage("Déconnexion effectuée.");
                notifyWebApp();
            })
            .setNegativeButton("Fermer", null)
            .show();
    }

    private void notifyWebApp() {

        if (activity instanceof MainActivity) {
            ((MainActivity) activity).runOnUiThread(() -> {
                ((MainActivity) activity).refreshAccountState();
            });
        }
    }

    private void showMessage(String message) {
        Toast.makeText(
            activity,
            message,
            Toast.LENGTH_LONG
        ).show();
    }
}
