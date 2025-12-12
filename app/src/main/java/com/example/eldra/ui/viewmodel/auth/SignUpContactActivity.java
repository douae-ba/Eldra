package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SignUpContactActivity extends AppCompatActivity {

    private String role, firstName, lastName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup_contact);

        role = getIntent().getStringExtra("ROLE");
        firstName = getIntent().getStringExtra("FIRST_NAME");
        lastName = getIntent().getStringExtra("LAST_NAME");

        TextInputEditText etPhone = findViewById(R.id.etPhone);
        TextInputEditText etEmail = findViewById(R.id.etEmail);
        MaterialButton btnNext = findViewById(R.id.btnNext);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        btnNext.setOnClickListener(v -> {
            String phone = String.valueOf(etPhone.getText()).trim();
            String email = String.valueOf(etEmail.getText()).trim();

            if (TextUtils.isEmpty(phone)) {
                Toast.makeText(this, "Please enter your phone number", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Invalid email address", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent i = new Intent(this, SignUpPasswordActivity.class);
            i.putExtra("ROLE", role);
            i.putExtra("FIRST_NAME", firstName);
            i.putExtra("LAST_NAME", lastName);
            i.putExtra("PHONE", phone);
            i.putExtra("EMAIL", email);
            startActivity(i);
        });

        btnBack.setOnClickListener(v -> finish());
    }
}