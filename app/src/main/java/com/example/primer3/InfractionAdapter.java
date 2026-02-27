package com.example.primer3;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.models.Infraction;
import java.util.List;

public class InfractionAdapter extends RecyclerView.Adapter<InfractionAdapter.ViewHolder> {
    private final Context context;
    private final List<Infraction> infractionList;

    public InfractionAdapter(Context context, List<Infraction> infractionList) {
        this.context = context;
        this.infractionList = infractionList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_infraction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Infraction infraction = infractionList.get(position);

        holder.type.setText(infraction.getInfractionType());
        holder.date.setText(infraction.getInfractionDate());
        holder.lostMinutes.setText("Lost Minutes: " + infraction.getLostminutes());
        holder.notes.setText(infraction.getNotes() != null ? infraction.getNotes() : "No notes");
    }

    @Override
    public int getItemCount() {
        return infractionList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView type, date, lostMinutes, notes;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            type = itemView.findViewById(R.id.infraction_type);
            date = itemView.findViewById(R.id.infraction_date);
            lostMinutes = itemView.findViewById(R.id.infraction_lost_minutes);
            notes = itemView.findViewById(R.id.infraction_notes);
        }
    }
}