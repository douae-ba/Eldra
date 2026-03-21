package com.example.eldra.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.PersonWithRelation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PeopleAdapter - Adapter pour afficher la liste des personnes supervisées
 *
 * Responsabilités :
 * 1. Afficher chaque personne dans une carte (item_person_card.xml)
 * 2. Gérer l'affichage du badge "Pending acceptance"
 * 3. Gérer les clics sur les cartes
 * 4. ✅ NOUVEAU : Gérer le mode sélection pour suppression multiple
 */
public class PeopleAdapter extends RecyclerView.Adapter<PeopleAdapter.PersonViewHolder> {

    private List<PersonWithRelation> peopleList;
    private OnPersonClickListener clickListener;

    // ✅ NOUVEAU : Mode sélection
    private boolean isSelectionMode = false;
    private Set<String> selectedItems = new HashSet<>();

    /**
     * Interface pour gérer les clics sur les cartes
     */
    public interface OnPersonClickListener {
        void onPersonClick(PersonWithRelation person);
    }

    /**
     * Constructeur
     */
    public PeopleAdapter(OnPersonClickListener clickListener) {
        this.peopleList = new ArrayList<>();
        this.clickListener = clickListener;
    }

    /**
     * Met à jour la liste complète
     */
    public void setPeopleList(List<PersonWithRelation> newList) {
        this.peopleList.clear();
        if (newList != null) {
            this.peopleList.addAll(newList);
        }
        notifyDataSetChanged();
    }

    /**
     * Ajoute une personne à la liste
     */
    public void addPerson(PersonWithRelation person) {
        this.peopleList.add(person);
        notifyItemInserted(peopleList.size() - 1);
    }

    /**
     * Supprime une personne de la liste
     */
    public void removePerson(int position) {
        if (position >= 0 && position < peopleList.size()) {
            peopleList.remove(position);
            notifyItemRemoved(position);
        }
    }

    // ✅ NOUVEAU : Activer/Désactiver le mode sélection
    public void setSelectionMode(boolean enabled) {
        isSelectionMode = enabled;
        if (!enabled) {
            selectedItems.clear();
        }
        notifyDataSetChanged();
    }

    // ✅ NOUVEAU : Vérifier si on est en mode sélection
    public boolean isSelectionMode() {
        return isSelectionMode;
    }

    // ✅ NOUVEAU : Obtenir les IDs sélectionnés
    public List<String> getSelectedUserIds() {
        return new ArrayList<>(selectedItems);
    }

    // ✅ NOUVEAU : Obtenir le nombre d'éléments sélectionnés
    public int getSelectedCount() {
        return selectedItems.size();
    }

    @NonNull
    @Override
    public PersonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_person, parent, false);
        return new PersonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PersonViewHolder holder, int position) {
        PersonWithRelation person = peopleList.get(position);
        holder.bind(person, clickListener, isSelectionMode, selectedItems);
    }

    @Override
    public int getItemCount() {
        return peopleList.size();
    }

    /**
     * ViewHolder - Représente une carte personne
     * ✅ MODIFIÉ : Ajout de la checkbox et gestion mode sélection
     */
    class PersonViewHolder extends RecyclerView.ViewHolder {

        private TextView tvPersonName;
        private TextView tvPersonRelation;
        private TextView tvPendingStatus;
        private ImageView ivChevron;
        private CheckBox checkboxSelect; // ✅ NOUVEAU

        public PersonViewHolder(@NonNull View itemView) {
            super(itemView);

            // Récupérer les références des vues
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            tvPersonRelation = itemView.findViewById(R.id.tvRelation);
            tvPendingStatus = itemView.findViewById(R.id.tvPendingStatus);
            ivChevron = itemView.findViewById(R.id.ivArrow);
            checkboxSelect = itemView.findViewById(R.id.cbSelect); // NOUVEAU
        }

        /**
         * Lie les données d'une personne aux vues
         * ✅ MODIFIÉ : Ajout des paramètres pour le mode sélection
         */
        public void bind(PersonWithRelation person, OnPersonClickListener clickListener,
                         boolean isSelectionMode, Set<String> selectedItems) {

            // ========== NOM COMPLET ==========
            String fullName = person.getFullName();
            tvPersonName.setText(fullName);

            // ========== RELATION ==========
            String relationText = person.isMe ? "Moi" : person.nomRelation;
            tvPersonRelation.setText(relationText);

            // ========== BADGE "EN ATTENTE D'ACCEPTATION" ==========
            if (person.isPending() && !person.isMe) {
                tvPendingStatus.setVisibility(View.VISIBLE);
                tvPendingStatus.setText("En attente d'acceptation");
            } else {
                tvPendingStatus.setVisibility(View.GONE);
            }

            // ========== ✅ NOUVEAU : GESTION MODE SÉLECTION ==========
            if (isSelectionMode) {
                // Mode sélection activé
                checkboxSelect.setVisibility(View.VISIBLE);
                ivChevron.setVisibility(View.GONE);

                // Cocher/Décocher selon l'état
                checkboxSelect.setChecked(selectedItems.contains(person.userId));

                // Clic sur la carte → Toggle sélection
                itemView.setOnClickListener(v -> {
                    if (selectedItems.contains(person.userId)) {
                        selectedItems.remove(person.userId);
                        checkboxSelect.setChecked(false);
                    } else {
                        selectedItems.add(person.userId);
                        checkboxSelect.setChecked(true);
                    }
                });

                // Clic sur la checkbox → Toggle sélection
                checkboxSelect.setOnClickListener(v -> {
                    if (checkboxSelect.isChecked()) {
                        selectedItems.add(person.userId);
                    } else {
                        selectedItems.remove(person.userId);
                    }
                });

            } else {
                // Mode normal
                checkboxSelect.setVisibility(View.GONE);
                ivChevron.setVisibility(View.VISIBLE);

                // Clic normal sur la carte
                itemView.setOnClickListener(v -> {
                    if (clickListener != null) {
                        clickListener.onPersonClick(person);
                    }
                });
            }
        }
    }
}