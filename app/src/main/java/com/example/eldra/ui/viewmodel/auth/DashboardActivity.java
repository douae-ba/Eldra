package com.example.eldra.ui.viewmodel.auth;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.eldra.R;
import com.example.eldra.utils.PermissionHelper;
import com.google.firebase.auth.FirebaseAuth;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        String role = getIntent().getStringExtra("ROLE");
        String email = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getEmail()
                : "User";

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        TextView tvRole = findViewById(R.id.tvRole);

        tvWelcome.setText("Welcome, " + email);
        tvRole.setText("Role: " + (role != null ? role.replace("_", " ") : "Unknown"));

        if (!PermissionHelper.hasLocationPermission(this)) {
            PermissionHelper.requestLocationPermission(this);
        }

        // TODO: Navigate to role-specific dashboard (e.g., SupervisorDashboardActivity, CareRecipientDashboardActivity)
    }
}