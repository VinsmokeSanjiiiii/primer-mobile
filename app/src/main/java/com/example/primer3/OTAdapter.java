package com.example.primer3;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.models.OTRequest;
import java.util.ArrayList;

public class OTAdapter extends RecyclerView.Adapter<OTAdapter.OTViewHolder> {

    private Context context;
    private ArrayList<OTRequest> otList;

    public OTAdapter(Context context, ArrayList<OTRequest> otList) {
        this.context = context;
        this.otList = otList;
    }

    @NonNull
    @Override
    public OTViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_ot, parent, false);
        return new OTViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OTViewHolder holder, int position) {
        OTRequest request = otList.get(position);

        // Bind Data
        holder.tvDate.setText(request.getOT_Date());
        holder.tvHours.setText(request.getOT_Time() + " Hours");
        holder.tvStatus.setText(request.getOT_Status());

        // Status Color Coding
        String status = request.getOT_Status();
        if (status != null) {
            if (status.equalsIgnoreCase("Approved")) {
                holder.tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
            } else if (status.equalsIgnoreCase("Declined")) {
                holder.tvStatus.setTextColor(Color.RED);
            } else {
                holder.tvStatus.setTextColor(Color.parseColor("#FFA726")); // Orange
            }
        }
    }

    @Override
    public int getItemCount() {
        return otList.size();
    }

    public static class OTViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvHours, tvStatus;

        public OTViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_ot_date);
            tvHours = itemView.findViewById(R.id.tv_ot_hours);
            tvStatus = itemView.findViewById(R.id.tv_ot_status);
        }
    }
}