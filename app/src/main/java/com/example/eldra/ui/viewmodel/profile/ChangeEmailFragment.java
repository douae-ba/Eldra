package com.example.eldra.ui.viewmodel.profile;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangeEmailFragment extends Fragment {

    private TextView tvCurrentEmail, tvEmailStatus;
    private TextInputEditText etNewEmail, etCurrentPassword;
    private MaterialButton btnSendVerification;

    private FirebaseAuth auth;
    private FirebaseUser user;

    private static final String PREFS_NAME = "email_verification_prefs";
    private static final String KEY_PENDING_VERIFICATION = "pending_verification";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_change_email, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        auth = FirebaseAuth.getInstance();
        user = auth.getCurrentUser();

        tvCurrentEmail = view.findViewById(R.id.tvCurrentEmail);
        tvEmailStatus = view.findViewById(R.id.tvEmailStatus);
        etNewEmail = view.findViewById(R.id.etNewEmail);
        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        btnSendVerification = view.findViewById(R.id.btnSendVerification);

        refreshUserAndUpdateUI();

        etNewEmail.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSendVerification.setEnabled(true);
                btnSendVerification.setText("Envoyer l'e-mail de vérification");
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSendVerification.setOnClickListener(v -> {
            String newEmail = etNewEmail.getText().toString().trim();
            String currentPassword = etCurrentPassword.getText().toString().trim();

            if (TextUtils.isEmpty(newEmail) || !Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(getContext(), "Entrez une adresse e-mail valide", Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(currentPassword)) {
                Toast.makeText(getContext(), "Entrez votre mot de passe actuel", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null && currentUser.getEmail() != null) {
                AuthCredential credential = EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword);

                currentUser.reauthenticate(credential)
                        .addOnSuccessListener(unused -> {
                            currentUser.verifyBeforeUpdateEmail(newEmail)
                                    .addOnSuccessListener(u -> {
                                        Toast.makeText(getContext(), "E-mail de vérification envoyé à " + newEmail + ". Veuillez vérifier pour terminer la mise à jour.", Toast.LENGTH_LONG).show();
                                        btnSendVerification.setText("Renvoyer l'e-mail de vérification");

                                        getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                                .edit()
                                                .putBoolean(KEY_PENDING_VERIFICATION, true)
                                                .apply();
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e("ChangeEmail", "verifyBeforeUpdateEmail failed", e);
                                        Toast.makeText(getContext(), "Échec : " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                                    });
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(getContext(), "Échec de la réauthentification : " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUserAndCheckVerification();
    }

    private void refreshUserAndUpdateUI() {
        FirebaseUser refreshedUser = FirebaseAuth.getInstance().getCurrentUser();
        if (refreshedUser != null) {
            refreshedUser.reload()
                    .addOnSuccessListener(unused -> {
                        tvCurrentEmail.setText(refreshedUser.getEmail());
                        updateEmailStatus(refreshedUser);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("ChangeEmail", "Failed to reload user", e);
                        Toast.makeText(getContext(), "Échec du chargement des informations utilisateur : " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }

    private void refreshUserAndCheckVerification() {
        FirebaseUser refreshedUser = FirebaseAuth.getInstance().getCurrentUser();
        if (refreshedUser != null) {
            refreshedUser.reload()
                    .addOnSuccessListener(unused -> {
                        boolean shouldRedirect = getContext()
                                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                .getBoolean(KEY_PENDING_VERIFICATION, false);

                        if (refreshedUser.isEmailVerified()) {
                            tvEmailStatus.setText("Statut : Vérifié");
                            btnSendVerification.setText("E-mail vérifié");

                            if (shouldRedirect) {
                                Toast.makeText(getContext(), "E-mail vérifié avec succès. Veuillez vous reconnecter.", Toast.LENGTH_LONG).show();

                                getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                        .edit()
                                        .remove(KEY_PENDING_VERIFICATION)
                                        .apply();

                                FirebaseAuth.getInstance().signOut();

                                Intent intent = new Intent(requireContext(), LoginActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                            }
                        } else {
                            tvEmailStatus.setText("Statut : Non vérifié");
                        }
                        tvCurrentEmail.setText(refreshedUser.getEmail());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("ChangeEmail", "Failed to reload user", e);
                        Toast.makeText(getContext(), "Échec de la vérification : " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }

    private void updateEmailStatus(FirebaseUser refreshedUser) {
        if (refreshedUser != null && refreshedUser.isEmailVerified()) {
            tvEmailStatus.setText("Statut : Vérifié");
        } else {
            tvEmailStatus.setText("Statut : Non vérifié");
        }
    }
}