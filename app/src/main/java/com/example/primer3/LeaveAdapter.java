package com.example.primer3;

import android.content.Context;
import android.graphics.Color;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.primer3.agent.OnBoard;
import java.util.List;

public class LeaveAdapter extends ArrayAdapter<OnBoard.LeaveRequest> {
    public LeaveAdapter(Context context, List<Object> leaveRequests) {
        super(context, 0);
    }
    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        OnBoard.LeaveRequest request = getItem(position);
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_leave_request, parent, false);
        }
        TextView leaveDetailsTextView = convertView.findViewById(R.id.leaveDetailsTextView);
        assert request != null;
        String leaveDetails = String.format("%s | %s | %s", request.leaveType, request.leaveDate, request.status);
        SpannableString spannableString = new SpannableString(leaveDetails);
        int statusStart = leaveDetails.lastIndexOf("|") + 2;
        int statusEnd = leaveDetails.length();
        if ("Approved".equals(request.status)) {
            spannableString.setSpan(new ForegroundColorSpan(Color.GREEN), statusStart, statusEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if ("Declined".equals(request.status)) {
            spannableString.setSpan(new ForegroundColorSpan(Color.RED), statusStart, statusEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        leaveDetailsTextView.setText(spannableString);
        return convertView;
    }
}
