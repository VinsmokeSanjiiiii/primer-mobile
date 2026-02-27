package com.example.primer3.agent;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.example.primer3.BaseActivity;
import com.example.primer3.LeaveAdapter;
import com.example.primer3.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChangeLeaveActivity extends BaseActivity {
    private String employeeId;
    private LeaveAdapter leaveAdapter;
    private List<Object> requests;
    private Object selectedRequest;
    private String newDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_leave);

        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        ListView leaveListView = findViewById(R.id.leaveListView);
        Button changeLeaveButton = findViewById(R.id.changeLeaveButton);
        TextView back = findViewById(R.id.back);

        requests = new ArrayList<>();
        leaveAdapter = new LeaveAdapter(this, requests);
        leaveListView.setAdapter(leaveAdapter);

        employeeId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("Employee_ID_Number", "");

        fetchRequests();

        changeLeaveButton.setOnClickListener(v -> Toast.makeText(this, "Please select the date you want to change.", Toast.LENGTH_SHORT).show());

        leaveListView.setOnItemClickListener((parent, view, position, id) -> {
            selectedRequest = requests.get(position);
            confirmSelectedDate();
        });

        back.setOnClickListener(view -> finish());
    }

    private void fetchRequests() {
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance()
                .getReference("LeaveRequests");
        DatabaseReference otRequestRef = FirebaseDatabase.getInstance()
                .getReference("OTRequests");
        leaveRequestRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                requests.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    if (employeeId.equals(employeeIdFromRequest)) {
                        String status = child.child("status").getValue(String.class);
                        if ("Approved".equals(status) || "Declined".equals(status)) {
                            OnBoard.LeaveRequest request = child.getValue(OnBoard.LeaveRequest.class);
                            if (request != null) {
                                requests.add(request);
                            }
                        }
                    }
                }
                leaveAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChangeLeaveActivity.this, "Failed to fetch leave requests.", Toast.LENGTH_SHORT).show();
            }
        });
        otRequestRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    if (employeeId.equals(employeeIdFromRequest)) {
                        String status = child.child("status").getValue(String.class);
                        if ("Approved".equals(status) || "Declined".equals(status)) {
                            OnBoard.OTRequest request = child.getValue(OnBoard.OTRequest.class);
                            if (request != null) {
                                requests.add(request);
                            }
                        }
                    }
                }
                leaveAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChangeLeaveActivity.this, "Failed to fetch OT requests.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmSelectedDate() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Date Selection")
                .setMessage("Are you sure this is the date you want to change?")
                .setPositiveButton("Yes", (dialog, which) -> selectNewDate())
                .setNegativeButton("No", null)
                .show();
    }

    private void selectNewDate() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year, monthOfYear, dayOfMonth) -> {
            Calendar newCalendar = Calendar.getInstance();
            newCalendar.set(year, monthOfYear, dayOfMonth);
            SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy", Locale.US);
            newDate = sdf.format(newCalendar.getTime());
            confirmChangeRequest();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));

        datePickerDialog.show();
    }

    private void confirmChangeRequest() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Change Request")
                .setMessage("Are you sure you want to change the date to " + newDate + "?")
                .setPositiveButton("Yes", (dialog, which) -> updateRequest(selectedRequest, newDate))
                .setNegativeButton("No", null)
                .show();
    }

    private void updateRequest(Object request, String newDate) {
        DatabaseReference requestRef;
        if (request instanceof OnBoard.LeaveRequest) {
            OnBoard.LeaveRequest leaveRequest = (OnBoard.LeaveRequest) request;
            requestRef = FirebaseDatabase.getInstance()
                    .getReference("LeaveRequests").child(employeeId).child(leaveRequest.requestId);
        } else if (request instanceof OnBoard.OTRequest) {
            OnBoard.OTRequest otRequest = (OnBoard.OTRequest) request;
            requestRef = FirebaseDatabase.getInstance()
                    .getReference("OTRequests").child(employeeId).child(otRequest.requestId);
        } else {
            Toast.makeText(ChangeLeaveActivity.this, "Invalid request type.", Toast.LENGTH_SHORT).show();
            return;
        }

        requestRef.child("status").setValue("Change Pending");
        requestRef.child("leaveDate").setValue(newDate)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(ChangeLeaveActivity.this, "Request date change submitted.", Toast.LENGTH_SHORT).show();
                        fetchRequests();
                    } else {
                        Toast.makeText(ChangeLeaveActivity.this, "Failed to submit change request.", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
