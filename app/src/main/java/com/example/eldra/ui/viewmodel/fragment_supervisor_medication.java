package com.example.eldra.ui.viewmodel;

import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.eldra.R;

public class fragment_supervisor_medication extends Fragment {

    private FragmentSupervisorMedicationViewModel mViewModel;

    public static fragment_supervisor_medication newInstance() {
        return new fragment_supervisor_medication();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_fragment_supervisor_medication, container, false);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mViewModel = new ViewModelProvider(this).get(FragmentSupervisorMedicationViewModel.class);
        // TODO: Use the ViewModel
    }

}