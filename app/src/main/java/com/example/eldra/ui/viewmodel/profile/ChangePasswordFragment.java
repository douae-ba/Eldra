package com.example.eldra.ui.viewmodel.profile;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordFragment extends Fragment {

    private TextInputEditText etCurrentPassword, etNewPassword, etRetypePassword;
    private MaterialButton btnConfirm;
    private ProgressBar passwordStrengthBar;
    private TextView tvPasswordStrength;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_change_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        etNewPassword = view.findViewById(R.id.etNewPassword);
        etRetypePassword = view.findViewById(R.id.etRetypePassword);
        btnConfirm = view.findViewById(R.id.btnConfirmChangePassword);
        passwordStrengthBar = view.findViewById(R.id.passwordStrengthBar);
        tvPasswordStrength = view.findViewById(R.id.tvPasswordStrength);

        etNewPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePasswordStrength(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnConfirm.setOnClickListener(v -> {
            String current = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();
            String confirm = etRetypePassword.getText().toString().trim();

            if (TextUtils.isEmpty(current) || TextUtils.isEmpty(newPass) || TextUtils.isEmpty(confirm)) {
                Toast.makeText(getContext(), "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPass.equals(confirm)) {
                Toast.makeText(getContext(), "Les nouveaux mots de passe ne correspondent pas", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null && user.getEmail() != null) {
                user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), current))
                        .addOnSuccessListener(authResult -> {
                            user.updatePassword(newPass)
                                    .addOnSuccessListener(unused -> {
                                        Toast.makeText(getContext(), "Mot de passe mis à jour", Toast.LENGTH_SHORT).show();
                                        requireActivity().onBackPressed();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(getContext(), "Échec de la mise à jour : " + e.getMessage(), Toast.LENGTH_SHORT).show());
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(getContext(), "Échec de la réauthentification : " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updatePasswordStrength(String password) {
        int score = 0;

        if (password.length() >= 8) score += 1;
        if (password.matches(".*[a-z].*")) score += 1;
        if (password.matches(".*[A-Z].*")) score += 1;
        if (password.matches(".*\\d.*")) score += 1;
        if (password.matches(".*[!@#$%^&*+=?-].*")) score += 1;

        int progress = (score * 20);
        passwordStrengthBar.setProgress(progress);

        switch (score) {
            case 0:
            case 1:
                tvPasswordStrength.setText("Force du mot de passe : Faible");
                tvPasswordStrength.setTextColor(Color.RED);
                passwordStrengthBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.RED));
                break;
            case 2:
            case 3:
                tvPasswordStrength.setText("Force du mot de passe : Bon");
                tvPasswordStrength.setTextColor(Color.parseColor("#FFA500")); // Orange
                passwordStrengthBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFA500")));
                break;
            case 4:
                tvPasswordStrength.setText("Force du mot de passe : Fort");
                tvPasswordStrength.setTextColor(Color.parseColor("#4CAF50")); // Vert
                passwordStrengthBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50")));
                break;
            case 5:
                tvPasswordStrength.setText("Force du mot de passe : Très fort");
                tvPasswordStrength.setTextColor(Color.parseColor("#2E7D32")); // Vert foncé
                passwordStrengthBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#2E7D32")));
                break;
        }
    }
}