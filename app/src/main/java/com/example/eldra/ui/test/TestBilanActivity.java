package com.example.eldra.ui.test;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eldra.R;
import com.example.eldra.ui.dialogs.MedicationBilanDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class TestBilanActivity extends AppCompatActivity {

    private static final String TAG = "TestBilanActivity";

    private TextInputEditText etPatientId;
    private TextInputEditText etPatientName;
    private Button btnShowBilan;
    private Button btnLoadTestPatient;
    private TextView tvDebugInfo;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_bilan);

        // Initialiser Firebase
        db = FirebaseFirestore.getInstance();

        // Initialiser les vues
        initViews();

        // Configurer les listeners
        setupListeners();
    }

    private void initViews() {
        etPatientId = findViewById(R.id.et_patient_id);
        etPatientName = findViewById(R.id.et_patient_name);
        btnShowBilan = findViewById(R.id.btn_show_bilan);
        btnLoadTestPatient = findViewById(R.id.btn_load_test_patient);
        tvDebugInfo = findViewById(R.id.tv_debug_info);
    }

    private void setupListeners() {
        // Bouton pour afficher le bilan
        btnShowBilan.setOnClickListener(v -> showBilan());

        // Bouton pour charger automatiquement un patient de test
        btnLoadTestPatient.setOnClickListener(v -> loadTestPatient());
    }

    /**
     * Affiche le DialogFragment du bilan
     */
    private void showBilan() {
        String patientId = etPatientId.getText().toString().trim();
        String patientName = etPatientName.getText().toString().trim();

        // Validation
        if (TextUtils.isEmpty(patientId)) {
            Toast.makeText(this, "Veuillez entrer un ID de patient", Toast.LENGTH_SHORT).show();
            etPatientId.requestFocus();
            return;
        }

        // Si pas de nom fourni, utiliser l'ID
        if (TextUtils.isEmpty(patientName)) {
            patientName = "Patient " + patientId;
        }

        // Afficher le debug
        showDebugInfo("Chargement du bilan pour : " + patientName + " (ID: " + patientId + ")");

        // Créer et afficher le DialogFragment
        MedicationBilanDialogFragment dialog = MedicationBilanDialogFragment.newInstance(
                patientId,
                patientName
        );
        dialog.show(getSupportFragmentManager(), "MedicationBilanDialog");
    }

    /**
     * Charge automatiquement le premier patient trouvé dans Firebase
     */
    private void loadTestPatient() {
        showDebugInfo("Recherche d'un patient de test dans Firebase...");

        // Chercher dans la collection users un utilisateur avec role CARE_RECIPIENT
        db.collection("users")
                .whereEqualTo("role", "CARE_RECIPIENT")
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        showDebugInfo("❌ Aucun patient trouvé dans Firebase.\n\nAssurez-vous d'avoir créé un utilisateur avec role='CARE_RECIPIENT'");
                        Toast.makeText(this, "Aucun patient trouvé", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Récupérer le premier patient
                    QueryDocumentSnapshot doc = (QueryDocumentSnapshot) queryDocumentSnapshots.getDocuments().get(0);
                    String patientId = doc.getId();
                    String nom = doc.getString("nom");
                    String prenom = doc.getString("prenom");

                    String fullName = (nom != null ? nom : "") + " " + (prenom != null ? prenom : "");
                    if (fullName.trim().isEmpty()) {
                        fullName = "Patient " + patientId;
                    }

                    // Remplir les champs
                    etPatientId.setText(patientId);
                    etPatientName.setText(fullName);

                    showDebugInfo("✅ Patient trouvé !\n\nID: " + patientId + "\nNom: " + fullName +
                            "\n\nCliquez sur 'Afficher le Bilan' pour voir le résultat.");

                    Toast.makeText(this, "Patient chargé : " + fullName, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors du chargement du patient de test", e);
                    showDebugInfo("❌ Erreur : " + e.getMessage());
                    Toast.makeText(this, "Erreur de chargement", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Affiche des informations de debug à l'écran
     */
    private void showDebugInfo(String info) {
        tvDebugInfo.setVisibility(View.VISIBLE);
        tvDebugInfo.setText(info);
        Log.d(TAG, info);
    }
}