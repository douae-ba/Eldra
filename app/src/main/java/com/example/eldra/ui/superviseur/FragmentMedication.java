package com.example.eldra.ui.superviseur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.Medication;
import com.example.eldra.ui.adapters.MedicationSupervisorAdapter;
import com.example.eldra.ui.viewmodel.MedicationViewModel;

import java.util.List;

public class FragmentMedication extends Fragment {
    private RecyclerView recyclerView;
    private MedicationViewModel viewModel;
    private MedicationSupervisorAdapter adapter;
    private String patientId;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            patientId = getArguments().getString("patientId");
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_medication, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewMedications);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new MedicationSupervisorAdapter();
        recyclerView.setAdapter(adapter);

        return view;
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(MedicationViewModel.class);

        viewModel.getMedication().observe(getViewLifecycleOwner(), this::updateMedications);

        if (patientId != null) {
            viewModel.loadMedicationsForPatient(patientId);
        }
    }

    private void updateMedications(List<Medication> medications) {
        adapter.setMedications(medications);
    }
}