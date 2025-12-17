package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.example.eldra.MainActivity;
import com.example.eldra.data.AppDatabase;
import com.example.eldra.util.SessionManager;
import com.example.eldra.data.model.User;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eldra.R;
import com.example.eldra.data.AuthRepository;
import com.example.eldra.util.PermissionHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private AuthRepository repo;
    private FirebaseAuth firebaseAuth;
    private boolean resendMode = false;
    private SessionManager sessionManager;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        repo = new AuthRepository();
        firebaseAuth = FirebaseAuth.getInstance();
        sessionManager = new SessionManager(this);

        TextInputEditText etEmail = findViewById(R.id.etEmail);
        TextInputEditText etPassword = findViewById(R.id.etPassword);
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnCreateAccount = findViewById(R.id.btnCreateAccount);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null && currentUser.isEmailVerified()) {
            repo.getUserProfile(currentUser.getUid()).addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String role = doc.getString("role");
                    goToDashboard(role);
                }
            });
        }

        btnLogin.setOnClickListener(v -> {
            if (resendMode) {
                FirebaseUser user = firebaseAuth.getCurrentUser();
                if (user != null && !user.isEmailVerified()) {
                    user.sendEmailVerification()
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Verification email resent.", Toast.LENGTH_SHORT).show();
                                btnLogin.setText("Login");
                                resendMode = false;
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Failed to resend: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
                return;
            }

            String email = String.valueOf(etEmail.getText()).trim();
            String password = String.valueOf(etPassword.getText());

            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            repo.signIn(email, password).addOnSuccessListener(authResult -> {
                FirebaseUser user = firebaseAuth.getCurrentUser();
                if (user != null && user.isEmailVerified()) {
                    repo.getUserProfile(user.getUid()).addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String role = doc.getString("role");
                            goToDashboard(role);
                        } else {
                            Toast.makeText(this, "User profile not found", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toast.makeText(this, "Email not verified. Tap to resend.", Toast.LENGTH_LONG).show();
                    btnLogin.setText("Resend Email");
                    resendMode = true;
                }
            }).addOnFailureListener(e ->
                    Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        btnCreateAccount.setOnClickListener(v -> {
            Intent i = new Intent(this, SignUpRoleActivity.class);
            startActivity(i);
        });

        tvForgotPassword.setOnClickListener(v -> {
            String email = String.valueOf(etEmail.getText()).trim();
            if (TextUtils.isEmpty(email)) {
                Toast.makeText(this, "Enter your email to reset password", Toast.LENGTH_SHORT).show();
                return;
            }

            firebaseAuth.sendPasswordResetEmail(email)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(this, "Reset link sent to your email", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });
    }

    private void goToDashboard(String role) {
        if (!PermissionHelper.hasLocationPermission(this)) {
            PermissionHelper.requestLocationPermission(this);
        }

        // Récupérer le nom complet depuis Firebase
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser != null) {
            repo.getUserProfile(firebaseUser.getUid()).addOnSuccessListener(doc -> {
                String firstName = doc.getString("firstName");
                String lastName = doc.getString("lastName");
                String email = doc.getString("email");
                String fullName = firstName + " " + lastName;

                // ✅ NOUVEAU : Sauvegarder l'utilisateur dans Room
                sauvegarderUtilisateurDansRoom(firebaseUser.getUid(), firstName, lastName, email, role);

                // Sauvegarder la session
                sessionManager.createLoginSession(firebaseUser.getUid(), role, fullName);

                // Aller vers MainActivity
                Intent i = new Intent(this, MainActivity.class);
                startActivity(i);
                finish();
            });
        }

    }
    /**
     * Sauvegarder l'utilisateur dans Room (base SQLite locale)
     * Nécessaire pour que les Foreign Keys fonctionnent
     */
    private void sauvegarderUtilisateurDansRoom(String userId, String firstName,
                                                String lastName, String email, String role) {
        // Créer l'objet User pour Room
        User user = new User();
        user.userId = userId;
        user.firstName = firstName;
        user.lastName = lastName;
        user.email = email;
        user.role = role;

        // Sauvegarder dans Room (thread background obligatoire)
        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
                db.userDao().insert(user);
                Log.d("LoginActivity", "👤 Utilisateur sauvegardé dans Room: " + userId);
            } catch (Exception e) {
                Log.e("LoginActivity", "❌ Erreur sauvegarde User dans Room", e);
            }
        }).start();
    }
}