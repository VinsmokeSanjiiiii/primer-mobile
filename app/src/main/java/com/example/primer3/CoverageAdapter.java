package com.example.primer3;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CoverageAdapter extends RecyclerView.Adapter<CoverageAdapter.CoverageViewHolder> {
    private List<CoverageItem> coverageList;
    private OnTakeOverClickListener takeOverClickListener;
    public interface OnTakeOverClickListener {
        void onTakeOverClick(CoverageItem item);
    }
    public void setOnTakeOverClickListener(OnTakeOverClickListener listener) {
        this.takeOverClickListener = listener;
    }
    public CoverageAdapter(List<CoverageItem> coverageList) {
        this.coverageList = coverageList;
    }
    @NonNull
    @Override
    public CoverageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_coverage, parent, false);
        return new CoverageViewHolder(view);
    }
    @SuppressLint("SetTextI18n")

    @Override
    public void onBindViewHolder(@NonNull CoverageViewHolder holder, int position) {
        CoverageItem item = coverageList.get(position);
        Log.d("CoverageAdapterDebug", "Binding item: " + item.getCoverageID());

        String requesterName = item.getRequesterName();
        if (requesterName != null && !requesterName.isEmpty()) {
            holder.requesterNameTextView.setText("Cover for: " + requesterName);
            holder.requesterNameTextView.setVisibility(View.VISIBLE);
        } else {
            holder.requesterNameTextView.setVisibility(View.GONE);
        }

        String displayText;
        if ("Tech Issue".equals(item.getCoverageType())) {
            displayText = item.getPosition() + " (Tech Issue) | "
                    + item.getCoverageDate() + " at "
                    + item.getCoverageTime() + " | Hours Lost: "
                    + item.getForCoverageHours();

            holder.coverageTextView.setTextColor(Color.parseColor("#FFA500"));
        } else {
            displayText = item.getPosition() + " | "
                    + item.getCoverageDate() + " at "
                    + item.getCoverageTime() + " | Hours: "
                    + item.getForCoverageHours();

            holder.coverageTextView.setTextColor(Color.BLACK);
        }
        holder.coverageTextView.setText(displayText);

        if ("Available".equalsIgnoreCase(item.getCoverageStatus())) {
            holder.actionTextView.setText("Cover");
            holder.actionTextView.setTextColor(Color.BLUE);
            holder.actionTextView.setClickable(true);
            holder.actionTextView.setOnClickListener(v -> {
                if (takeOverClickListener != null) {
                    takeOverClickListener.onTakeOverClick(item);
                }
            });
        } else if ("Ongoing".equalsIgnoreCase(item.getCoverageStatus())) {
            holder.actionTextView.setText("Ongoing");
            holder.actionTextView.setTextColor(Color.GREEN);
            holder.actionTextView.setClickable(false);
        } else if ("Completed".equalsIgnoreCase(item.getCoverageStatus())) {
            holder.actionTextView.setText("Completed");
            holder.actionTextView.setTextColor(Color.GRAY);
            holder.actionTextView.setClickable(false);
        }
    }
    @Override
    public int getItemCount() {
        return coverageList.size();
    }
    public void updateList(List<CoverageItem> newList) {
        this.coverageList = newList;
        Log.d("CoverageAdapterDebug", "List updated with " + newList.size() + " items");
        notifyDataSetChanged();
    }
    public static class CoverageViewHolder extends RecyclerView.ViewHolder {
        TextView coverageTextView;
        TextView actionTextView;
        TextView requesterNameTextView;
        public CoverageViewHolder(View itemView) {
            super(itemView);
            coverageTextView = itemView.findViewById(R.id.coverageTextView);
            actionTextView = itemView.findViewById(R.id.actionTextView);
            requesterNameTextView = itemView.findViewById(R.id.requesterNameTextView);
        }
    }
}
