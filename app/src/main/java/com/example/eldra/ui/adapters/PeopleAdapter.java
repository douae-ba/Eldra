package com.example.eldra.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.eldra.R;
import com.example.eldra.data.model.PeopleCareItem;
import java.util.ArrayList;
import java.util.List;

public class PeopleAdapter extends RecyclerView.Adapter<PeopleAdapter.PersonViewHolder> {

    private List<PeopleCareItem> people = new ArrayList<>();
    private OnPersonClickListener listener;

    // ⚠️ On travaille maintenant avec PeopleCareItem
    public interface OnPersonClickListener {
        void onPersonClick(PeopleCareItem person);
        void onAcceptClick(PeopleCareItem person);
        void onRejectClick(PeopleCareItem person);
    }

    public void setOnPersonClickListener(OnPersonClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<PeopleCareItem> newPeople) {
        this.people = newPeople != null ? newPeople : new ArrayList<>();
        notifyDataSetChanged();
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
        PeopleCareItem person = people.get(position);

        holder.tvPersonName.setText(person.name);

        // Afficher la relation ou le rôle
        if (person.relationship != null && !person.relationship.isEmpty()) {
            holder.tvRelation.setText(person.relationship);
        } else if (person.role != null) {
            holder.tvRelation.setText(person.role);
        } else {
            holder.tvRelation.setText("");
        }

        // Gérer l'affichage selon le statut
        if ("pending".equals(person.status) && !"Moi-même".equals(person.role)) {
            holder.tvPendingStatus.setVisibility(View.VISIBLE);
            holder.btnAccept.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
            holder.tvPendingStatus.setText("En attente");
        } else if ("accepted".equals(person.status)) {
            holder.tvPendingStatus.setVisibility(View.GONE);
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
        } else if ("Moi-même".equals(person.role)) {
            holder.tvPendingStatus.setVisibility(View.GONE);
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
            holder.tvRelation.setText("Moi-même");
        } else {
            // Par défaut, cacher tout
            holder.tvPendingStatus.setVisibility(View.GONE);
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
        }

        // Gestion des clics
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPersonClick(person);
            }
        });

        holder.btnAccept.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAcceptClick(person);
            }
        });

        holder.btnReject.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRejectClick(person);
            }
        });
    }

    @Override
    public int getItemCount() {
        return people.size();
    }

    static class PersonViewHolder extends RecyclerView.ViewHolder {
        TextView tvPersonName;
        TextView tvRelation;
        TextView tvPendingStatus;
        Button btnAccept;
        Button btnReject;

        public PersonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            tvRelation = itemView.findViewById(R.id.tvRelation);
            tvPendingStatus = itemView.findViewById(R.id.tvPendingStatus);
            btnAccept = itemView.findViewById(R.id.btnAccept);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
