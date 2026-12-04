package com.joelike.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AccountAuthManager {

    private final Activity activity;
    private final FirebaseAuth auth;

    public AccountAuthManager(Activity activity) {
        this.activity = activity;
        this.auth = FirebaseAuth.getInstance();
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isConnected() {
        return auth.getCurrentUser() != null;
    }

    // Afficher uniquement les informations du compte connecté.
    public void showAccountDialog() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            requireLogin();
            return;
        }

        String email = user.getEmail();

        if (email == null || email.trim().isEmpty()) {
            email = "Compte Google connecté";
        }

        new AlertDialog.Builder(activity)
            .setTitle("Mon compte JOE LIKE")
            .setMessage(
                "Compte connecté :\n\n" + email
            )
            .setPositiveButton(
                "Déconnexion",
                (dialog, which) -> signOut()
            )
            .setNegativeButton("Fermer", null)
            .show();
    }

    // Déconnexion et retour obligatoire à LoginActivity.
    private void signOut() {

        auth.signOut();

        Toast.makeText(
            activity,
            "Déconnexion effectuée.",
            Toast.LENGTH_SHORT
        ).show();

        if (activity instanceof MainActivity) {
            ((MainActivity) activity).onUserSignedOut();
        }
    }

    // Empêcher tout accès sans session Firebase.
    private void requireLogin() {

        if (activity instanceof MainActivity) {
            ((MainActivity) activity).onUserSignedOut();
        }
    }
}
