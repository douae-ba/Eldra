package com.example.eldra.ui.viewmodel.auth;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class SignUpRoleActivity extends AppCompatActivity {

    private String selectedRole = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup_role);

        MaterialCardView cardSupervisor = findViewById(R.id.cardSupervisor);
        MaterialCardView cardCareRecipient = findViewById(R.id.cardCareRecipient);
        MaterialButton btnNext = findViewById(R.id.btnNext);
        MaterialButton btnBack = findViewById(R.id.btnBack);

        cardSupervisor.setOnClickListener(v -> {
            selectedRole = "SUPERVISOR";
            highlightSelectedCard(cardSupervisor, cardCareRecipient, "#b3dba3", "#d0b1d3");
        });

        cardCareRecipient.setOnClickListener(v -> {
            selectedRole = "CARE_RECIPIENT";
            highlightSelectedCard(cardCareRecipient, cardSupervisor, "#d0b1d3", "#b3dba3");
        });

        btnNext.setOnClickListener(v -> {
            if (selectedRole == null) {
                Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(this, SignUpNameActivity.class);
            i.putExtra("ROLE", selectedRole);
            startActivity(i);
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private void highlightSelectedCard(MaterialCardView selected, MaterialCardView other, String selectedColor, String otherStrokeColor) {
        selected.setCardBackgroundColor(Color.parseColor(selectedColor));
        selected.setStrokeColor(Color.parseColor(selectedColor));

        other.setCardBackgroundColor(Color.WHITE);
        other.setStrokeColor(Color.parseColor(otherStrokeColor));
    }
}