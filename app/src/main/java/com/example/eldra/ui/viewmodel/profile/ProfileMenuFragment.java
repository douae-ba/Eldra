package com.example.eldra.ui.viewmodel.profile;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileMenuFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Informations utilisateur Firebase
        TextView tvFullName = view.findViewById(R.id.tvFullName);
        TextView tvUserId = view.findViewById(R.id.tvUserId);
        ImageView btnCopyId = view.findViewById(R.id.btnCopyId);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String uid = user.getUid();
            tvUserId.setText("ID: " + uid);

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String firstName = doc.getString("firstName");
                            String lastName = doc.getString("lastName");

                            String fullName = "";
                            if (firstName != null) fullName += firstName;
                            if (lastName != null) fullName += " " + lastName;

                            tvFullName.setText(fullName.trim());
                        }
                    });
        }

        btnCopyId.setOnClickListener(v -> {
            String userId = tvUserId.getText().toString().replace("ID: ", "");
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("ID utilisateur", userId);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(getContext(), "ID copié dans le presse-papiers", Toast.LENGTH_SHORT).show();
        });

        // Naviguer vers les informations utilisateur
        view.findViewById(R.id.rowUserInfo).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new UserInfoFragment(), true));

        // Naviguer vers les notifications
        view.findViewById(R.id.rowNotifications).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new NotificationsFragment(), true));

        // Naviguer vers la sécurité
        view.findViewById(R.id.rowSecurity).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new SecurityFragment(), true));

        // Déconnexion
        view.findViewById(R.id.tvLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(getContext(), LoginActivity.class));
            requireActivity().finish();
        });
    }
}