package com.example.eldra.ui.patient;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.eldra.R;
import com.example.eldra.data.model.Medicaments;
import com.example.eldra.ui.viewmodel.RappelMedicamentViewModel;
import com.example.eldra.utils.AlarmHelper;
import com.google.android.material.button.MaterialButton;

import org.w3c.dom.Text;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RappelMedicamentActivity extends AppCompatActivity {

    TextView timeText;
    TextView timeBadge;
    TextView medicationName;
    TextView dosageText;
    ImageView medicationImage;
    MaterialButton takeNowButton;
    MaterialButton postponeButton;
    MaterialButton dismissButton;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rappel_medicament);

        // Initialisation des vues
        timeText = findViewById(R.id.timeText);
        timeBadge = findViewById(R.id.timeBadge);
        medicationName = findViewById(R.id.medicationName);
        dosageText = findViewById(R.id.dosageText);
        medicationImage = findViewById(R.id.medicationImage);
        takeNowButton = findViewById(R.id.takeNowButton);
        postponeButton = findViewById(R.id.postponeButton);
        dismissButton = findViewById(R.id.dismissButton);

        // Heure depuis l'Intent
        long heurePrevue = getIntent().getLongExtra("heurePrevue", -1);
        if (heurePrevue != -1) {
            String heureFormattee = formatTime(heurePrevue);
            timeText.setText(heureFormattee);
            timeBadge.setText(heureFormattee);
        }

        // ViewModel
        RappelMedicamentViewModel viewModel = new ViewModelProvider(this).get(RappelMedicamentViewModel.class);

        // Observer les données du médicament
        viewModel.getMedicamentLiveData().observe(this, medicament -> {
            if (medicament != null) {
                updateUI(medicament);
            }
        });

        // Appeler la récupération depuis Firestore
        String medicamentId = getIntent().getStringExtra("medicamentId");

        viewModel.getMedicament(medicamentId);

        //récupéraion depuis Intent
        String patientId=getIntent().getStringExtra("patientId");

        // Boutons
        takeNowButton.setOnClickListener(v -> {
            Toast.makeText(this,"Médicament pris ✔", Toast.LENGTH_SHORT).show();
            viewModel.handleMedicamentAction(medicamentId,patientId,heurePrevue,"PRIS");
        });

        postponeButton.setOnClickListener(v -> {
            Toast.makeText(this,"Médicament postposé ⏳", Toast.LENGTH_SHORT).show();
            viewModel.handleMedicamentAction(medicamentId,patientId,heurePrevue,"POSTPONED");

        });

        dismissButton.setOnClickListener(v -> {
            Toast.makeText(this,"Médicament ignoré ❌", Toast.LENGTH_SHORT).show();
            viewModel.handleMedicamentAction(medicamentId,patientId,heurePrevue,"SAUTE");
        });
    }

    private String formatTime(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date(millis));
    }

    private void updateUI(Medicaments medicament){
        medicationName.setText(medicament.getNom());
        dosageText.setText("Dosage : " + medicament.getDosage());

        Glide.with(this)
                .load(medicament.getImageUrl())
                .placeholder(R.drawable.placeholder_medication)
                .into(medicationImage);
    }
}

