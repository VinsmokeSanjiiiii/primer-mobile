package com.example.primer3;

import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TakenCoverageAdapter extends RecyclerView.Adapter<TakenCoverageAdapter.TakenCoverageViewHolder> {
    private List<CoverageItem> takenCoverageList;
    private OnCancelClickListener cancelClickListener;
    public interface OnCancelClickListener {
        void onCancelClick(CoverageItem item);
    }
    public void setOnCancelClickListener(OnCancelClickListener listener) {
        this.cancelClickListener = listener;
    }
    public TakenCoverageAdapter(List<CoverageItem> takenCoverageList) {
        this.takenCoverageList = takenCoverageList;
    }
    @NonNull
    @Override
    public TakenCoverageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_taken_coverage, parent, false);
        return new TakenCoverageViewHolder(view);
    }
    @Override
    public void onBindViewHolder(@NonNull TakenCoverageViewHolder holder, int position) {
        CoverageItem item = takenCoverageList.get(position);
        Log.d("TakenCoverageAdapterDebug", "Binding item: " + item.getCoverageID());
        String displayText = item.getPosition() + " | "
                + item.getCoverageDate() + " at "
                + item.getCoverageTime() + " | Hours: "
                + item.getForCoverageHours()
                + " | ";
        holder.coverageTextView.setText(displayText);
        holder.statusTextView.setText(item.getCoverageStatus());
        holder.statusTextView.setTextColor(Color.GREEN);
        holder.actionTextView.setText("Cancel");
        holder.actionTextView.setTextColor(Color.RED);
        holder.actionTextView.setClickable(true);
        holder.actionTextView.setOnClickListener(v -> {
            if (cancelClickListener != null) {
                cancelClickListener.onCancelClick(item);
            }
        });
    }
    @Override
    public int getItemCount() {
        return takenCoverageList.size();
    }
    public void updateList(List<CoverageItem> newList) {
        this.takenCoverageList = newList;
        Log.d("TakenCoverageAdapterDebug", "List updated with " + newList.size() + " items");
        notifyDataSetChanged();
    }
    public static class TakenCoverageViewHolder extends RecyclerView.ViewHolder {
        TextView coverageTextView;
        TextView statusTextView;
        TextView actionTextView;
        public TakenCoverageViewHolder(View itemView) {
            super(itemView);
            coverageTextView = itemView.findViewById(R.id.coverageTextView);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            actionTextView = itemView.findViewById(R.id.actionTextView);
        }
    }
}

