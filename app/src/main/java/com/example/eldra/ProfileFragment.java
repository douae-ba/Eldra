package com.example.eldra;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.example.eldra.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

public class ProfileFragment extends Fragment {

    private SessionManager sessionManager;
    private TextView tvUserName;
    private TextView tvUserRole;
    private CardView cardMyInfo;
    private CardView cardNotifications;
    private CardView cardSecurity;
    private MaterialButton btnLogout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile_nav, container, false);

        // Initialiser SessionManager
        sessionManager = new SessionManager(requireContext());

        // Initialiser les vues
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserRole = view.findViewById(R.id.tv_user_role);
        cardMyInfo = view.findViewById(R.id.card_my_info);
        cardNotifications = view.findViewById(R.id.card_notifications);
        cardSecurity = view.findViewById(R.id.card_security);
        btnLogout = view.findViewById(R.id.btn_logout);

        // Afficher les informations de l'utilisateur
        displayUserInfo();

        // Gérer les clics sur les cards
        cardMyInfo.setOnClickListener(v -> {
            // TODO: Ouvrir l'écran "Mes informations"
            Toast.makeText(requireContext(), "Mes informations", Toast.LENGTH_SHORT).show();
        });

        cardNotifications.setOnClickListener(v -> {
            // TODO: Ouvrir l'écran "Notifications"
            Toast.makeText(requireContext(), "Notifications", Toast.LENGTH_SHORT).show();
        });

        cardSecurity.setOnClickListener(v -> {
            // TODO: Ouvrir l'écran "Sécurité"
            Toast.makeText(requireContext(), "Sécurité", Toast.LENGTH_SHORT).show();
        });

        // Bouton de déconnexion
        btnLogout.setOnClickListener(v -> {
            logout();
        });

        return view;
    }

    /**
     * Afficher les informations de l'utilisateur
     */
    private void displayUserInfo() {
        String userName = sessionManager.getUserName();
        String role = sessionManager.getUserRole();

        // Afficher le nom
        if (userName != null && !userName.isEmpty()) {
            tvUserName.setText(userName);
        } else {
            tvUserName.setText("Utilisateur");
        }

        // Afficher le rôle en français
        if ("SUPERVISOR".equals(role)) {
            tvUserRole.setText("Aidant (Superviseur)");
        } else if ("CARE_RECIPIENT".equals(role)) {
            tvUserRole.setText("Patient (Supervisé)");
        } else {
            tvUserRole.setText("Utilisateur");
        }
    }

    /**
     * Déconnecter l'utilisateur
     */
    private void logout() {
        // Déconnecter de Firebase
        FirebaseAuth.getInstance().signOut();

        // Effacer la session
        sessionManager.logout();

        // Retourner au Login
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        // Fermer l'activité
        requireActivity().finish();
    }
}