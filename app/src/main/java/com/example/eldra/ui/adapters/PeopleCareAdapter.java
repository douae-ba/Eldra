package com.example.eldra.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eldra.R;
import com.example.eldra.data.model.PersonWithRelation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Adapter pour l'interface de gestion des personnes avec Accept/Reject
 * ✅ MODIFIÉ : Ajout du mode sélection pour suppression multiple
 */
public class PeopleCareAdapter extends RecyclerView.Adapter<PeopleCareAdapter.PersonViewHolder> {

    private List<PersonWithRelation> people = new ArrayList<>();
    private OnPersonClickListener listener;

    // ✅ NOUVEAU : Mode sélection
    private boolean isSelectionMode = false;
    private Set<String> selectedItems = new HashSet<>();

    /**
     * Interface pour gérer les interactions
     */
    public interface OnPersonClickListener {
        void onPersonClick(PersonWithRelation person);
    }

    public void setOnPersonClickListener(OnPersonClickListener listener) {
        this.listener = listener;
    }

    /**
     * Met à jour la liste complète des personnes
     */
    public void submitList(List<PersonWithRelation> newPeople) {
        this.people = newPeople != null ? newPeople : new ArrayList<>();
        notifyDataSetChanged();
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
        PersonWithRelation person = people.get(position);
        holder.bind(person, listener, isSelectionMode, selectedItems);
    }

    @Override
    public int getItemCount() {
        return people.size();
    }

    /**
     * ViewHolder
     * MODIFIÉ : Ajout de la checkbox et gestion du mode sélection
     */
    class PersonViewHolder extends RecyclerView.ViewHolder {
        TextView tvPersonName;
        TextView tvRelation;
        TextView tvPendingStatus;
        CheckBox cbSelect;  //  NOUVEAU
        ImageView ivArrow;  // NOUVEAU

        public PersonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            tvRelation = itemView.findViewById(R.id.tvRelation);
            tvPendingStatus = itemView.findViewById(R.id.tvPendingStatus);
            cbSelect = itemView.findViewById(R.id.cbSelect);  // NOUVEAU
            ivArrow = itemView.findViewById(R.id.ivArrow);  // NOUVEAU
        }

        /**
         * ✅ MODIFIÉ : Ajout de la gestion du mode sélection
         */
        public void bind(PersonWithRelation person, OnPersonClickListener listener,
                         boolean isSelectionMode, Set<String> selectedItems) {

            // ========== NOM COMPLET ==========
            tvPersonName.setText(person.getFullName());

            // ========== RELATION ==========
            if (person.isMe) {
                tvRelation.setText("Moi-même");
                tvPersonName.setTextColor(0xFF2196F3);  // Bleu pour "Moi"
                tvRelation.setTextColor(0xFF2196F3);
            } else {
                tvPersonName.setTextColor(0xFF212121);  // Noir normal
                tvRelation.setTextColor(0xFF757575);    // Gris normal

                if (person.nomRelation != null && !person.nomRelation.isEmpty()) {
                    tvRelation.setText(person.nomRelation);
                } else {
                    tvRelation.setText("");
                }
            }

            // ========== MODE SÉLECTION ==========
            if (isSelectionMode) {
                // ✅ Cacher le badge "En attente" en mode sélection
                tvPendingStatus.setVisibility(View.GONE);

                // Empêcher la sélection de "Moi" pour suppression
                if (person.isMe) {
                    cbSelect.setVisibility(View.GONE);
                    ivArrow.setVisibility(View.VISIBLE);

                    itemView.setOnClickListener(v -> {
                        Toast.makeText(v.getContext(),
                                "Vous ne pouvez pas vous supprimer",
                                Toast.LENGTH_SHORT).show();
                    });
                } else {
                    // Mode sélection normal pour les autres personnes
                    cbSelect.setVisibility(View.VISIBLE);
                    ivArrow.setVisibility(View.GONE);

                    cbSelect.setChecked(selectedItems.contains(person.userId));

                    itemView.setOnClickListener(v -> {
                        if (selectedItems.contains(person.userId)) {
                            selectedItems.remove(person.userId);
                            cbSelect.setChecked(false);
                        } else {
                            selectedItems.add(person.userId);
                            cbSelect.setChecked(true);
                        }
                    });

                    cbSelect.setOnClickListener(v -> {
                        if (cbSelect.isChecked()) {
                            selectedItems.add(person.userId);
                        } else {
                            selectedItems.remove(person.userId);
                        }
                    });
                }

            } else {
                // ========== MODE NORMAL ==========
                cbSelect.setVisibility(View.GONE);
                ivArrow.setVisibility(View.VISIBLE);

                // ✅ NOUVEAU : Afficher le badge "En attente" si statut = pending
                if (person.isPending() && !person.isMe) {
                    tvPendingStatus.setVisibility(View.VISIBLE);
                    tvPendingStatus.setText("En attente");
                } else {
                    tvPendingStatus.setVisibility(View.GONE);
                }

                // Clic normal sur la carte
                itemView.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onPersonClick(person);
                    }
                });
            }
        }
    }
}