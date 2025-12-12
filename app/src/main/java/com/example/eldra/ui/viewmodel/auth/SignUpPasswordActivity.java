package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.eldra.R;
import com.example.eldra.data.AuthRepository;
import com.example.eldra.data.model.User;
import com.example.eldra.utils.PermissionHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignUpPasswordActivity extends AppCompatActivity {

    private String role, firstName, lastName, phone, email;
    private AuthRepository repo;
    private static final String TAG = "SignUpPasswordActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup_password);

        repo = new AuthRepository();

        // Retrieve data from previous steps
        role = getIntent().getStringExtra("ROLE");
        firstName = getIntent().getStringExtra("FIRST_NAME");
        lastName = getIntent().getStringExtra("LAST_NAME");
        phone = getIntent().getStringExtra("PHONE");
        email = getIntent().getStringExtra("EMAIL");

        // UI elements
        TextInputEditText etPassword = findViewById(R.id.etPassword);
        TextInputEditText etConfirm = findViewById(R.id.etConfirmPassword);
        MaterialButton btnFinish = findViewById(R.id.btnFinish);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        // Handle "Create Account" button
        btnFinish.setOnClickListener(v -> {
            String pass = String.valueOf(etPassword.getText());
            String confirm = String.valueOf(etConfirm.getText());

            if (TextUtils.isEmpty(pass) || pass.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!pass.equals(confirm)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            // Sign up with Firebase
            repo.signUp(email, pass).addOnSuccessListener(authResult -> {
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                if (firebaseUser == null) {
                    Log.e(TAG, "Firebase user is null after sign up");
                    Toast.makeText(this, "Unexpected error: user not found", Toast.LENGTH_SHORT).show();
                    return;
                }

                String userId = firebaseUser.getUid();
                User user = new User(userId, firstName, lastName, email, role, pass);

                // Save user profile
                repo.saveUserProfile(user)
                        .addOnSuccessListener(task -> runOnUiThread(() -> {
                            Log.d(TAG, "User profile saved successfully");
                            launchSuccessScreen();
                        }))
                        .addOnFailureListener(e -> runOnUiThread(() -> {
                            Log.e(TAG, "Failed to save profile: " + e.getMessage());
                            Toast.makeText(this, "Profile save failed. Redirecting anyway.", Toast.LENGTH_LONG).show();
                            launchSuccessScreen();
                        }));

            }).addOnFailureListener(e -> {
                Log.e(TAG, "Sign up failed: " + e.getMessage());
                Toast.makeText(this, "Sign up failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        });

        // Handle "Back" button
        btnBack.setOnClickListener(v -> finish());
    }

    // Navigate to success screen
    private void launchSuccessScreen() {
        Log.d(TAG, "Launching success screen...");
        Intent i = new Intent(SignUpPasswordActivity.this, SignUpSuccessActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}