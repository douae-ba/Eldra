package com.example.eldra;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.eldra.MedicationsFragment;
import com.example.eldra.ui.superviseur.PeopleCareActivity;
import com.example.eldra.R;
import com.example.eldra.ui.test.TestBilanActivity;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.example.eldra.ui.viewmodel.profile.ProfileActivity;
import com.example.eldra.util.NotificationScheduler;
import com.example.eldra.util.SessionManager;
import com.example.eldra.util.WorkManagerScheduler;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private BottomNavigationView bottomNavigationView;
    private boolean isSupervisor;
    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_navigation);

        // ========== BOUTON TEST NOTIFICATION (TEMPORAIRE) ==========
        Button btnTestNotif = findViewById(R.id.btn_test_notif);
        if (btnTestNotif != null) {
            btnTestNotif.setOnClickListener(v -> {
                Log.d(TAG, "🧪 TEST : Déclenchement manuel du Worker");

                // Forcer l'exécution immédiate du Worker
                OneTimeWorkRequest testWorkRequest = new OneTimeWorkRequest.Builder(
                        com.example.eldra.util.MedicationCheckWorker.class
                ).build();

                WorkManager.getInstance(this).enqueue(testWorkRequest);

                Toast.makeText(this, "🧪 Test notification lancé", Toast.LENGTH_SHORT).show();
            });
        }

        // Initialiser le SessionManager
        sessionManager = new SessionManager(this);

        // Vérifier si l'utilisateur est connecté
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        // Déterminer le rôle de l'utilisateur
        isSupervisor = sessionManager.isSupervisor();
        String role = sessionManager.getUserRole();

        // LOGS DE DEBUG
        android.util.Log.d("MainActivity", "========== DEBUG ROLE ==========");
        android.util.Log.d("MainActivity", "Rôle récupéré: " + role);
        android.util.Log.d("MainActivity", "isSupervisor: " + isSupervisor);
        android.util.Log.d("MainActivity", "================================");

        // Initialiser la BottomNavigationView
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Charger le menu approprié selon le rôle
        if (isSupervisor) {
            // Superviseur : 3 onglets (Médicaments, Personnes, Profil)
            android.util.Log.d("MainActivity", "Chargement du menu SUPERVISEUR (3 onglets)");
            bottomNavigationView.inflateMenu(R.menu.bottom_nav_menu_supervisor);
        } else {
            // Supervisé : 2 onglets (Médicaments, Profil)
            android.util.Log.d("MainActivity", "Chargement du menu SUPERVISÉ (2 onglets)");
            bottomNavigationView.inflateMenu(R.menu.bottom_nav_menu_supervised);
        }

        // Vérifier combien d'items sont chargés
        int menuItemCount = bottomNavigationView.getMenu().size();
        android.util.Log.d("MainActivity", "Nombre d'items dans le menu: " + menuItemCount);

        // Gérer les clics sur les onglets
        bottomNavigationView.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selectedFragment = null;

                int itemId = item.getItemId();

                if (itemId == R.id.navigation_medications) {
                    selectedFragment = new MedicationsFragment();
                } else if (itemId == R.id.navigation_people) {
                    // L'onglet "Personnes" n'existe que pour les superviseurs
                    if (isSupervisor) {
                        Intent intent = new Intent(MainActivity.this, PeopleCareActivity.class);
                        startActivity(intent);
                        return true;  // Important : retourner true ici
                    }
                } else if (itemId == R.id.navigation_profile) {
                    // ✅ CORRECTION : Lancer ProfileActivity comme une activité
                    Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                    startActivity(intent);
                    return true;  // Important : retourner true ici
                }

                // Remplacer le fragment actuel
                if (selectedFragment != null) {
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, selectedFragment)
                            .commit();
                    return true;
                }

                return false;
            }
        });

        // Charger le fragment par défaut (Médicaments)
        if (savedInstanceState == null) {
            String selectedTab = getIntent().getStringExtra("selected_tab");

            if ("profile".equals(selectedTab)) {
                bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
            } else {
                // Par défaut : Médicaments
                bottomNavigationView.setSelectedItemId(R.id.navigation_medications);
            }
        }

        // Démarrer la vérification des doses manquées
        String userRole = sessionManager.getUserRole();
        if ("SUPERVISOR".equals(userRole)) {
            // Seulement pour les superviseurs
            WorkManagerScheduler.scheduleMissedDoseChecker(this);
            Log.d("MainActivity", "✅ Service de vérification des doses démarré");
        }

        // ========== NOUVEAU CODE POUR LES NOTIFICATIONS ==========

        // 1. Récupérer et sauvegarder le token FCM
        initialiserFCM();

        // 2. Démarrer la planification des vérifications périodiques
        //    UNIQUEMENT pour les superviseurs
        if ("SUPERVISOR".equals(role)) {
            NotificationScheduler.planifierVerificationsPeriodiques(this);
            Log.d(TAG, "✅ Service de vérification des doses démarré pour SUPERVISOR");
        } else {
            Log.d(TAG, "ℹ️ Utilisateur SUPERVISÉ - Pas de vérification de doses");
        }
    }

    /**
     * Rediriger vers LoginActivity si non connecté
     */
    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    /**
     * Méthode publique pour déconnecter l'utilisateur
     * Peut être appelée depuis ProfileActivity
     */
    public void logout() {
        sessionManager.logout();
        goToLogin();
    }

    /**
     * Initialise Firebase Cloud Messaging et récupère le token
     */
    private void initialiserFCM() {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "❌ Échec récupération token FCM", task.getException());
                        return;
                    }

                    // Récupérer le token
                    String token = task.getResult();
                    if (token != null) {
                        Log.d(TAG, "✅ Token FCM récupéré: " + token);

                        // CRITIQUE : Sauvegarder le token dans Firestore
                        sauvegarderTokenDansFirestore(token);
                    } else {
                        Log.w(TAG, "⚠️ Token FCM est null");
                    }
                });
    }

    /**
     * Sauvegarde le token FCM dans Firestore pour l'utilisateur connecté
     */
    private void sauvegarderTokenDansFirestore(String token) {
        com.google.firebase.auth.FirebaseUser currentUser =
                com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            Log.w(TAG, "⚠️ Aucun utilisateur connecté, impossible de sauvegarder le token");
            return;
        }

        String userId = currentUser.getUid();

        // Créer un map avec le token
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("fcmToken", token);

        // Sauvegarder dans Firestore
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Token FCM sauvegardé dans Firestore pour user: " + userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur lors de l'update du token", e);

                    // Si le document n'existe pas, on le crée
                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(userId)
                            .set(updates)
                            .addOnSuccessListener(aVoid2 -> {
                                Log.d(TAG, "✅ Document user créé avec le token FCM");
                            })
                            .addOnFailureListener(e2 -> {
                                Log.e(TAG, "❌ Erreur création document user avec token", e2);
                            });
                });
    }



    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);

        // Vérifier si un onglet spécifique doit être sélectionné
        String selectedTab = intent.getStringExtra("selected_tab");

        if ("medications".equals(selectedTab)) {
            bottomNavigationView.setSelectedItemId(R.id.navigation_medications);
        } else if ("profile".equals(selectedTab)) {
            bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
        }
    }
}