package com.example.eldra.ui.superviseur;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ManualEntryFragment extends Fragment {

    private static final String TAG = "ManualEntryFragment";

    private MaterialButton btnAddMedication, btnUploadImage;
    private EditText etMedicationName, etMedicationType, etTotalQuantity, etDose;
    private TextView tvSelectedImageName;
    private Spinner spinnerTimesPerDay;
    private LinearLayout timeEntriesContainer;
    private ImageButton btnIncrease, btnDecrease;

    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private StorageReference storageRef;

    private String patientId = "";
    private Uri selectedImageUri = null;
    private List<String> intakeTimes = new ArrayList<>();

    private ActivityResultLauncher<Intent> imagePickerLauncher;

    public ManualEntryFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        storageRef = storage.getReference();

        // Récupérer le patientId
        if (getArguments() != null) {
            patientId = getArguments().getString("patientId", "");
            Log.d(TAG, "Patient ID received: " + patientId);
        }

        if (getActivity() != null && getActivity().getIntent() != null) {
            String intentPatientId = getActivity().getIntent().getStringExtra("patientId");
            if (intentPatientId != null && !intentPatientId.isEmpty()) {
                patientId = intentPatientId;
                Log.d(TAG, "Patient ID from activity: " + patientId);
            }
        }

        // ✅ CORRECTION: Utiliser StartActivityForResult au lieu de GetContent
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            selectedImageUri = uri;
                            String fileName = getFileNameFromUri(uri);
                            tvSelectedImageName.setText(fileName != null ? fileName : "Image sélectionnée");
                            tvSelectedImageName.setTextColor(getResources().getColor(R.color.black));
                            Log.d(TAG, "✅ Image selected: " + uri.toString());
                        }
                    } else {
                        Log.d(TAG, "❌ Image selection cancelled");
                    }
                }
        );

        Log.d(TAG, "Fragment created");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manual_entry, container, false);

        // Initialize views
        btnAddMedication = view.findViewById(R.id.btnAddMedication);
        btnUploadImage = view.findViewById(R.id.btnUploadImage);
        etMedicationName = view.findViewById(R.id.etMedicationName);
        etMedicationType = view.findViewById(R.id.etMedicationType);
        etTotalQuantity = view.findViewById(R.id.etTotalQuantity);
        etDose = view.findViewById(R.id.etDose);
        tvSelectedImageName = view.findViewById(R.id.tvSelectedImageName);
        spinnerTimesPerDay = view.findViewById(R.id.spinnerTimesPerDay);
        timeEntriesContainer = view.findViewById(R.id.timeEntriesContainer);
        btnIncrease = view.findViewById(R.id.btnIncrease);
        btnDecrease = view.findViewById(R.id.btnDecrease);

        setupSpinner();
        setupClickListeners();

        Log.d(TAG, "View created and initialized");
        return view;
    }

    private void setupSpinner() {
        List<String> timesPerDay = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            timesPerDay.add(i + " fois par jour");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                timesPerDay
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTimesPerDay.setAdapter(adapter);

        // Listener pour générer les champs d'heure
        spinnerTimesPerDay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                generateTimeFields(position + 1);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void generateTimeFields(int count) {
        timeEntriesContainer.removeAllViews();
        intakeTimes.clear();

        // Heures par défaut
        String[] defaultTimes = {"08:00", "12:00", "16:00", "20:00", "10:00", "14:00"};

        for (int i = 0; i < count; i++) {
            LinearLayout timeFieldLayout = new LinearLayout(requireContext());
            timeFieldLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            timeFieldLayout.setOrientation(LinearLayout.HORIZONTAL);
            timeFieldLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, 24);
            timeFieldLayout.setLayoutParams(params);

            // EditText pour afficher l'heure
            EditText etTime = new EditText(requireContext());
            LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            etTime.setLayoutParams(etParams);
            etTime.setBackground(getResources().getDrawable(R.drawable.edittext_bg));
            etTime.setPadding(48, 48, 48, 48);
            etTime.setTextSize(14);
            etTime.setTextColor(getResources().getColor(R.color.black));
            etTime.setFocusable(false);
            etTime.setClickable(true);

            String defaultTime = i < defaultTimes.length ? defaultTimes[i] : "12:00";
            etTime.setText(defaultTime);
            intakeTimes.add(defaultTime);

            // TextView pour le label
            TextView tvLabel = new TextView(requireContext());
            LinearLayout.LayoutParams tvParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            tvParams.setMargins(36, 0, 0, 0);
            tvLabel.setLayoutParams(tvParams);
            tvLabel.setText("Prise " + (i + 1));
            tvLabel.setTextSize(12);
            tvLabel.setTextColor(getResources().getColor(R.color.gray));
            tvLabel.setGravity(android.view.Gravity.CENTER);

            int finalI = i;
            etTime.setOnClickListener(v -> showTimePicker(etTime, finalI));

            timeFieldLayout.addView(etTime);
            timeFieldLayout.addView(tvLabel);
            timeEntriesContainer.addView(timeFieldLayout);
        }
    }

    private void showTimePicker(EditText editText, int index) {
        String currentTime = editText.getText().toString();
        String[] parts = currentTime.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                requireContext(),
                (view, selectedHour, selectedMinute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);
                    editText.setText(time);
                    intakeTimes.set(index, time);
                    Log.d(TAG, "Time set: " + time + " at index " + index);
                },
                hour,
                minute,
                true
        );
        timePickerDialog.show();
    }

    private void setupClickListeners() {
        btnUploadImage.setOnClickListener(v -> {
            Log.d(TAG, "📷 Upload image button clicked");

            // ✅ CORRECTION: Créer un Intent explicite pour la galerie
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");

            // Alternative: ACTION_GET_CONTENT
            // Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            // intent.setType("image/*");
            // intent.addCategory(Intent.CATEGORY_OPENABLE);

            try {
                imagePickerLauncher.launch(intent);
                Log.d(TAG, "✅ Image picker launched");
            } catch (Exception e) {
                Log.e(TAG, "❌ Error launching image picker", e);
                Toast.makeText(requireContext(),
                        "Erreur lors de l'ouverture de la galerie",
                        Toast.LENGTH_SHORT).show();
            }
        });

        btnIncrease.setOnClickListener(v -> {
            try {
                int currentDose = Integer.parseInt(etDose.getText().toString());
                etDose.setText(String.valueOf(currentDose + 1));
            } catch (NumberFormatException e) {
                etDose.setText("1");
            }
        });

        btnDecrease.setOnClickListener(v -> {
            try {
                int currentDose = Integer.parseInt(etDose.getText().toString());
                if (currentDose > 1) {
                    etDose.setText(String.valueOf(currentDose - 1));
                }
            } catch (NumberFormatException e) {
                etDose.setText("1");
            }
        });

        btnAddMedication.setOnClickListener(v -> {
            Log.d(TAG, "Add medication button clicked");
            validateAndAddMedication();
        });
    }

    private void validateAndAddMedication() {
        String medName = etMedicationName.getText().toString().trim();
        String medType = etMedicationType.getText().toString().trim();
        String totalQuantity = etTotalQuantity.getText().toString().trim();
        String dose = etDose.getText().toString().trim();

        Log.d(TAG, "Validating medication - Name: " + medName + ", Type: " + medType + ", Quantity: " + totalQuantity);

        if (patientId.isEmpty()) {
            Toast.makeText(requireContext(),
                    "⚠️ Erreur: ID patient manquant",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (medName.isEmpty()) {
            etMedicationName.setError("Requis");
            etMedicationName.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez entrer le nom du médicament",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (medType.isEmpty()) {
            etMedicationType.setError("Requis");
            etMedicationType.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez préciser le type de médicament",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (totalQuantity.isEmpty()) {
            etTotalQuantity.setError("Requis");
            etTotalQuantity.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez entrer la quantité totale",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (dose.isEmpty() || Integer.parseInt(dose) < 1) {
            etDose.setError("Doit être au moins 1");
            etDose.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ La dose doit être au moins 1",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (intakeTimes.isEmpty()) {
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez sélectionner au moins une heure de prise",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Upload image si sélectionnée, sinon sauvegarder directement
        if (selectedImageUri != null) {
            uploadImageAndSaveMedication(medName, medType, totalQuantity, dose);
        } else {
            saveMedicationToFirebase(medName, medType, totalQuantity, dose, "@drawable/placeholder_medication");
        }
    }

    private void uploadImageAndSaveMedication(String medName, String medType, String totalQuantity, String dose) {
        btnAddMedication.setEnabled(false);
        btnAddMedication.setText("📤 Upload en cours...");

        String fileName = "medications/" + UUID.randomUUID().toString() + ".jpg";
        StorageReference imageRef = storageRef.child(fileName);

        Log.d(TAG, "Starting image upload to: " + fileName);

        imageRef.putFile(selectedImageUri)
                .addOnProgressListener(taskSnapshot -> {
                    double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
                    Log.d(TAG, "Upload progress: " + (int) progress + "%");
                })
                .addOnSuccessListener(taskSnapshot -> {
                    Log.d(TAG, "✅ Image uploaded successfully");
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String uploadedImageUrl = uri.toString();
                        Log.d(TAG, "✅ Download URL obtained: " + uploadedImageUrl);
                        saveMedicationToFirebase(medName, medType, totalQuantity, dose, uploadedImageUrl);
                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "❌ Error getting download URL", e);
                        Toast.makeText(requireContext(),
                                "Erreur URL, sauvegarde sans image...",
                                Toast.LENGTH_SHORT).show();
                        saveMedicationToFirebase(medName, medType, totalQuantity, dose, "@drawable/placeholder_medication");
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error uploading image", e);
                    Toast.makeText(requireContext(),
                            "Erreur upload image, sauvegarde sans image...",
                            Toast.LENGTH_SHORT).show();
                    saveMedicationToFirebase(medName, medType, totalQuantity, dose, "@drawable/placeholder_medication");
                });
    }

    private void saveMedicationToFirebase(String medName, String medType, String totalQuantity, String dose, String finalImageUrl) {
        btnAddMedication.setEnabled(false);
        btnAddMedication.setText("💾 Enregistrement...");

        // Générer un ID unique pour le médicament
        String medicamentId = db.collection("Medicaments").document().getId();

        Log.d(TAG, "Starting save process - MedicamentId: " + medicamentId);
        Log.d(TAG, "PatientId: " + patientId);
        Log.d(TAG, "Medication name: " + medName);
        Log.d(TAG, "Medication type: " + medType);
        Log.d(TAG, "Total quantity: " + totalQuantity);
        Log.d(TAG, "Dose: " + dose);
        Log.d(TAG, "Intake times: " + intakeTimes.toString());

        // Créer le document médicament
        Map<String, Object> medicament = new HashMap<>();
        medicament.put("nom", medName);
        medicament.put("description", medType);
        medicament.put("dosage", dose + " mg");
        medicament.put("imageUrl", finalImageUrl);
        medicament.put("medicamentId", medicamentId);

        Log.d(TAG, "Medicament data to save: " + medicament.toString());

        db.collection("Medicaments")
                .document(medicamentId)
                .set(medicament)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Medicament created successfully in Firestore");
                    createPatientMedicamentRelation(medicamentId, medName, totalQuantity);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error creating medicament", e);
                    showErrorAndReset("Erreur lors de la création du médicament: " + e.getMessage());
                });
    }

    private void createPatientMedicamentRelation(String medicamentId, String medName, String totalQuantity) {
        Log.d(TAG, "=== Creating Patient-Medicament Relation ===");
        Log.d(TAG, "MedicamentId: " + medicamentId);
        Log.d(TAG, "PatientId: " + patientId);
        Log.d(TAG, "Stock: " + totalQuantity);
        Log.d(TAG, "Intake times: " + intakeTimes.toString());

        Map<String, Object> patientMedicament = new HashMap<>();
        patientMedicament.put("medicamentId", medicamentId);
        patientMedicament.put("patientId", patientId);
        patientMedicament.put("stock", Integer.parseInt(totalQuantity));
        patientMedicament.put("heuresDePrise", intakeTimes);

        Log.d(TAG, "Data to insert: " + patientMedicament.toString());

        db.collection("medicament_patient")
                .add(patientMedicament)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "✅ Patient-Medicament relation created with ID: " + documentReference.getId());

                    // Vérifier que le document a bien été créé
                    documentReference.get().addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            Log.d(TAG, "✅ Verified: Document exists in Firestore");
                            Log.d(TAG, "Document data: " + doc.getData().toString());
                        } else {
                            Log.e(TAG, "❌ Document was not created properly");
                        }
                    });

                    showSuccessAndNavigateBack(medName, totalQuantity);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error creating patient-medicament relation", e);
                    Log.e(TAG, "Error message: " + e.getMessage());
                    showErrorAndReset("Erreur lors de l'ajout: " + e.getMessage());
                });
    }

    private void showSuccessAndNavigateBack(String medName, String totalQuantity) {
        requireActivity().runOnUiThread(() -> {
            Toast.makeText(requireContext(),
                    "✅ Médicament ajouté avec succès!\n" +
                            "Nom: " + medName + "\n" +
                            "Stock: " + totalQuantity + "\n" +
                            "Prises: " + intakeTimes.size() + " fois/jour",
                    Toast.LENGTH_LONG).show();

            // Notifier que les données ont changé
            Bundle result = new Bundle();
            result.putBoolean("medicationAdded", true);
            result.putString("medicationName", medName);
            getParentFragmentManager().setFragmentResult("medicationAddedKey", result);

            // Fermer le fragment
            if (getActivity() != null) {
                if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                    getParentFragmentManager().popBackStack();
                } else if (getActivity() instanceof androidx.appcompat.app.AppCompatActivity) {
                    getActivity().onBackPressed();
                } else if (getParentFragment() != null) {
                    if (getParentFragment() instanceof androidx.fragment.app.DialogFragment) {
                        ((androidx.fragment.app.DialogFragment) getParentFragment()).dismiss();
                    }
                } else {
                    getActivity().finish();
                }
            }

            Log.d(TAG, "✅ Navigation back completed");
        });
    }

    private void showErrorAndReset(String errorMessage) {
        requireActivity().runOnUiThread(() -> {
            Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
            btnAddMedication.setEnabled(true);
            btnAddMedication.setText("✓ Ajouter le médicament");
        });
    }

    private String getFileNameFromUri(Uri uri) {
        String fileName = null;
        if (uri.getScheme().equals("content")) {
            android.database.Cursor cursor = requireContext().getContentResolver()
                    .query(uri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }
        if (fileName == null) {
            fileName = uri.getPath();
            int cut = fileName.lastIndexOf('/');
            if (cut != -1) {
                fileName = fileName.substring(cut + 1);
            }
        }
        return fileName;
    }
}