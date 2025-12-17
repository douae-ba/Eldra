package com.example.eldra;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.data.datasource.firebase.FirebasePatientSource;
import com.example.eldra.data.model.PersonWithRelation;
import com.example.eldra.ui.adapter.PeopleAdapter;
import com.example.eldra.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/**
 * PeopleFragment - Fragment pour afficher les personnes supervisées
 *
 * Responsabilités :
 * 1. Charger la liste des personnes supervisées depuis Firebase
 * 2. Afficher "Moi" (le superviseur lui-même) en premier
 * 3. Gérer le bouton "Ajouter une personne à superviser"
 * 4. Afficher le popup pour ajouter une personne par ID
 * 5. Gérer les clics sur les cartes (TODO: ouvrir interface médicaments)
 */
public class PeopleFragment extends Fragment {

    private static final String TAG = "PeopleFragment";

    // ========== VUES ==========
    private RecyclerView recyclerView;
    private TextView tvNoPeople;
    private MaterialButton btnAddPerson;

    // ========== DONNÉES ==========
    private PeopleAdapter adapter;
    private FirebasePatientSource patientSource;
    private SessionManager sessionManager;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_people, container, false);

        // Initialiser les services
        sessionManager = new SessionManager(requireContext());
        patientSource = new FirebasePatientSource();
        currentUserId = sessionManager.getUserId();

        // Initialiser les vues
        recyclerView = view.findViewById(R.id.recycler_people);
        tvNoPeople = view.findViewById(R.id.tv_no_people);
        btnAddPerson = view.findViewById(R.id.btn_add_person);

        // Configurer le RecyclerView
        setupRecyclerView();

        // Configurer le bouton "Ajouter une personne"
        btnAddPerson.setOnClickListener(v -> showAddPersonDialog());

        // Charger les personnes supervisées
        loadSupervisedPeople();

        return view;
    }

    /**
     * Configure le RecyclerView avec l'adapter
     */
    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        // Créer l'adapter avec le listener de clic
        adapter = new PeopleAdapter(person -> {
            // Quand on clique sur une personne
            onPersonClick(person);
        });

        recyclerView.setAdapter(adapter);
    }

    /**
     * Charge la liste des personnes supervisées depuis Firebase
     */
    private void loadSupervisedPeople() {
        Log.d(TAG, "🔄 Chargement des personnes supervisées...");

        // Afficher un indicateur de chargement (optionnel)
        showLoadingState();

        // Appeler Firebase pour récupérer la liste
        // includeSelf = true pour ajouter "Moi" en premier
        patientSource.getSupervisedPeople(
                currentUserId,
                true,  // Inclure "Moi"
                new FirebasePatientSource.OnPeopleLoadedListener() {
                    @Override
                    public void onSuccess(List<PersonWithRelation> people) {
                        Log.d(TAG, "✅ " + people.size() + " personnes chargées");

                        // Mettre à jour l'adapter
                        adapter.setPeopleList(people);

                        // Afficher ou cacher le message "Aucune personne"
                        if (people.isEmpty()) {
                            showNoPeopleMessage();
                        } else {
                            showPeopleList();
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.e(TAG, "❌ Erreur chargement personnes: " + error);
                        Toast.makeText(requireContext(),
                                "Erreur de chargement : " + error,
                                Toast.LENGTH_SHORT).show();

                        showNoPeopleMessage();
                    }
                }
        );
    }

    /**
     * Affiche le message "Aucune personne"
     */
    private void showNoPeopleMessage() {
        recyclerView.setVisibility(View.GONE);
        tvNoPeople.setVisibility(View.VISIBLE);
    }

    /**
     * Affiche la liste des personnes
     */
    private void showPeopleList() {
        recyclerView.setVisibility(View.VISIBLE);
        tvNoPeople.setVisibility(View.GONE);
    }

    /**
     * Affiche un état de chargement (optionnel)
     */
    private void showLoadingState() {
        // TODO : Ajouter un ProgressBar si nécessaire
        recyclerView.setVisibility(View.GONE);
        tvNoPeople.setVisibility(View.GONE);
    }

    /**
     * Gère le clic sur une carte personne
     */
    private void onPersonClick(PersonWithRelation person) {
        Log.d(TAG, "👆 Clic sur: " + person.getFullName());

        // TODO : Ouvrir l'interface de gestion des médicaments pour cette personne
        // TODO : Afficher le bouton "Me localiser" (localisation)
        // TODO : Afficher le bouton "Bilan médicaments" (popup)

        Toast.makeText(requireContext(),
                "Ouvrir médicaments pour " + person.getFullName(),
                Toast.LENGTH_SHORT).show();
    }

    // ========== POPUP "AJOUTER UNE PERSONNE À SUPERVISER" ==========

    /**
     * Affiche le dialogue pour ajouter une personne
     */
    private void showAddPersonDialog() {
        // Inflater le layout du dialogue
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_person, null);

        // Récupérer les vues du dialogue
        TextInputEditText etUserId = dialogView.findViewById(R.id.et_user_id);
        Spinner spinnerRelationship = dialogView.findViewById(R.id.spinner_relationship);
        MaterialButton btnSendRequest = dialogView.findViewById(R.id.btn_send_request);

        // Configurer le Spinner avec les options de relation
        setupRelationshipSpinner(spinnerRelationship);

        // Créer le dialogue
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();

        // Gérer le bouton "Envoyer la demande"
        btnSendRequest.setOnClickListener(v -> {
            String userId = etUserId.getText().toString().trim();
            String relationship = spinnerRelationship.getSelectedItem().toString();

            // Valider les champs
            if (userId.isEmpty()) {
                etUserId.setError("Veuillez entrer un ID utilisateur");
                etUserId.requestFocus();
                return;
            }

            if (relationship.equals("Sélectionnez la relation")) {
                Toast.makeText(requireContext(),
                        "Veuillez sélectionner une relation",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Envoyer la demande
            sendRelationRequest(userId, relationship, dialog);
        });

        dialog.show();
    }

    /**
     * Configure le Spinner avec les types de relations (EN FRANÇAIS)
     */
    private void setupRelationshipSpinner(Spinner spinner) {
        // Liste des relations possibles EN FRANÇAIS
        String[] relationships = {
                "Sélectionnez la relation",
                "Mère",
                "Père",
                "Frère",
                "Sœur",
                "Tante",
                "Oncle",
                "Grand-mère",
                "Grand-père",
                "Ami(e)",
                "Voisin(e)",
                "Autre"
        };

        // Créer un adapter pour le Spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                relationships
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    /**
     * Envoie une demande de relation à Firebase
     */
    private void sendRelationRequest(String supervisedUserId,
                                     String relationship,
                                     AlertDialog dialog) {

        Log.d(TAG, "📤 Envoi demande: " + supervisedUserId + " (" + relationship + ")");

        // Désactiver le bouton pendant le chargement
        dialog.setCancelable(false);

        // Afficher un message de chargement
        Toast.makeText(requireContext(),
                "Envoi de la demande...",
                Toast.LENGTH_SHORT).show();

        // Appeler Firebase
        patientSource.createRelationRequest(
                currentUserId,
                supervisedUserId,
                relationship,
                new FirebasePatientSource.OnRelationRequestListener() {
                    @Override
                    public void onSuccess(String relationId) {
                        Log.d(TAG, "✅ Demande envoyée avec succès: " + relationId);

                        // Fermer le dialogue
                        dialog.dismiss();

                        // Afficher un message de succès
                        Toast.makeText(requireContext(),
                                "Demande envoyée ! En attente d'acceptation.",
                                Toast.LENGTH_LONG).show();

                        // Recharger la liste pour afficher la nouvelle personne
                        loadSupervisedPeople();
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.e(TAG, "❌ Erreur envoi demande: " + error);

                        // Réactiver le dialogue
                        dialog.setCancelable(true);

                        // Afficher l'erreur
                        Toast.makeText(requireContext(),
                                error,
                                Toast.LENGTH_LONG).show();
                    }
                }
        );
    }
}