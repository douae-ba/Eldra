package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.airbnb.lottie.LottieAnimationView;
import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignUpSuccessActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private TextView tvSuccessMessage, tvVerifyPrompt;
    private MaterialButton btnResendVerification, btnGoToLogin;
    private View buttonRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup_success);

        firebaseAuth = FirebaseAuth.getInstance();

        tvSuccessMessage = findViewById(R.id.tvSuccessMessage);
        tvVerifyPrompt = findViewById(R.id.tvVerifyPrompt);
        btnResendVerification = findViewById(R.id.btnResendVerification);
        btnGoToLogin = findViewById(R.id.btnGoToLogin);
        buttonRow = findViewById(R.id.buttonRow);

        // Animate success message and buttons after Lottie
        LottieAnimationView successAnimation = findViewById(R.id.successAnimation);
        successAnimation.postDelayed(() -> {
            fadeIn(tvSuccessMessage);
            fadeIn(tvVerifyPrompt);
            fadeIn(buttonRow);
        }, 1200);

        btnGoToLogin.setOnClickListener(v -> {
            Intent i = new Intent(SignUpSuccessActivity.this, LoginActivity.class);
            startActivity(i);
            finish();
        });

        btnResendVerification.setOnClickListener(v -> {
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null && !user.isEmailVerified()) {
                user.sendEmailVerification()
                        .addOnSuccessListener(unused ->
                                Toast.makeText(this, "Verification email resent.", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Failed to resend: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            } else {
                Toast.makeText(this, "Email already verified or user not found.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fadeIn(View view) {
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate().alpha(1f).setDuration(600).start();
    }
}