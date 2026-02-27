package com.example.primer3.agent;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.BaseActivity;
import com.example.primer3.OTAdapter;
import com.example.primer3.R;
import com.example.primer3.RequestAdapter;
import com.example.primer3.RequestItem;
import com.example.primer3.models.OTRequest;
import com.example.primer3.startups.Attendance;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class Requests extends BaseActivity {

    private TextView back;
    private RecyclerView recordsRecyclerView;
    private Button btnShowLeaves, btnShowOt, btnCancelRequest;
    private RequestAdapter requestAdapter;
    private OTAdapter otAdapter;
    private List<RequestItem> requestList;
    private ArrayList<OTRequest> otList;
    private DatabaseReference userRef;
    private DatabaseReference otRef;
    private String employeeId;
    private boolean isShowingLeaves = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_requests);

        employeeId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("Employee_ID_Number", "");
        userRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        otRef = FirebaseDatabase.getInstance().getReference("OverTime");

        back = findViewById(R.id.back);
        recordsRecyclerView = findViewById(R.id.recordsRecyclerView);
        btnCancelRequest = findViewById(R.id.btnCancelRequest);
        btnShowLeaves = findViewById(R.id.btn_show_leaves);
        btnShowOt = findViewById(R.id.btn_show_ot);

        recordsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        requestList = new ArrayList<>();
        otList = new ArrayList<>();

        requestAdapter = new RequestAdapter(requestList);
        otAdapter = new OTAdapter(this, otList);

        recordsRecyclerView.setAdapter(requestAdapter);
        fetchRequests();

        btnShowLeaves.setOnClickListener(v -> {
            if (!isShowingLeaves) {
                isShowingLeaves = true;
                recordsRecyclerView.setAdapter(requestAdapter);
                btnCancelRequest.setVisibility(View.VISIBLE);
                updateButtonStyles();
                fetchRequests();
            }
        });

        btnShowOt.setOnClickListener(v -> {
            if (isShowingLeaves) {
                isShowingLeaves = false;
                recordsRecyclerView.setAdapter(otAdapter);
                btnCancelRequest.setVisibility(View.GONE);
                updateButtonStyles();
                fetchOTRequests();
            }
        });

        btnCancelRequest.setOnClickListener(view -> promptCancelRequest());

        setupBottomNavigation();
    }

    private void fetchRequests() {
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isShowingLeaves) return;

                requestList.clear();
                @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");
                int currentYear = Calendar.getInstance().get(Calendar.YEAR);

                for (DataSnapshot child : snapshot.getChildren()) {
                    String requestEmployeeId = child.child("Employee_ID_Number").getValue(String.class);
                    String status = child.child("status").getValue(String.class);

                    if (employeeId.equals(requestEmployeeId) && "Approved".equals(status)) {
                        String leaveType = child.child("leaveType").getValue(String.class);
                        String leaveDate = child.child("leaveDate").getValue(String.class);
                        try {
                            assert leaveDate != null;
                            Date date = sdf.parse(leaveDate);
                            Calendar cal = Calendar.getInstance();
                            assert date != null;
                            cal.setTime(date);
                            int requestYear = cal.get(Calendar.YEAR);
                            if (requestYear != currentYear) {
                                continue;
                            }
                        } catch (ParseException e) {
                            e.printStackTrace();
                            continue;
                        }
                        String key = child.getKey();
                        requestList.add(new RequestItem(key, leaveType, leaveDate, status, null));
                    }
                }
                requestAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void fetchOTRequests() {
        otRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isShowingLeaves) return;

                otList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    OTRequest request = data.getValue(OTRequest.class);

                    if (request != null && employeeId.equals(request.getEmployee_ID_Number())) {
                        otList.add(request);
                    }
                }
                otAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void updateButtonStyles() {

        int activeColor = ContextCompat.getColor(this, R.color.blue1);
        int inactiveColor = Color.DKGRAY;

        if (isShowingLeaves) {
            btnShowLeaves.setBackgroundTintList(ColorStateList.valueOf(activeColor));
            btnShowOt.setBackgroundTintList(ColorStateList.valueOf(inactiveColor));
        } else {
            btnShowLeaves.setBackgroundTintList(ColorStateList.valueOf(inactiveColor));
            btnShowOt.setBackgroundTintList(ColorStateList.valueOf(activeColor));
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.navigation_requests);
        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                openHome();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                openProfile();
                return true;
            } else if (itemId == R.id.navigation_requests) {
                return true;
            } else if (itemId == R.id.navigation_attendance) {
                openAttendance();
                return true;
            }
            return false;
        });
        if (back != null) {
            back.setOnClickListener(view -> {
                bottomNavigationView.setSelectedItemId(R.id.navigation_home);
                finish();
            });
        }
    }

    @Override
    public void onBackPressed() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.navigation_home);
        super.onBackPressed();
    }

    private void openHome() {
        Intent intent = new Intent(this, OnBoard.class);
        startActivity(intent);
    }
    private void openProfile() {
        Intent intent = new Intent(this, ProfileActivity.class);
        startActivity(intent);
    }
    private void openAttendance() {
        Intent intent = new Intent(this, Attendance.class);
        intent.putExtra("SOURCE_ACTIVITY", "ProfileActivity");
        startActivity(intent);
    }

    private boolean canCancelRequest(String leaveDate) {
        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");
        try {
            Date date = sdf.parse(leaveDate);
            Calendar cal = Calendar.getInstance();
            assert date != null;
            cal.setTime(date);
            int requestYear = cal.get(Calendar.YEAR);
            int requestMonth = cal.get(Calendar.MONTH);
            int requestDay = cal.get(Calendar.DAY_OF_MONTH);
            Calendar currentCal = Calendar.getInstance();
            int currentYear = currentCal.get(Calendar.YEAR);
            int currentMonth = currentCal.get(Calendar.MONTH);
            int currentDay = currentCal.get(Calendar.DAY_OF_MONTH);
            if (requestYear > currentYear) {
                return true;
            } else if (requestYear == currentYear && requestMonth > currentMonth) {
                return true;
            } else if (requestYear == currentYear && requestMonth == currentMonth && requestDay > currentDay) {
                return true;
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void promptCancelRequest() {
        List<RequestItem> cancelableRequests = new ArrayList<>();
        List<RequestItem> nonCancelableRequests = new ArrayList<>();

        for (RequestItem item : requestList) {
            if (!"Cancelled".equals(item.getStatus())) {
                if (canCancelRequest(item.getLeaveDate())) {
                    cancelableRequests.add(item);
                } else {
                    nonCancelableRequests.add(item);
                }
            }
        }
        if (cancelableRequests.isEmpty()) {
            String message;
            if (nonCancelableRequests.isEmpty()) {
                message = "There are no requests available for cancellation.";
            } else {
                message = "You cannot cancel requests on the same day or after the leave date has passed.";
            }
            new AlertDialog.Builder(this)
                    .setTitle("No Cancelable Requests")
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        String[] items = new String[cancelableRequests.size()];
        for (int i = 0; i < cancelableRequests.size(); i++) {
            RequestItem ri = cancelableRequests.get(i);
            items[i] = ri.getLeaveType() + " | " + ri.getLeaveDate() + " | " + ri.getStatus();
        }
        new AlertDialog.Builder(this)
                .setTitle("Which one would you like to cancel?")
                .setItems(items, (dialog, which) -> {
                    RequestItem selectedRequest = cancelableRequests.get(which);
                    promptCancellationReason(selectedRequest);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptCancellationReason(RequestItem requestItem) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Cancellation Reason");
        final EditText input = new EditText(this);
        input.setHint("Please enter your reason.");
        builder.setView(input);
        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = input.getText().toString().trim();
            if (TextUtils.isEmpty(reason)) {
                Toast.makeText(this, "Reason cannot be empty.", Toast.LENGTH_SHORT).show();
                promptCancellationReason(requestItem);
            } else {
                updateRequestCancellation(requestItem, reason);
            }
        });
        builder.setNegativeButton("Cancel", null);
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void updateRequestCancellation(RequestItem requestItem, String cancellationReason) {
        String leaveDate = requestItem.getLeaveDate();
        String employeeId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("Employee_ID_Number", "");
        userRef.child(requestItem.getKey()).removeValue()
                .addOnSuccessListener(aVoid -> {
                    deleteAttendanceRecord(employeeId, leaveDate, () -> {
                        deleteCoverageRecord(employeeId, leaveDate, () -> {
                            requestList.remove(requestItem);
                            requestAdapter.notifyDataSetChanged();
                            if ("Sick Leave".equals(requestItem.getLeaveType())) {
                                returnCredit("Sick Leave");
                            } else if ("Vacation Leave".equals(requestItem.getLeaveType())) {
                                returnCredit("Vacation Leave");
                            } else if ("Birthday Leave".equals(requestItem.getLeaveType())) {
                                returnCredit("Birthday Leave");
                            }
                            Toast.makeText(this, "Request cancelled and credit returned.", Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to cancel request. Please try again.", Toast.LENGTH_SHORT).show()
                );
    }

    private void deleteAttendanceRecord(String employeeId, String leaveDate, Runnable onComplete) {
        DatabaseReference attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance");
        attendanceRef.orderByChild("Employee_ID_Number").equalTo(employeeId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot child : snapshot.getChildren()) {
                            String dateIn = child.child("date_in").getValue(String.class);
                            if (leaveDate.equals(dateIn)) {
                                child.getRef().removeValue();
                                break;
                            }
                        }
                        onComplete.run();
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(Requests.this, "Failed to delete attendance record.", Toast.LENGTH_SHORT).show();
                        onComplete.run();
                    }
                });
    }

    private void deleteCoverageRecord(String employeeId, String leaveDate, Runnable onComplete) {
        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        coverageRef.orderByChild("Employee_ID_Number").equalTo(employeeId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot child : snapshot.getChildren()) {
                            String coverageDate = child.child("CoverageDate").getValue(String.class);
                            if (leaveDate.equals(coverageDate)) {
                                child.getRef().removeValue();
                                break;
                            }
                        }
                        onComplete.run();
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(Requests.this, "Failed to delete coverage record.", Toast.LENGTH_SHORT).show();
                        onComplete.run();
                    }
                });
    }

    private void returnCredit(String leaveType) {
        final DatabaseReference userCreditRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
        switch (leaveType) {
            case "Vacation Leave":
                userCreditRef.child("VL_Credits").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Integer currentCredits = snapshot.getValue(Integer.class);
                        if (currentCredits == null) currentCredits = 0;
                        userCreditRef.child("VL_Credits").setValue(currentCredits + 1);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
                break;
            case "Sick Leave":
                userCreditRef.child("SL_Credits").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Integer currentCredits = snapshot.getValue(Integer.class);
                        if (currentCredits == null) currentCredits = 0;
                        userCreditRef.child("SL_Credits").setValue(currentCredits + 1);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
                break;
            case "Birthday Leave":
                userCreditRef.child("BL_Credit").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Integer currentCredits = snapshot.getValue(Integer.class);
                        if (currentCredits == null) currentCredits = 0;
                        userCreditRef.child("BL_Credit").setValue(currentCredits + 1);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
                break;
        }
    }
}