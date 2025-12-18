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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.bumptech.glide.Glide;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ScanBarcodeFragment extends Fragment {

    private static final String TAG = "ScanBarcodeFragment";
    private static final int CAMERA_PERMISSION_REQUEST = 100;

    private MaterialButton btnScanbarcode, btnAddMedication, btnUploadImage;
    private TextView tvScannedMedication, tvTimesLabel;
    private EditText etMedicationName, etMedicationDescription, etTotalQuantity, etDose;
    private ImageView ivMedicationImage;
    private Spinner spinnerTimesPerDay;
    private LinearLayout timeEntriesContainer;
    private ImageButton btnIncrease, btnDecrease;

    private OkHttpClient httpClient;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private StorageReference storageRef;

    private String scannedBarcode = "";
    private String medicationName = "";
    private String medicationDescription = "";
    private String patientId = "";
    private String imageUrl = "";
    private Uri selectedImageUri = null;
    private boolean isBarcodeScanned = false;

    private List<String> intakeTimes = new ArrayList<>();

    // Launcher pour sélectionner une image
    private ActivityResultLauncher<String> imagePickerLauncher;

    public ScanBarcodeFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        httpClient = new OkHttpClient();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        storageRef = storage.getReference();

        // Récupérer le patientId passé par Intent ou Bundle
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

        // Initialiser le launcher pour sélectionner une image
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        ivMedicationImage.setImageURI(uri);
                        Log.d(TAG, "Image selected: " + uri.toString());
                    }
                }
        );

        Log.d(TAG, "Fragment created");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_scan_barcode, container, false);

        // Initialize views
        btnScanbarcode = view.findViewById(R.id.btnScanbarcode);
        btnAddMedication = view.findViewById(R.id.btnAddMedication);
        btnUploadImage = view.findViewById(R.id.btnUploadImage);
        tvScannedMedication = view.findViewById(R.id.tvScannedMedication);
        tvTimesLabel = view.findViewById(R.id.tvTimesLabel);
        etMedicationName = view.findViewById(R.id.etMedicationName);
        etMedicationDescription = view.findViewById(R.id.etMedicationDescription);
        etTotalQuantity = view.findViewById(R.id.etTotalQuantity);
        etDose = view.findViewById(R.id.etDose);
        ivMedicationImage = view.findViewById(R.id.ivmedicationImage);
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
            timesPerDay.add(i + " time" + (i > 1 ? "s" : "") + " per day");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                requireContext(),
                R.layout.spinner_item,
                timesPerDay
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(android.R.color.black));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = (TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(android.R.color.black));
                return view;
            }
        };
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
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

        tvTimesLabel.setVisibility(View.VISIBLE);

        // Heures par défaut
        String[] defaultTimes = {"08:00", "12:00", "16:00", "20:00", "10:00", "14:00"};

        for (int i = 0; i < count; i++) {
            View timeFieldView = getLayoutInflater().inflate(R.layout.item_time_picker, timeEntriesContainer, false);

            TextView tvTimeLabel = timeFieldView.findViewById(R.id.tvTimeLabel);
            MaterialButton btnPickTime = timeFieldView.findViewById(R.id.btnPickTime);

            tvTimeLabel.setText("Time " + (i + 1));

            String defaultTime = i < defaultTimes.length ? defaultTimes[i] : "12:00";
            btnPickTime.setText(defaultTime);
            intakeTimes.add(defaultTime);

            int finalI = i;
            btnPickTime.setOnClickListener(v -> showTimePicker(btnPickTime, finalI));

            timeEntriesContainer.addView(timeFieldView);
        }
    }

    private void showTimePicker(MaterialButton button, int index) {
        String currentTime = button.getText().toString();
        String[] parts = currentTime.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                requireContext(),
                (view, selectedHour, selectedMinute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);
                    button.setText(time);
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
        btnScanbarcode.setOnClickListener(v -> {
            Log.d(TAG, "Scan button clicked");
            startBarcodeScanner();
        });

        btnUploadImage.setOnClickListener(v -> {
            Log.d(TAG, "Upload image button clicked");
            imagePickerLauncher.launch("image/*");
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

    private void startBarcodeScanner() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(requireContext(),
                    android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Requesting camera permission");
                requestPermissions(
                        new String[]{android.Manifest.permission.CAMERA},
                        CAMERA_PERMISSION_REQUEST
                );
                return;
            }
        }

        Log.d(TAG, "Starting barcode scanner");
        IntentIntegrator integrator = IntentIntegrator.forSupportFragment(this);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES);
        integrator.setPrompt("Scannez le code-barres du médicament");
        integrator.setCameraId(0);
        integrator.setBeepEnabled(true);
        integrator.setBarcodeImageEnabled(false);
        integrator.setOrientationLocked(true);
        integrator.setCaptureActivity(CaptureActivityPortrait.class);
        integrator.initiateScan();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Camera permission granted");
                startBarcodeScanner();
            } else {
                Log.d(TAG, "Camera permission denied");
                Toast.makeText(requireContext(),
                        "La permission caméra est requise pour scanner les codes-barres",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        Log.d(TAG, "onActivityResult called - requestCode: " + requestCode + ", resultCode: " + resultCode);

        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Log.d(TAG, "Scan cancelled by user");
                Toast.makeText(requireContext(), "Scan annulé", Toast.LENGTH_SHORT).show();
            } else {
                scannedBarcode = result.getContents();
                isBarcodeScanned = true;
                Log.d(TAG, "Barcode scanned: " + scannedBarcode);
                Toast.makeText(requireContext(), "Code scanné: " + scannedBarcode, Toast.LENGTH_SHORT).show();
                fetchMedicationInfo(scannedBarcode);
            }
        } else {
            Log.d(TAG, "IntentResult is null, calling super");
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void fetchMedicationInfo(String barcode) {
        Log.d(TAG, "Fetching medication info for barcode: " + barcode);

        requireActivity().runOnUiThread(() -> {
            tvScannedMedication.setText("⏳ Chargement...");
            tvScannedMedication.setVisibility(View.VISIBLE);
        });

        String url = "https://world.openfoodfacts.org/api/v0/product/" + barcode + ".json";
        Log.d(TAG, "API URL: " + url);

        Request request = new Request.Builder().url(url).build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "API request failed", e);
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(),
                            "Erreur de connexion: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    tvScannedMedication.setText("✓ Code: " + barcode);
                    tvScannedMedication.setVisibility(View.VISIBLE);
                    etMedicationName.setText("Produit scanné");
                    medicationName = "Produit scanné: " + barcode;
                    showImageUploadOption();
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response)
                    throws IOException {
                Log.d(TAG, "API response received - Code: " + response.code());

                if (response.isSuccessful() && response.body() != null) {
                    String jsonData = response.body().string();
                    Log.d(TAG, "Response data: " + jsonData.substring(0, Math.min(200, jsonData.length())));
                    parseProductInfo(jsonData);
                } else {
                    Log.w(TAG, "Product not found or API error");
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(requireContext(),
                                "Produit non trouvé dans la base",
                                Toast.LENGTH_SHORT).show();
                        tvScannedMedication.setText("✓ Code: " + barcode);
                        tvScannedMedication.setVisibility(View.VISIBLE);
                        etMedicationName.setText("Médicament");
                        medicationName = "Produit: " + barcode;
                        showImageUploadOption();
                    });
                }
            }
        });
    }

    private void parseProductInfo(String jsonData) {
        try {
            JSONObject jsonObject = new JSONObject(jsonData);
            int status = jsonObject.getInt("status");

            Log.d(TAG, "Parsing product info - Status: " + status);

            if (status == 1) {
                JSONObject product = jsonObject.getJSONObject("product");

                medicationName = product.optString("product_name", "Produit Inconnu");
                String brand = product.optString("brands", "");
                String quantity = product.optString("quantity", "");
                String imageUrlFromApi = product.optString("image_url", "");

                medicationDescription = "";
                if (!brand.isEmpty()) {
                    medicationDescription += "Marque: " + brand + ". ";
                }
                medicationDescription += "Produit scanné via code-barres";

                Log.d(TAG, "Product found - Name: " + medicationName + ", Brand: " + brand);

                requireActivity().runOnUiThread(() -> {
                    String displayText = "✓ " + medicationName;
                    if (!brand.isEmpty()) {
                        displayText += " (" + brand + ")";
                    }
                    tvScannedMedication.setText(displayText);
                    tvScannedMedication.setVisibility(View.VISIBLE);

                    etMedicationName.setText(medicationName);
                    etMedicationDescription.setText(medicationDescription);

                    if (!quantity.isEmpty()) {
                        String numericQuantity = quantity.replaceAll("[^0-9]", "");
                        Log.d(TAG, "Extracted quantity: " + numericQuantity);
                        if (!numericQuantity.isEmpty()) {
                            etTotalQuantity.setText(numericQuantity);
                        }
                    }

                    // Charger l'image si disponible
                    if (!imageUrlFromApi.isEmpty()) {
                        imageUrl = imageUrlFromApi;
                        ivMedicationImage.setVisibility(View.VISIBLE);
                        Glide.with(requireContext())
                                .load(imageUrlFromApi)
                                .placeholder(R.drawable.placeholder_medication)
                                .into(ivMedicationImage);
                    }

                    showImageUploadOption();
                    Toast.makeText(requireContext(),
                            "✅ Médicament scanné avec succès!",
                            Toast.LENGTH_SHORT).show();
                });
            } else {
                Log.w(TAG, "Product status is 0 (not found)");
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(),
                            "Produit non trouvé dans la base de données",
                            Toast.LENGTH_SHORT).show();
                    tvScannedMedication.setText("✓ Code-barres: " + scannedBarcode);
                    tvScannedMedication.setVisibility(View.VISIBLE);
                    etMedicationName.setText("Médicament");
                    medicationName = "Produit Inconnu";
                    showImageUploadOption();
                });
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON", e);
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(),
                        "Erreur lors de l'analyse des données",
                        Toast.LENGTH_SHORT).show();
                tvScannedMedication.setText("✓ Code: " + scannedBarcode);
                tvScannedMedication.setVisibility(View.VISIBLE);
                etMedicationName.setText("Médicament");
                showImageUploadOption();
            });
        }
    }

    private void showImageUploadOption() {
        ivMedicationImage.setVisibility(View.VISIBLE);
        btnUploadImage.setVisibility(View.VISIBLE);
    }

    private void validateAndAddMedication() {
        // ============================================
        // VALIDATION CRITIQUE: SCAN OBLIGATOIRE
        // ============================================
        if (!isBarcodeScanned || scannedBarcode.isEmpty()) {
            Toast.makeText(requireContext(),
                    "⚠️ Vous devez d'abord scanner le code-barres du produit!",
                    Toast.LENGTH_LONG).show();

            // Mettre en évidence le bouton de scan
            btnScanbarcode.requestFocus();

            Log.w(TAG, "Medication addition blocked: No barcode scanned");
            return;
        }

        String medName = etMedicationName.getText().toString().trim();
        String customDescription = etMedicationDescription.getText().toString().trim();
        String totalQuantity = etTotalQuantity.getText().toString().trim();
        String dose = etDose.getText().toString().trim();

        Log.d(TAG, "Validating medication - Name: " + medName + ", Quantity: " + totalQuantity);
        Log.d(TAG, "Barcode scanned: " + isBarcodeScanned + ", Barcode: " + scannedBarcode);

        // Vérifier l'ID patient
        if (patientId.isEmpty()) {
            Toast.makeText(requireContext(),
                    "⚠️ Erreur: ID patient manquant",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Validation du nom du médicament
        if (medName.isEmpty()) {
            etMedicationName.setError("Le nom du médicament est obligatoire");
            etMedicationName.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez entrer le nom du médicament",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Validation de la quantité
        if (totalQuantity.isEmpty()) {
            etTotalQuantity.setError("Requis");
            etTotalQuantity.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez entrer la quantité totale",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Validation de la dose
        if (dose.isEmpty() || Integer.parseInt(dose) < 1) {
            etDose.setError("Doit être au moins 1");
            etDose.requestFocus();
            Toast.makeText(requireContext(),
                    "⚠️ La dose doit être au moins 1",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Validation des heures de prise
        if (intakeTimes.isEmpty()) {
            Toast.makeText(requireContext(),
                    "⚠️ Veuillez sélectionner au moins une heure de prise",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Mettre à jour le nom et la description
        medicationName = medName;

        // Utiliser la description personnalisée si fournie, sinon utiliser celle de l'API
        if (!customDescription.isEmpty()) {
            medicationDescription = customDescription;
            Log.d(TAG, "Using custom description: " + customDescription);
        } else if (medicationDescription.isEmpty()) {
            medicationDescription = "Médicament ajouté via code-barres: " + scannedBarcode;
        }

        // Upload image si sélectionnée, sinon sauvegarder directement
        if (selectedImageUri != null) {
            uploadImageAndSaveMedication(totalQuantity, dose);
        } else {
            saveMedicationToFirebase(totalQuantity, dose, imageUrl.isEmpty() ?
                    "@drawable/placeholder_medication" : imageUrl);
        }
    }

    private void uploadImageAndSaveMedication(String totalQuantity, String dose) {
        btnAddMedication.setEnabled(false);
        btnAddMedication.setText("Uploading image...");

        String fileName = "medications/" + UUID.randomUUID().toString() + ".jpg";
        StorageReference imageRef = storageRef.child(fileName);

        imageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String uploadedImageUrl = uri.toString();
                        Log.d(TAG, "Image uploaded successfully: " + uploadedImageUrl);
                        saveMedicationToFirebase(totalQuantity, dose, uploadedImageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error uploading image", e);
                    Toast.makeText(requireContext(),
                            "Erreur upload image, sauvegarde sans image...",
                            Toast.LENGTH_SHORT).show();
                    saveMedicationToFirebase(totalQuantity, dose, "@drawable/placeholder_medication");
                });
    }

    private void saveMedicationToFirebase(String totalQuantity, String dose, String finalImageUrl) {
        btnAddMedication.setEnabled(false);
        btnAddMedication.setText("Enregistrement...");

        // Utiliser TOUJOURS le code-barres scanné comme ID
        String medicamentId = scannedBarcode;

        Log.d(TAG, "Starting save process - MedicamentId: " + medicamentId);
        Log.d(TAG, "PatientId: " + patientId);
        Log.d(TAG, "Medication name: " + medicationName);
        Log.d(TAG, "Medication description: " + medicationDescription);
        Log.d(TAG, "Total quantity: " + totalQuantity);
        Log.d(TAG, "Intake times: " + intakeTimes.toString());
        Log.d(TAG, "Barcode scanned: " + isBarcodeScanned);

        db.collection("Medicaments")
                .document(medicamentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (!documentSnapshot.exists()) {
                        Log.d(TAG, "Medicament does not exist, creating new one");

                        Map<String, Object> medicament = new HashMap<>();
                        medicament.put("nom", medicationName);
                        medicament.put("description", medicationDescription);
                        medicament.put("dosage", dose + " mg");
                        medicament.put("imageUrl", finalImageUrl);
                        medicament.put("medicamentId", medicamentId);
                        medicament.put("barcode", scannedBarcode);

                        Log.d(TAG, "Medicament data to save: " + medicament.toString());

                        db.collection("Medicaments")
                                .document(medicamentId)
                                .set(medicament)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "✅ Medicament created successfully in Firestore");
                                    createPatientMedicamentRelation(medicamentId, totalQuantity, dose);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "❌ Error creating medicament", e);
                                    showErrorAndReset("Erreur lors de la création du médicament: " + e.getMessage());
                                });
                    } else {
                        Log.d(TAG, "Medicament already exists, skipping creation");
                        createPatientMedicamentRelation(medicamentId, totalQuantity, dose);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error checking medicament existence", e);
                    showErrorAndReset("Erreur de connexion: " + e.getMessage());
                });
    }

    private void createPatientMedicamentRelation(String medicamentId, String totalQuantity, String dose) {
        Log.d(TAG, "=== Creating Patient-Medicament Relation ===");
        Log.d(TAG, "MedicamentId: " + medicamentId);
        Log.d(TAG, "PatientId: " + patientId);
        Log.d(TAG, "Stock: " + totalQuantity);
        Log.d(TAG, "Intake times: " + intakeTimes.toString());

        // D'abord vérifier si la relation existe déjà
        db.collection("medicament_patient")
                .whereEqualTo("medicamentId", medicamentId)
                .whereEqualTo("patientId", patientId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Query completed. Found " + queryDocumentSnapshots.size() + " existing relations");

                    if (!queryDocumentSnapshots.isEmpty()) {
                        // La relation existe déjà, mettre à jour le stock et les heures
                        Log.d(TAG, "⚠️ Relation already exists, updating...");
                        String documentId = queryDocumentSnapshots.getDocuments().get(0).getId();

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("stock", Integer.parseInt(totalQuantity));
                        updates.put("heuresDePrise", intakeTimes);

                        Log.d(TAG, "Updating document: " + documentId);
                        Log.d(TAG, "Update data: " + updates.toString());

                        db.collection("medicament_patient")
                                .document(documentId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "✅ Relation updated successfully");
                                    showSuccessAndNavigateBack(totalQuantity);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "❌ Error updating relation", e);
                                    showErrorAndReset("Erreur lors de la mise à jour: " + e.getMessage());
                                });
                    } else {
                        // La relation n'existe pas, créer une nouvelle
                        Log.d(TAG, "✅ No existing relation found, creating new one");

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

                                    showSuccessAndNavigateBack(totalQuantity);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "❌ Error creating patient-medicament relation", e);
                                    Log.e(TAG, "Error message: " + e.getMessage());
                                    Log.e(TAG, "Error type: " + e.getClass().getName());
                                    showErrorAndReset("Erreur lors de l'ajout: " + e.getMessage());
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error checking existing relation", e);
                    Log.e(TAG, "Query error message: " + e.getMessage());
                    showErrorAndReset("Erreur de vérification: " + e.getMessage());
                });
    }

    private void showSuccessAndNavigateBack(String totalQuantity) {
        requireActivity().runOnUiThread(() -> {
            // Afficher le message de succès
            Toast.makeText(requireContext(),
                    "✅ Médicament ajouté avec succès!\n" +
                            "Nom: " + medicationName + "\n" +
                            "Code-barres: " + scannedBarcode + "\n" +
                            "Stock: " + totalQuantity + "\n" +
                            "Prises: " + intakeTimes.size() + " fois/jour",
                    Toast.LENGTH_LONG).show();

            // Notifier que les données ont changé
            Bundle result = new Bundle();
            result.putBoolean("medicationAdded", true);
            result.putString("medicationName", medicationName);
            result.putString("barcode", scannedBarcode);
            getParentFragmentManager().setFragmentResult("medicationAddedKey", result);

            // Fermer immédiatement le fragment/popup
            if (getActivity() != null) {
                // Si c'est un fragment dans un BackStack
                if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                    getParentFragmentManager().popBackStack();
                }
                // Si c'est une activité ou un DialogFragment
                else if (getActivity() instanceof androidx.appcompat.app.AppCompatActivity) {
                    getActivity().onBackPressed();
                }
                // Si c'est un Dialog/BottomSheet
                else if (getParentFragment() != null) {
                    if (getParentFragment() instanceof androidx.fragment.app.DialogFragment) {
                        ((androidx.fragment.app.DialogFragment) getParentFragment()).dismiss();
                    }
                }
                // Sinon fermer l'activité
                else {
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
            btnAddMedication.setText("Add Medication");
        });
    }

    private void resetForm() {
        Log.d(TAG, "Resetting form");
        scannedBarcode = "";
        medicationName = "";
        medicationDescription = "";
        imageUrl = "";
        selectedImageUri = null;
        intakeTimes.clear();
        isBarcodeScanned = false;

        tvScannedMedication.setVisibility(View.GONE);
        ivMedicationImage.setVisibility(View.GONE);
        btnUploadImage.setVisibility(View.GONE);
        tvTimesLabel.setVisibility(View.GONE);

        etMedicationName.setText("");
        etMedicationDescription.setText("");
        etTotalQuantity.setText("");
        etDose.setText("1");
        spinnerTimesPerDay.setSelection(0);
        timeEntriesContainer.removeAllViews();
        ivMedicationImage.setImageResource(R.drawable.placeholder_medication);
    }
}