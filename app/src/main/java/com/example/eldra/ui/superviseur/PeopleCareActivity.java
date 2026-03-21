package com.example.eldra.ui.superviseur;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.os.Handler;
import android.widget.Button;
import android.widget.AutoCompleteTextView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.PersonWithRelation;
import com.example.eldra.data.model.User;
import com.example.eldra.ui.adapters.PeopleCareAdapter;
import com.example.eldra.ui.viewmodel.PeopleCareViewModel;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.eldra.ui.helpers.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;

public class PeopleCareActivity extends AppCompatActivity {

    private RecyclerView rvPeople;
    private Button btnAddPerson;
    private PeopleCareAdapter adapter;

    private PeopleCareViewModel viewModel;
    private String currentUserId;
    private String currentUserName;
    private BottomNavigationView bottomNav;

    private static final String TAG = "PeopleCareActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_people_care);

        Log.d(TAG, "PeopleCareActivity démarrée");

        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        FirebaseUser firebaseUser = mAuth.getCurrentUser();

        // 🔥 Si pas connecté → direction Login
        if (firebaseUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        currentUserId = firebaseUser.getUid();
        Log.d(TAG, "Utilisateur Firebase connecté: " + currentUserId);

        viewModel = new ViewModelProvider(this).get(PeopleCareViewModel.class);
        viewModel.setCurrentUserId(currentUserId);

        initializeViews();
        setupObservers();
        setupListeners();

        // 🔥 Récupérer les infos utilisateur depuis Firestore
        loadCurrentUserFromFirestore();
    }

