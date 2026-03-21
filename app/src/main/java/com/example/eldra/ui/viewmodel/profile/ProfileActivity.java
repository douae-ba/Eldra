package com.example.eldra.ui.viewmodel.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.example.eldra.MainActivity;
import com.example.eldra.R;
import com.example.eldra.ui.superviseur.PeopleCareActivity;
import com.example.eldra.util.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ProfileActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private SessionManager sessionManager;
    private boolean isSupervisor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Initialiser SessionManager
        sessionManager = new SessionManager(this);
        isSupervisor = sessionManager.isSupervisor();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Initialiser la BottomNavigationView
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Charger le menu approprié selon le rôle
        if (isSupervisor) {
            bottomNavigationView.inflateMenu(R.menu.bottom_nav_menu_supervisor);
        } else {
            bottomNavigationView.inflateMenu(R.menu.bottom_nav_menu_supervised);
        }

        // Sélectionner l'onglet Profil par défaut
        bottomNavigationView.setSelectedItemId(R.id.navigation_profile);

        // Gérer les clics sur les onglets
        bottomNavigationView.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                if (itemId == R.id.navigation_medications) {
                    // Retourner à MainActivity avec l'onglet Médicaments
                    Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                    intent.putExtra("selected_tab", "medications");
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                    return true;
                } else if (itemId == R.id.navigation_people) {
                    // Aller vers PeopleCareActivity
                    if (isSupervisor) {
                        Intent intent = new Intent(ProfileActivity.this, PeopleCareActivity.class);
                        startActivity(intent);
                        finish();
                        return true;
                    }
                } else if (itemId == R.id.navigation_profile) {
                    // Déjà sur le profil, ne rien faire
                    return true;
                }

                return false;
            }
        });

        // Charger le fragment ProfileMenu par défaut
        if (savedInstanceState == null) {
            loadFragment(new ProfileMenuFragment(), false);
        }
    }

    public void loadFragment(Fragment fragment, boolean addToBackStack) {
        var transaction = getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.profileFragmentContainer, fragment);
        if (addToBackStack) transaction.addToBackStack(null);
        transaction.commit();
    }

    @Override
    public void onBackPressed() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack();
        } else {
            // Retourner à MainActivity
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
    }
}