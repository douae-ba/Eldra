package com.example.eldra.ui.viewmodel.profile;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.model.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class UserInfoFragment extends Fragment {

    private TextInputEditText etFirstName, etLastName, etDob;
    private MaterialButton btnSave;
    private final Calendar calendar = Calendar.getInstance();
    private AppDatabase db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_user_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etFirstName = view.findViewById(R.id.etFirstName);
        etLastName = view.findViewById(R.id.etLastName);
        etDob = view.findViewById(R.id.etDob);
        btnSave = view.findViewById(R.id.btnSave);

        db = AppDatabase.getDatabase(requireContext());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String uid = user.getUid();

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            etFirstName.setText(doc.getString("firstName"));
                            etLastName.setText(doc.getString("lastName"));
                            etDob.setText(doc.getString("dob"));
                        }
                    });
        }

        etDob.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    requireContext(),
                    (DatePicker view1, int year, int month, int dayOfMonth) -> {
                        calendar.set(Calendar.YEAR, year);
                        calendar.set(Calendar.MONTH, month);
                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        etDob.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            dialog.show();
        });

        btnSave.setOnClickListener(v -> {
            String firstName = etFirstName.getText().toString().trim();
            String lastName = etLastName.getText().toString().trim();
            String dob = etDob.getText().toString().trim();

            if (TextUtils.isEmpty(firstName) || TextUtils.isEmpty(lastName)) {
                Toast.makeText(getContext(), "Le prénom et le nom de famille sont requis", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser user1 = FirebaseAuth.getInstance().getCurrentUser();
            if (user1 != null) {
                String uid = user1.getUid();

                Map<String, Object> updates = new HashMap<>();
                updates.put("firstName", firstName);
                updates.put("lastName", lastName);
                updates.put("dob", dob);

                FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .update(updates)
                        .addOnSuccessListener(unused -> {
                            Toast.makeText(getContext(), "Profil mis à jour", Toast.LENGTH_SHORT).show();

                            // Mettre à jour Room
                            new Thread(() -> {
                                User localUser = db.userDao().getUserById(uid);
                                if (localUser != null) {
                                    localUser.setFirstName(firstName);
                                    localUser.setLastName(lastName);
                                    db.userDao().update(localUser);
                                }
                            }).start();

                            // Rediriger en utilisant la méthode loadFragment de ProfileActivity
                            ((ProfileActivity) requireActivity()).loadFragment(new ProfileMenuFragment(), true);
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(getContext(), "Échec de la mise à jour : " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }
}