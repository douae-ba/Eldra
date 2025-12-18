package com.example.eldra.ui.superviseur;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.PeopleCareItem;
import com.example.eldra.data.model.User;
import com.example.eldra.ui.adapters.PeopleAdapter;
import com.example.eldra.ui.viewmodel.PeopleCareViewModel;
import com.example.eldra.ui.viewmodel.auth.LoginActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import android.content.Intent;

public class PeopleCareActivity extends AppCompatActivity {

    private RecyclerView rvPeople;
    private Button btnAddPerson;
    private PeopleAdapter adapter;

    private PeopleCareViewModel viewModel;
    private String currentUserId;
    private String currentUserName;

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

        adapter = new PeopleAdapter();
        rvPeople.setLayoutManager(new LinearLayoutManager(this));
        rvPeople.setAdapter(adapter);

        adapter.setOnPersonClickListener(new PeopleAdapter.OnPersonClickListener() {
            @Override
            public void onPersonClick(PeopleCareItem person) {
                if (!"pending".equals(person.status)) {
                    Intent intent = new Intent(PeopleCareActivity.this, MedicationActivity.class);

                    // Passe l'ID, le nom et la relation du patient
                    intent.putExtra("patientId", person.userId);
                    intent.putExtra("patientName", person.name);
                    intent.putExtra("patientRelation", person.relationship);

                    startActivity(intent);
                } else {
                    Toast.makeText(PeopleCareActivity.this,
                            person.name + " est en attente de validation.",
                            Toast.LENGTH_SHORT).show();
                }
            }



            @Override
            public void onAcceptClick(PeopleCareItem person) {
                if ("pending".equals(person.status)) {
                    viewModel.acceptCareRequest(person.userId);
                }
            }

            @Override
            public void onRejectClick(PeopleCareItem person) {
                viewModel.rejectCareRequest(person.userId);
            }
        });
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

    private void handlePersonClick(PeopleCareItem person) {
        if ("pending".equals(person.status)) {
            Toast.makeText(this,
                    person.name + " est en attente de validation.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showAddPersonDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_person, null);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        TextInputEditText etEmail = dialogView.findViewById(R.id.etEmail);
        TextInputEditText etRelation = dialogView.findViewById(R.id.etRelation);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnSend = dialogView.findViewById(R.id.btnSend);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSend.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String relation = etRelation.getText().toString().trim();

            if (validateInput(email, relation)) {
                viewModel.addPersonToSupervise(email, relation, currentUserName);
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private boolean validateInput(String email, String relation) {
        if (email.isEmpty() || relation.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email invalide", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }
}
