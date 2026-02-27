package com.example.primer3;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.RequestViewHolder> {
    private final List<RequestItem> requestList;

    public RequestAdapter(List<RequestItem> requestList) {
        this.requestList = requestList;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        RequestItem requestItem = requestList.get(position);
        holder.leaveTypeTextView.setText(requestItem.getLeaveType());
        holder.leaveDateTextView.setText(requestItem.getLeaveDate());
        holder.statusTextView.setText(requestItem.getStatus());

        if ("Approved".equals(requestItem.getStatus())) {
            holder.statusTextView.setTextColor(Color.GREEN);
        } else if ("Cancelled".equals(requestItem.getStatus())) {
            holder.statusTextView.setTextColor(Color.RED);
        }

        if (requestItem.getCancellationReason() != null) {
            holder.expandIcon.setVisibility(View.VISIBLE);
            holder.cancellationReasonTextView.setText(requestItem.getCancellationReason());
            if (requestItem.isExpanded()) {
                holder.cancellationReasonTextView.setVisibility(View.VISIBLE);
                holder.expandIcon.setRotation(180f);
            } else {
                holder.cancellationReasonTextView.setVisibility(View.GONE);
                holder.expandIcon.setRotation(0f);
            }
            holder.expandIcon.setOnClickListener(v -> {
                requestItem.setExpanded(!requestItem.isExpanded());
                notifyItemChanged(position);
            });
        } else {
            holder.expandIcon.setVisibility(View.GONE);
            holder.cancellationReasonTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class RequestViewHolder extends RecyclerView.ViewHolder {
        TextView leaveTypeTextView;
        TextView leaveDateTextView;
        TextView statusTextView;
        ImageView expandIcon;
        TextView cancellationReasonTextView;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            leaveTypeTextView = itemView.findViewById(R.id.leaveTypeTextView);
            leaveDateTextView = itemView.findViewById(R.id.leaveDateTextView);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            expandIcon = itemView.findViewById(R.id.expandIcon);
            cancellationReasonTextView = itemView.findViewById(R.id.cancellationReasonTextView);
        }
    }
}
