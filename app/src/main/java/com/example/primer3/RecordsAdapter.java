package com.example.primer3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecordsAdapter extends RecyclerView.Adapter<RecordsAdapter.RecordViewHolder> {
    private final List<AttendanceRecord> recordsList;
    private static final String DATE_FMT = "M/d/yyyy";
    private OnItemClickListener listener;

    public RecordsAdapter(List<AttendanceRecord> recordsList) {
        this.recordsList = recordsList;
    }
    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }
    @NonNull
    @Override
    public RecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_record, parent, false);
        return new RecordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordViewHolder holder, int position) {
        AttendanceRecord record = recordsList.get(position);

        holder.dateText.setText(record.getDateIn());
        holder.timeInText.setText(record.getTimeIn());
        holder.timeOutText.setText(record.getTimeOut() != null ? record.getTimeOut() : "");
        holder.totalHoursText.setText(record.getTotalHours());

        try {
            Date date = new SimpleDateFormat(DATE_FMT, Locale.getDefault()).parse(record.getDateIn());
            String dayOfWeek = new SimpleDateFormat("EEE", Locale.getDefault()).format(date).toUpperCase();
            holder.dayOfWeekText.setText(dayOfWeek);
        } catch (ParseException e) {
            holder.dayOfWeekText.setText("");
        }

        if (!"None".equals(record.getNote())) {
            holder.noteTextView.setText("Note: " + record.getNote());
            holder.expandIcon.setVisibility(View.VISIBLE);
            holder.expandIcon.setOnClickListener(v -> {
                if (holder.noteTextView.getVisibility() == View.GONE) {
                    holder.noteTextView.setVisibility(View.VISIBLE);
                } else {
                    holder.noteTextView.setVisibility(View.GONE);
                }
            });
        } else {
            holder.noteTextView.setVisibility(View.GONE);
            holder.expandIcon.setVisibility(View.GONE);
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return recordsList.size();
    }

    static class RecordViewHolder extends RecyclerView.ViewHolder {
        TextView dayOfWeekText, dateText, timeInText, timeOutText, totalHoursText, noteTextView;
        ImageView expandIcon;

        RecordViewHolder(@NonNull View itemView) {
            super(itemView);
            dayOfWeekText = itemView.findViewById(R.id.dayOfWeekText);
            dateText = itemView.findViewById(R.id.dateText);
            timeInText = itemView.findViewById(R.id.timeInText);
            timeOutText = itemView.findViewById(R.id.timeOutText);
            totalHoursText = itemView.findViewById(R.id.totalHoursText);
            noteTextView = itemView.findViewById(R.id.noteTextView);
            expandIcon = itemView.findViewById(R.id.expandIcon);
        }
    }
}