    /**
     * Charge les infos du superviseur depuis Firestore avant d'appeler loadPeopleForSupervisor.
     */
    private void loadCurrentUserFromFirestore() {
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUserId)
                .get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);

                    if (user != null) {
                        currentUserName = user.getName();
                        Log.d(TAG, "Nom utilisateur: " + currentUserName);
                    } else {
                        currentUserName = "Utilisateur";
                        Log.w(TAG, "Utilisateur non trouvé dans Firestore");
                    }

                    // 🔥 Charger les personnes liées (depuis Room + Firebase)
                    viewModel.loadPeopleForSupervisor();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur Firestore: " + e.getMessage());
                    currentUserName = "Utilisateur";
                    viewModel.loadPeopleForSupervisor();
                });
    }

    private void initializeViews() {
        rvPeople = findViewById(R.id.rvPeople);
        btnAddPerson = findViewById(R.id.btnAddPerson);
        Button btnConfirmDelete = findViewById(R.id.btnConfirmDelete); // ✅ NOUVEAU

        bottomNav = findViewById(R.id.bottom_navigation);
        if (bottomNav != null) {
            NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.navigation_people);
        }

        adapter = new PeopleCareAdapter();
        rvPeople.setLayoutManager(new LinearLayoutManager(this));
        rvPeople.setAdapter(adapter);

        adapter.setOnPersonClickListener(new PeopleCareAdapter.OnPersonClickListener() {
            @Override
            public void onPersonClick(PersonWithRelation person) {
                if (!person.isPending()) {
                    Intent intent = new Intent(PeopleCareActivity.this, MedicationActivity.class);
                    intent.putExtra("patientId", person.userId);
                    intent.putExtra("patientName", person.getFullName());
                    intent.putExtra("patientRelation", person.nomRelation);
                    startActivity(intent);
                } else {
                    Toast.makeText(PeopleCareActivity.this,
                            person.getFullName() + " est en attente de validation.",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });


        //  NOUVEAU : Bouton Delete → Active le mode sélection
        ImageButton btnDeleteMulti = findViewById(R.id.btnDeleteMulti);
        if (btnDeleteMulti != null) {
            btnDeleteMulti.setOnClickListener(v -> {
                // Basculer entre mode normal et mode sélection
                boolean isCurrentlyInSelectionMode = adapter.isSelectionMode();

                if (isCurrentlyInSelectionMode) {
                    // Annuler la sélection
                    adapter.setSelectionMode(false);
                    btnAddPerson.setVisibility(View.VISIBLE);
                    btnConfirmDelete.setVisibility(View.GONE);
                    Toast.makeText(this, "Sélection annulée", Toast.LENGTH_SHORT).show();
                } else {
                    // Activer le mode sélection
                    adapter.setSelectionMode(true);
                    btnAddPerson.setVisibility(View.GONE);
                    btnConfirmDelete.setVisibility(View.VISIBLE);
                    btnConfirmDelete.setText("Supprimer 0 personne(s)");
                    Toast.makeText(this, "Sélectionnez les personnes à supprimer", Toast.LENGTH_SHORT).show();

                    // ✅ Mettre à jour le compteur en temps réel
                    new Handler().postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            if (adapter.isSelectionMode()) {
                                int count = adapter.getSelectedCount();
                                btnConfirmDelete.setText("Supprimer " + count + " personne(s)");
                                new Handler().postDelayed(this, 500); // Vérifier toutes les 500ms
                            }
                        }
                    }, 500);
                }
            });
        }

        // ✅ NOUVEAU : Bouton Confirmer Suppression
        if (btnConfirmDelete != null) {
            btnConfirmDelete.setOnClickListener(v -> {
                List<String> selectedIds = adapter.getSelectedUserIds();

                if (selectedIds.isEmpty()) {
                    Toast.makeText(this, "Aucune personne sélectionnée", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Dialogue de confirmation
                new AlertDialog.Builder(this)
                        .setTitle("Confirmation")
                        .setMessage("Voulez-vous vraiment supprimer " + selectedIds.size() + " personne(s) ?")
                        .setPositiveButton("Supprimer", (dialog, which) -> {
                            // Appeler la méthode de suppression dans le ViewModel
                            viewModel.deleteMultiplePeople(selectedIds);

                            // Désactiver le mode sélection
                            adapter.setSelectionMode(false);
                            btnAddPerson.setVisibility(View.VISIBLE);
                            btnConfirmDelete.setVisibility(View.GONE);
                        })
                        .setNegativeButton("Annuler", null)
                        .show();
            });
        }
    }

    private void setupObservers() {
        viewModel.getPeople().observe(this, people -> {
            adapter.submitList(people);

            if (people == null || people.isEmpty()) {
                Toast.makeText(this,
                        "Aucune personne à superviser. Ajoutez quelqu'un.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getError().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, "Erreur: " + error, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.isLoading().observe(this, isLoading -> {
            if (isLoading != null) {
                Log.d(TAG, isLoading ? "Chargement..." : "Chargement terminé");
            }
        });
    }

    private void setupListeners() {
        btnAddPerson.setOnClickListener(v -> showAddPersonDialog());
    }


    private void handlePersonClick(PersonWithRelation person) {
        if (person.isPending()) {
            Toast.makeText(this,
                    person.getFullName() + " est en attente de validation.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showAddPersonDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_person, null);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        // ✅ CORRIGÉ : Utilisation des bons IDs du XML
        TextInputEditText etUserId = dialogView.findViewById(R.id.etUserId);
        AutoCompleteTextView autoCompleteRelation = dialogView.findViewById(R.id.autoCompleteRelation);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnSend = dialogView.findViewById(R.id.btnSend);

        // ✅ NOUVEAU : Configurer le dropdown avec les relations depuis relations.xml
        String[] relations = getResources().getStringArray(R.array.relationship_types);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                relations
        );
        autoCompleteRelation.setAdapter(adapter);

        // Afficher automatiquement le dropdown au focus
        autoCompleteRelation.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                autoCompleteRelation.showDropDown();
            }
        });

        // Afficher le dropdown au clic
        autoCompleteRelation.setOnClickListener(v -> autoCompleteRelation.showDropDown());

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSend.setOnClickListener(v -> {
            // ✅ CORRIGÉ : Récupération des valeurs depuis les bons widgets
            String userId = etUserId.getText().toString().trim();
            String relation = autoCompleteRelation.getText().toString().trim();

            if (validateInput(userId, relation)) {
                viewModel.addPersonToSupervise(userId, relation, currentUserName);
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private boolean validateInput(String userId, String relation) {
        if (userId.isEmpty() || relation.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        // ✅ Validation d'ID utilisateur (minimum 3 caractères, pas d'espaces)
        if (userId.length() < 3) {
            Toast.makeText(this, "L'ID utilisateur doit contenir au moins 3 caractères",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        if (userId.contains(" ")) {
            Toast.makeText(this, "L'ID utilisateur ne doit pas contenir d'espaces",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

}