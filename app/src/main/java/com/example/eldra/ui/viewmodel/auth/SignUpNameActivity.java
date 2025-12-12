package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SignUpNameActivity extends AppCompatActivity {

    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup_name);

        role = getIntent().getStringExtra("ROLE");
        if (role == null) role = "CARE_RECIPIENT";

        TextView tvRoleInfo = findViewById(R.id.tvRoleInfo);
        tvRoleInfo.setText("Role: " + role.replace("_", " "));

        TextInputEditText etFirst = findViewById(R.id.etFirstName);
        TextInputEditText etLast = findViewById(R.id.etLastName);
        MaterialButton btnNext = findViewById(R.id.btnNext);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        btnNext.setOnClickListener(v -> {
            String first = String.valueOf(etFirst.getText()).trim();
            String last = String.valueOf(etLast.getText()).trim();

            if (TextUtils.isEmpty(first) || TextUtils.isEmpty(last)) {
                Toast.makeText(this, "Please enter both names", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent i = new Intent(this, SignUpContactActivity.class);
            i.putExtra("ROLE", role);
            i.putExtra("FIRST_NAME", first);
            i.putExtra("LAST_NAME", last);
            startActivity(i);
        });

        btnBack.setOnClickListener(v -> finish());
    }
}