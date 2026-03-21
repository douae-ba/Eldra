package com.example.eldra.ui.superviseur;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.Medication;  // ✅ CHANGÉ
import com.example.eldra.ui.adapters.MedicationSupervisorAdapter;  // ✅ CHANGÉ
import com.example.eldra.ui.dialogs.MedicationBilanDialogFragment;
import com.example.eldra.ui.helpers.NavigationHelper;
import com.example.eldra.ui.viewmodel.MedicationViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.example.eldra.ui.helpers.NavigationHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MedicationActivity extends AppCompatActivity {

    private static final String TAG = "MedicationActivity";

    // UI Components
    private RecyclerView recyclerView;
    private TextView emptyView;
    private MedicationSupervisorAdapter adapter;  // ✅ CHANGÉ

    // ViewModel
    private MedicationViewModel viewModel;

    // Data
    private String currentPatientId;
    private String currentPatientName;
    private String currentPatientRelation;

    // Liste des champs d'heures dynamiques
    private List<EditText> timeFields = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medication);

        // 1. Récupérer les infos du patient
        setupPatientInfo();

        // 2. Initialiser les vues
        initializeViews();

        // 3. Configurer le RecyclerView et l'Adapter
        setupRecyclerView();

        // 4. Initialiser et observer le ViewModel
        setupViewModel();

        // 5. Charger les données
        if (currentPatientId != null) {
            viewModel.loadMedicationsForPatient(currentPatientId);
        }
        // VOTRE CODE : Bouton Bilan de Médicaments
        Button btnMedicationBilan = findViewById(R.id.btn_medication_bilan);
        btnMedicationBilan.setOnClickListener(v -> {
            MedicationBilanDialogFragment dialog =
                    MedicationBilanDialogFragment.newInstance(currentPatientId, currentPatientName);
            dialog.show(getSupportFragmentManager(), "MedicationBilanDialog");
        });

    }

    /**
     * Configuration des informations du patient
     */
    private void setupPatientInfo() {
        currentPatientId = getIntent().getStringExtra("patientId");
        currentPatientName = getIntent().getStringExtra("patientName");
        currentPatientRelation = getIntent().getStringExtra("patientRelation");

        TextView tvPatientName = findViewById(R.id.tvUserName);
        TextView tvPatientRelation = findViewById(R.id.tvUserSubtitle);

        tvPatientName.setText(currentPatientName != null ? currentPatientName : "Patient");
        tvPatientRelation.setText(currentPatientRelation != null ? currentPatientRelation : "");
    }

    /**
     * Initialisation des vues
     */
    private void initializeViews() {
        recyclerView = findViewById(R.id.recyclerViewMedications);
        emptyView = findViewById(R.id.emptyView);

        // Bouton retour
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> onBackPressed());

        // ✅ CORRIGÉ : Bottom Navigation avec NavigationHelper
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        if (bottomNav != null) {
            NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.navigation_people);
        }

        // Bouton Add Medication
        MaterialButton btnAddMedication = findViewById(R.id.btnAddMedication);
        btnAddMedication.setOnClickListener(v -> openAddMedicationDialog());
    }

    private void openAddMedicationDialog() {
        Intent intent = new Intent(this, AddMedicationDialogActivity.class);
        intent.putExtra("patientId", currentPatientId);
        intent.putExtra("patientName", currentPatientName);
        intent.putExtra("patientRelation", currentPatientRelation);
        startActivity(intent);
    }

    /**
     * Configuration du RecyclerView et de l'Adapter
     */
    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MedicationSupervisorAdapter();  // CHANGÉ
        recyclerView.setAdapter(adapter);

        // Définir les listeners pour Edit et Delete
        adapter.setOnMedicationClickListener(new MedicationSupervisorAdapter.OnMedicationClickListener() {  // ✅ CHANGÉ
            @Override
            public void onEditClick(Medication medication) {  // ✅ CHANGÉ
                showEditDialog(medication);
            }

            @Override
            public void onDeleteClick(Medication medication) {  // ✅ CHANGÉ
                showDeleteDialog(medication);
            }
        });
    }

    /**
     * Configuration du ViewModel et observation des LiveData
     */
    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(MedicationViewModel.class);

        // Observer la liste des médicaments
        viewModel.getMedication().observe(this, medications -> {
            adapter.setMedications(medications);
            updateEmptyView(medications);
            Log.d(TAG, "Liste mise à jour: " + (medications != null ? medications.size() : 0) + " médicaments");
        });

        // Observer les erreurs
        viewModel.getError().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });

        // Observer l'état de chargement
        viewModel.getLoading().observe(this, isLoading -> {
            Log.d(TAG, "Loading: " + isLoading);
        });
    }

    /**
     * Afficher/masquer la vue vide
     */
    private void updateEmptyView(List<Medication> medications) {  // ✅ CHANGÉ
        if (medications == null || medications.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Afficher le dialog de modification (dialog_edit_medication.xml)
     */
    private void showEditDialog(Medication medication) {  // ✅ CHANGÉ
        // Créer le dialog avec le layout personnalisé
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_medication, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        // Réinitialiser la liste des champs d'heures
        timeFields.clear();

        // === HEADER ===
        TextView tvPatientName = dialogView.findViewById(R.id.tvPatientNameDialog);
        TextView tvPatientRelation = dialogView.findViewById(R.id.tvPatientRelationDialog);
        ImageButton btnCloseDialog = dialogView.findViewById(R.id.btnCloseDialog);

        tvPatientName.setText(currentPatientName);
        tvPatientRelation.setText(currentPatientRelation);

        // === FORMULAIRE ===
        TextView tvMedicationName = dialogView.findViewById(R.id.tvMedicationName);
        EditText etImageUrl = dialogView.findViewById(R.id.etImageUrl);
        EditText etStock = dialogView.findViewById(R.id.etStock);
        EditText etPillsPerDose = dialogView.findViewById(R.id.etPillsPerDose);
        Spinner spinnerFrequency = dialogView.findViewById(R.id.spinnerFrequency);
        LinearLayout containerNotificationTimes = dialogView.findViewById(R.id.containerNotificationTimes);
        MaterialButton btnUpdate = dialogView.findViewById(R.id.btnUpdateMedication);

        // Pré-remplir les champs
        tvMedicationName.setText(medication.getNom());  // ✅ CHANGÉ
        etImageUrl.setText(medication.getImageUrl() != null ? medication.getImageUrl() : "");  // ✅ CHANGÉ
        etStock.setText(String.valueOf(medication.getStock()));  // ✅ CHANGÉ

        // Configuration du Spinner (fréquence)
        ArrayAdapter<String> frequencyAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"1 time per day", "2 times per day", "3 times per day", "4 times per day"});
        frequencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFrequency.setAdapter(frequencyAdapter);

        // Définir la sélection selon le nombre d'heures
        int frequency = medication.getHeuresDePrise() != null ? medication.getHeuresDePrise().size() : 1;  // ✅ CHANGÉ
        if (frequency > 0 && frequency <= 4) {
            spinnerFrequency.setSelection(frequency - 1);
        }

        // Générer les champs d'heures initiaux
        generateTimeFields(containerNotificationTimes, frequency, medication.getHeuresDePrise());  // ✅ CHANGÉ

        // Écouter les changements de fréquence
        spinnerFrequency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int selectedFrequency = position + 1; // 1 à 4 fois par jour
                generateTimeFields(containerNotificationTimes, selectedFrequency, null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Boutons de fermeture
        btnCloseDialog.setOnClickListener(v -> dialog.dismiss());

        // Bouton Update
        btnUpdate.setOnClickListener(v -> {
            if (validateAndUpdateMedication(medication, etStock)) {
                dialog.dismiss();
            }
        });

        // Afficher le dialog
        dialog.show();
    }

    /**
     * Générer dynamiquement les champs d'heures selon la fréquence
     */
    private void generateTimeFields(LinearLayout container, int frequency, List<String> existingTimes) {
        container.removeAllViews();
        timeFields.clear();

        for (int i = 0; i < frequency; i++) {
            // Créer un LinearLayout horizontal pour chaque heure
            LinearLayout timeRow = new LinearLayout(this);
            timeRow.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            timeRow.setOrientation(LinearLayout.HORIZONTAL);
            timeRow.setPadding(0, 0, 0, 24);

            // EditText pour l'heure
            EditText etTime = new EditText(this);
            LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            etTime.setLayoutParams(etParams);
            etTime.setHint("00:00");
            etTime.setTextSize(14);
            etTime.setBackgroundResource(R.drawable.edittext_bg);
            etTime.setPadding(32, 32, 32, 32);
            etTime.setFocusable(false);
            etTime.setClickable(true);

            // Pré-remplir si existingTimes disponibles
            if (existingTimes != null && i < existingTimes.size()) {
                etTime.setText(existingTimes.get(i));
            }

            // Ajouter le TimePicker
            etTime.setOnClickListener(v -> showTimePicker(etTime));

            // TextView label
            TextView tvLabel = new TextView(this);
            LinearLayout.LayoutParams tvParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            tvParams.setMarginStart(32);
            tvLabel.setLayoutParams(tvParams);
            tvLabel.setText("Time " + (i + 1));
            tvLabel.setTextSize(12);
            tvLabel.setTextColor(getResources().getColor(R.color.gray));

            // Ajouter les vues au row
            timeRow.addView(etTime);
            timeRow.addView(tvLabel);

            // Ajouter le row au container
            container.addView(timeRow);

            // Ajouter l'EditText à la liste
            timeFields.add(etTime);
        }
    }

    /**
     * Afficher le Time Picker
     */
    private void showTimePicker(EditText editText) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, selectedHour, selectedMinute) -> {
                    String time = String.format("%02d:%02d", selectedHour, selectedMinute);
                    editText.setText(time);
                },
                hour,
                minute,
                true // Format 24h
        );
        timePickerDialog.show();
    }

    /**
     * Valider et mettre à jour un médicament
     */
    private boolean validateAndUpdateMedication(
            Medication medication,  // ✅ CHANGÉ
            EditText etStock
    ) {
        String stockStr = etStock.getText().toString().trim();

        // Validation du stock
        if (stockStr.isEmpty()) {
            Toast.makeText(this, "Le stock est obligatoire", Toast.LENGTH_SHORT).show();
            return false;
        }

        int stock;
        try {
            stock = Integer.parseInt(stockStr);
            if (stock < 0) {
                Toast.makeText(this, "Le stock doit être positif", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Le stock doit être un nombre valide", Toast.LENGTH_SHORT).show();
            return false;
        }

        // Récupérer toutes les heures des champs dynamiques
        List<String> heuresList = new ArrayList<>();
        for (EditText timeField : timeFields) {
            String time = timeField.getText().toString().trim();
            if (!time.isEmpty()) {
                heuresList.add(time);
            }
        }

        // Validation: au moins une heure
        if (heuresList.isEmpty()) {
            Toast.makeText(this, "Au moins une heure est obligatoire", Toast.LENGTH_SHORT).show();
            return false;
        }

        // Appeler le ViewModel pour mettre à jour
        viewModel.updateMedication(
                currentPatientId,
                medication.getMedicamentId(),  // ✅ CHANGÉ
                medication.getDosage(),  // ✅ CHANGÉ
                stock,
                heuresList
        );

        return true;
    }

    /**
     * Afficher le dialog de suppression (dialog_delete_medication.xml)
     */
    private void showDeleteDialog(Medication medication) {  // ✅ CHANGÉ
        // Créer le dialog avec le layout personnalisé
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delete_medication, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        // Récupérer les vues
        TextView tvDeleteMessage = dialogView.findViewById(R.id.tvDeleteMessage);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelDelete);
        MaterialButton btnDelete = dialogView.findViewById(R.id.btnConfirmDelete);

        // Personnaliser le message
        String message = "Are you sure you want to delete \"" + medication.getNom() +  // ✅ CHANGÉ
                "\"? This action cannot be undone.";
        tvDeleteMessage.setText(message);

        // Bouton Cancel
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        // Bouton Delete
        btnDelete.setOnClickListener(v -> {
            // Appeler le ViewModel pour supprimer
            viewModel.deleteMedication(currentPatientId, medication.getMedicamentId());  // ✅ CHANGÉ
            dialog.dismiss();
        });

        // Afficher le dialog
        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recharger les médicaments
        if (currentPatientId != null) {
            viewModel.loadMedicationsForPatient(currentPatientId);
        }
    }
}