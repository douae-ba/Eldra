package com.example.eldra.ui.viewmodel.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;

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

        // Navigate to User Info
        view.findViewById(R.id.cardUserInfo).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new UserInfoFragment(), true));

        // Navigate to Notifications
        view.findViewById(R.id.cardNotifications).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new NotificationsFragment(), true));

        // Navigate to Security
        view.findViewById(R.id.cardSecurity).setOnClickListener(v ->
                ((ProfileActivity) requireActivity()).loadFragment(new SecurityFragment(), true));

        // Logout
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(getContext(), LoginActivity.class));
            requireActivity().finish();
        });
    }
}