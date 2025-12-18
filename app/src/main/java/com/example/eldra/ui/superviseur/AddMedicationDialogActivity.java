package com.example.eldra.ui.superviseur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.example.eldra.R;

public class AddMedicationDialogActivity extends AppCompatActivity {

    private TextView tabManualEntry;
    private TextView tabScanBarcode;
    private View tabIndicator;
    private FrameLayout fragmentContainer;

    private String patientId;
    private String patientName;
    private String patientRelation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_add_medication);

        // Récupérer les informations du patient
        patientId = getIntent().getStringExtra("patientId");
        patientName = getIntent().getStringExtra("patientName");
        patientRelation = getIntent().getStringExtra("patientRelation");

        initializeViews();
        setupListeners();

        // Charger le fragment de scan par défaut
        loadFragment(new ScanBarcodeFragment());
    }

    private void initializeViews() {
        tabManualEntry = findViewById(R.id.tabManualEntry);
        tabScanBarcode = findViewById(R.id.tabScanBarcode);
        tabIndicator = findViewById(R.id.tabIndicator);
        fragmentContainer = findViewById(R.id.fragmentContainer);

        ImageButton btnClose = findViewById(R.id.btnClose);
        btnClose.setOnClickListener(v -> finish());
    }

    private void setupListeners() {
        tabManualEntry.setOnClickListener(v -> {
            selectTab(tabManualEntry);
            loadFragment(new ManualEntryFragment());
        });

        tabScanBarcode.setOnClickListener(v -> {
            selectTab(tabScanBarcode);
            loadFragment(new ScanBarcodeFragment());
        });
    }

    private void selectTab(TextView selectedTab) {
        // Réinitialiser tous les tabs
        tabManualEntry.setBackgroundResource(android.R.color.transparent);
        tabManualEntry.setTextColor(getResources().getColor(R.color.gray));

        tabScanBarcode.setBackgroundResource(android.R.color.transparent);
        tabScanBarcode.setTextColor(getResources().getColor(R.color.gray));

        // Activer le tab sélectionné
        selectedTab.setBackgroundResource(R.drawable.tab_selected_bg);
        selectedTab.setTextColor(getResources().getColor(R.color.black));
    }

    private void loadFragment(Fragment fragment) {
        // Passer les informations du patient au fragment
        Bundle bundle = new Bundle();
        bundle.putString("patientId", patientId);
        bundle.putString("patientName", patientName);
        bundle.putString("patientRelation", patientRelation);
        fragment.setArguments(bundle);

        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getPatientRelation() {
        return patientRelation;
    }
}