package com.example.eldra.ui.viewmodel.profile;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.eldra.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public class ChangePhoneFragment extends Fragment {

    private TextView tvCurrentPhone;
    private TextInputEditText etPhoneOrCode;
    private MaterialButton btnAction;

    private FirebaseAuth auth;
    private FirebaseUser user;
    private String verificationId;
    private boolean isVerifying = false;
    private String newPhoneNumber;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_change_phone, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        auth = FirebaseAuth.getInstance();
        user = auth.getCurrentUser();

        tvCurrentPhone = view.findViewById(R.id.tvCurrentPhone);
        etPhoneOrCode = view.findViewById(R.id.etPhoneOrCode);
        btnAction = view.findViewById(R.id.btnSendOrVerify);

        if (user != null && user.getPhoneNumber() != null) {
            tvCurrentPhone.setText(user.getPhoneNumber());
        } else {
            tvCurrentPhone.setText("Non lié");
        }

        btnAction.setOnClickListener(v -> {
            if (!isVerifying) {
                newPhoneNumber = etPhoneOrCode.getText().toString().trim();
                if (!isValidPhoneNumber(newPhoneNumber)) {
                    Toast.makeText(getContext(), "Entrez un numéro de téléphone valide au format +212XXXXXXXXX", Toast.LENGTH_SHORT).show();
                    return;
                }

                PhoneAuthOptions options = PhoneAuthOptions.newBuilder(auth)
                        .setPhoneNumber(newPhoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(requireActivity())
                        .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            @Override
                            public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                                etPhoneOrCode.setText(credential.getSmsCode());
                            }

                            @Override
                            public void onVerificationFailed(@NonNull FirebaseException e) {
                                Toast.makeText(getContext(), "Échec de la vérification : " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }

                            @Override
                            public void onCodeSent(@NonNull String id,
                                                   @NonNull PhoneAuthProvider.ForceResendingToken token) {
                                verificationId = id;
                                isVerifying = true;
                                etPhoneOrCode.setText("");
                                etPhoneOrCode.setHint("Entrez le code de vérification");
                                etPhoneOrCode.setInputType(InputType.TYPE_CLASS_NUMBER);
                                btnAction.setText("Vérifier et mettre à jour");
                                Toast.makeText(getContext(), "Code envoyé à " + newPhoneNumber, Toast.LENGTH_SHORT).show();
                            }
                        })
                        .build();

                PhoneAuthProvider.verifyPhoneNumber(options);

            } else {
                String code = etPhoneOrCode.getText().toString().trim();
                if (TextUtils.isEmpty(code) || verificationId == null) {
                    Toast.makeText(getContext(), "Entrez le code de vérification", Toast.LENGTH_SHORT).show();
                    return;
                }

                PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
                if (user != null) {
                    user.updatePhoneNumber(credential)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(getContext(), "Numéro de téléphone mis à jour", Toast.LENGTH_SHORT).show();
                                requireActivity().onBackPressed();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(getContext(), "Échec de la mise à jour : " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }
        });
    }

    private boolean isValidPhoneNumber(String phone) {
        // Accepte +212 suivi de 9 chiffres (format marocain)
        return Pattern.matches("^\\+212[5-7][0-9]{8}$", phone);
    }
}