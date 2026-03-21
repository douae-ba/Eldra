package com.example.eldra.ui.helpers;

import android.app.Activity;
import android.content.Intent;
import android.view.MenuItem;

import androidx.annotation.NonNull;

import com.example.eldra.MainActivity;
import com.example.eldra.R;
import com.example.eldra.ui.superviseur.PeopleCareActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Helper pour gérer la navigation bottom bar
 * Utilisé par toutes les activités principales (Medications, People, Profile)
 */
public class NavigationHelper {

    /**
     * Configure la BottomNavigationView pour une activité
     *
     * @param activity L'activité courante
     * @param bottomNav La BottomNavigationView à configurer
     * @param currentMenuItemId L'ID du menu item actuellement sélectionné
     */
    public static void setupBottomNavigation(Activity activity,
                                             BottomNavigationView bottomNav,
                                             int currentMenuItemId) {
        if (bottomNav == null) {
            return;
        }

        // Sélectionner l'item actuel
        bottomNav.setSelectedItemId(currentMenuItemId);

        // Configurer le listener pour les clics
        bottomNav.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                // Ne rien faire si on clique sur l'item déjà actif
                if (itemId == currentMenuItemId) {
                    return true;
                }

                // Navigation vers la bonne activité
                Intent intent = null;

                if (itemId == R.id.navigation_medications) {
                    // Retour vers MainActivity (fragment Medications)
                    intent = new Intent(activity, MainActivity.class);
                    intent.putExtra("selected_tab", "medications");

                } else if (itemId == R.id.navigation_people) {
                    // Aller vers PeopleCareActivity
                    intent = new Intent(activity, PeopleCareActivity.class);

                } else if (itemId == R.id.navigation_profile) {
                    // Retour vers MainActivity (fragment Profile)
                    intent = new Intent(activity, MainActivity.class);
                    intent.putExtra("selected_tab", "profile");
                }

                if (intent != null) {
                    // Flags pour éviter d'empiler les activités
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                    activity.overridePendingTransition(0, 0); // Pas d'animation
                    return true;
                }

                return false;
            }
        });
    }
}