package com.example.primer3;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.models.CoverageItem;
import com.example.primer3.utils.CoverageUtils;
import java.util.ArrayList;
import java.util.List;

public class CoverageHistoryAdapter extends RecyclerView.Adapter<CoverageHistoryAdapter.ViewHolder> {

    private List<CoverageItem> list;
    private final Context context;

    public CoverageHistoryAdapter(Context context, List<CoverageItem> list) {
        this.context = context;
        this.list = list;
    }

    public void updateList(List<CoverageItem> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Reusing item_ot.xml as it has similar structure (Date, Status, Duration)
        // Or create a new item_coverage_history.xml if fields differ significantly
        View view = LayoutInflater.from(context).inflate(R.layout.item_ot, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CoverageItem item = list.get(position);

        holder.tvDate.setText(item.getCoverageDate());
        holder.tvStatus.setText(item.getStatus());

        // Use utility for safe formatting
        String duration = CoverageUtils.formatDuration(item.getForCoverageHours());
        String type = item.getType() != null ? item.getType() : "Coverage";
        holder.tvInfo.setText(type + " • " + duration);

        // Status Coloring
        String status = item.getStatus();
        if ("Approved".equalsIgnoreCase(status)) {
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
        } else if ("Rejected".equalsIgnoreCase(status)) {
            holder.tvStatus.setTextColor(Color.RED);
        } else {
            holder.tvStatus.setTextColor(Color.parseColor("#FFA726")); // Orange
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvInfo, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // Mapping to item_ot IDs for now
            tvDate = itemView.findViewById(R.id.tv_ot_date);
            tvInfo = itemView.findViewById(R.id.tv_ot_hours); // Using hours view for Type + Hours
            tvStatus = itemView.findViewById(R.id.tv_ot_status);
        }
    }
}