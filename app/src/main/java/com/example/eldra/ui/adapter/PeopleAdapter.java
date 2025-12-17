package com.example.eldra.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.PersonWithRelation;

import java.util.ArrayList;
import java.util.List;

/**
 * PeopleAdapter - Adapter pour afficher la liste des personnes supervisées
 *
 * Responsabilités :
 * 1. Afficher chaque personne dans une carte (item_person_card.xml)
 * 2. Gérer l'affichage du badge "Pending acceptance"
 * 3. Gérer les clics sur les cartes
 */
public class PeopleAdapter extends RecyclerView.Adapter<PeopleAdapter.PersonViewHolder> {

    private List<PersonWithRelation> peopleList;
    private OnPersonClickListener clickListener;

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

    @NonNull
    @Override
    public PersonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflater le layout item_person_card.xml
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_person_card, parent, false);
        return new PersonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PersonViewHolder holder, int position) {
        PersonWithRelation person = peopleList.get(position);
        holder.bind(person, clickListener);
    }

    @Override
    public int getItemCount() {
        return peopleList.size();
    }

    /**
     * ViewHolder - Représente une carte personne
     */
    static class PersonViewHolder extends RecyclerView.ViewHolder {

        private TextView tvPersonName;
        private TextView tvPersonRelation;
        private TextView tvPendingStatus;
        private ImageView ivChevron;

        public PersonViewHolder(@NonNull View itemView) {
            super(itemView);

            // Récupérer les références des vues
            tvPersonName = itemView.findViewById(R.id.tv_person_name);
            tvPersonRelation = itemView.findViewById(R.id.tv_person_relation);
            tvPendingStatus = itemView.findViewById(R.id.tv_pending_status);
            ivChevron = itemView.findViewById(R.id.iv_chevron);
        }

        /**
         * Lie les données d'une personne aux vues
         */
        public void bind(PersonWithRelation person, OnPersonClickListener clickListener) {

            // ========== NOM COMPLET ==========
            String fullName = person.getFullName();
            tvPersonName.setText(fullName);

            // ========== RELATION ==========
            // Afficher "Moi" pour le superviseur, sinon le nom de la relation
            String relationText = person.isMe ? "Moi" : person.nomRelation;
            tvPersonRelation.setText(relationText);

            // ========== BADGE "EN ATTENTE D'ACCEPTATION" ==========
            // Visible uniquement si statut = "pending" ET ce n'est pas "Moi"
            if (person.isPending() && !person.isMe) {
                tvPendingStatus.setVisibility(View.VISIBLE);
                tvPendingStatus.setText("En attente d'acceptation");
            } else {
                tvPendingStatus.setVisibility(View.GONE);
            }

            // ========== CLIC SUR LA CARTE ==========
            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onPersonClick(person);
                }
            });
        }
    }
}