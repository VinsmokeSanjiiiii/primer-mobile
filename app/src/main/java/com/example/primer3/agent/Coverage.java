package com.example.primer3.agent;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.BaseActivity;
import com.example.primer3.CoverageAdapter;
import com.example.primer3.R;
import com.example.primer3.CoverageItem;
import com.example.primer3.TakenCoverageAdapter;
import com.example.primer3.startups.Attendance;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Coverage extends BaseActivity {
    private RecyclerView coverageRecyclerView, tookRecyclerView;
    private Spinner monthSpinner, statusSpinner;
    private TextView emptyTextView, one, two, back;
    private List<CoverageItem> fullCoverageList;
    private CoverageAdapter adapter;
    private DatabaseReference coverageRef;
    private List<CoverageItem> takenCoverageList;
    private List<CoverageItem> allNonAvailableCoverageList;
    private TakenCoverageAdapter takenAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_coverage);
        coverageRecyclerView = findViewById(R.id.coverageRecyclerView);
        tookRecyclerView = findViewById(R.id.tookRecyclerView);
        monthSpinner = findViewById(R.id.monthSpinner);
        statusSpinner = findViewById(R.id.statusSpinner);
        Button filterButton = findViewById(R.id.filterButton);
        emptyTextView = findViewById(R.id.emptyTextView);
        one = findViewById(R.id.one);
        two = findViewById(R.id.two);
        back = findViewById(R.id.back);

        coverageRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        fullCoverageList = new ArrayList<>();
        adapter = new CoverageAdapter(fullCoverageList);
        coverageRecyclerView.setAdapter(adapter);
        adapter.setOnTakeOverClickListener(this::showTakeOverConfirmationDialog);

        allNonAvailableCoverageList = new ArrayList<>();
        takenCoverageList = new ArrayList<>();
        tookRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        takenAdapter = new TakenCoverageAdapter(takenCoverageList);
        tookRecyclerView.setAdapter(takenAdapter);
        takenAdapter.setOnCancelClickListener(this::showCancelConfirmationDialog);

        final String[] months = new String[]{"All", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12"};
        ArrayAdapter<String> monthSpinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, months);
        monthSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(monthSpinnerAdapter);
        String currentMonth = new SimpleDateFormat("MM", Locale.getDefault()).format(new Date());
        int defaultIndex = 0;
        for (int i = 0; i < months.length; i++) {
            if (months[i].equals(currentMonth)) {
                defaultIndex = i;
                break;
            }
        }
        monthSpinner.setSelection(defaultIndex);

        final String[] statuses = new String[]{"All", "Ongoing", "For Approval", "Completed", "Disapproved"};
        ArrayAdapter<String> statusSpinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statuses);
        statusSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSpinner.setAdapter(statusSpinnerAdapter);

        statusSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                filterTakenCoverageData();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        loadCoverageData();
        setupBottomNavigation();

        filterButton.setOnClickListener(v -> {
            filterAvailableCoverageData();
            filterTakenCoverageData();
        });
    }
    private void loadCoverageData() {
        coverageRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                fullCoverageList.clear();
                allNonAvailableCoverageList.clear();
                for (DataSnapshot coverageSnapshot : snapshot.getChildren()) {
                    CoverageItem item = coverageSnapshot.getValue(CoverageItem.class);
                    if (item != null) {
                        item.setCoverageID(coverageSnapshot.getKey());

                        if ("Available".equals(item.getCoverageStatus())) {
                            fullCoverageList.add(item);
                        } else {
                            allNonAvailableCoverageList.add(item);
                        }
                    }
                }
                runOnUiThread(() -> {
                    filterAvailableCoverageData();
                    filterTakenCoverageData();
                });
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Coverage.this, "Failed to load data.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void filterAvailableCoverageData() {
        Object selectedObj = monthSpinner.getSelectedItem();
        String selectedMonth = (selectedObj != null) ? selectedObj.toString() : "";
        List<CoverageItem> filteredList = new ArrayList<>();
        if (selectedMonth.equalsIgnoreCase("All") || selectedMonth.isEmpty()) {
            filteredList.addAll(fullCoverageList);
        } else {
            for (CoverageItem item : fullCoverageList) {
                String date = item.getCoverageDate();
                if (date != null && date.startsWith(selectedMonth + "/")) {
                    filteredList.add(item);
                }
            }
        }
        if (coverageRecyclerView != null && emptyTextView != null) {
            if (filteredList.isEmpty()) {
                coverageRecyclerView.setVisibility(View.GONE);
                one.setVisibility(View.GONE);
            } else {
                emptyTextView.setVisibility(View.GONE);
                coverageRecyclerView.setVisibility(View.VISIBLE);
                one.setVisibility(View.VISIBLE);
                adapter.updateList(filteredList);
            }
        }
    }
    private void filterTakenCoverageData() {
        String selectedMonth = monthSpinner.getSelectedItem() != null ? monthSpinner.getSelectedItem().toString() : "All";
        String selectedStatus = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "All";

        List<CoverageItem> filteredList = new ArrayList<>();
        for (CoverageItem item : allNonAvailableCoverageList) {
            boolean statusMatch = selectedStatus.equals("All") || (item.getCoverageStatus() != null && item.getCoverageStatus().equals(selectedStatus));
            boolean monthMatch = selectedMonth.equals("All");
            if (!monthMatch && item.getCoverageDate() != null) {
                monthMatch = item.getCoverageDate().startsWith(selectedMonth + "/");
            }
            if (statusMatch && monthMatch) {
                filteredList.add(item);
            }
        }

        List<CoverageItem> ongoingList = new ArrayList<>();
        List<CoverageItem> otherStatusList = new ArrayList<>();

        for (CoverageItem item : filteredList) {
            if ("Ongoing".equals(item.getCoverageStatus())) {
                ongoingList.add(item);
            } else {
                otherStatusList.add(item);
            }
        }
        java.util.Collections.reverse(ongoingList);
        java.util.Collections.reverse(otherStatusList);

        takenCoverageList.clear();
        takenCoverageList.addAll(ongoingList);
        takenCoverageList.addAll(otherStatusList);
        takenAdapter.updateList(takenCoverageList);

        if (tookRecyclerView != null) {
            if (takenCoverageList.isEmpty()) {
                tookRecyclerView.setVisibility(View.GONE);
                two.setVisibility(View.GONE);
                if (adapter.getItemCount() == 0) {
                    emptyTextView.setVisibility(View.VISIBLE);
                }
            } else {
                emptyTextView.setVisibility(View.GONE);
                tookRecyclerView.setVisibility(View.VISIBLE);
                two.setVisibility(View.VISIBLE);
            }
        }
    }
    private void showTakeOverConfirmationDialog(final CoverageItem item) {
        String requesterName = (item.getRequesterName() != null && !item.getRequesterName().isEmpty())
                ? item.getRequesterName()
                : "N/A";
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append("Are you sure you want to cover this shift?\n \n");
        messageBuilder.append("Covering for: ").append(requesterName).append("\n");
        messageBuilder.append("Position: ").append(item.getPosition()).append("\n");
        messageBuilder.append("Date: ").append(item.getCoverageDate()).append("\n");
        messageBuilder.append("Time: ").append(item.getCoverageTime()).append("\n");
        messageBuilder.append("Hours: ").append(item.getForCoverageHours()).append("\n");

        if ("Tech Issue".equals(item.getCoverageType()) && item.getReason() != null && !item.getReason().isEmpty()) {
            messageBuilder.append("Reason: ").append(item.getReason()).append("\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirm Coverage")
                .setMessage(messageBuilder.toString())
                .setPositiveButton("Yes", (dialog, which) -> takeOverCoverage(item))
                .setNegativeButton("No", null)
                .setCancelable(false)
                .show();
    }
    private void takeOverCoverage(final CoverageItem item) {
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String employeeId = sharedPreferences.getString("Employee_ID_Number", "");
        if (employeeId.isEmpty()) {
            showError("Error: Employee ID not found. Please log in again.");
            return;
        }

        if (item.getRequesterId() != null && item.getRequesterId().equals(employeeId)) {
            showError("You cannot take over your own coverage request.");
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    String coverageID = item.getCoverageID();
                    if (coverageID != null) {
                        DatabaseReference itemRef = coverageRef.child(coverageID);
                        itemRef.child("CoverageStatus").setValue("Ongoing");

                        runOnUiThread(() -> {
                            fullCoverageList.remove(item);
                            allNonAvailableCoverageList.add(item);
                            filterAvailableCoverageData();
                            filterTakenCoverageData();
                        });
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                showError("Error: Failed to fetch user data.");
            }
        });
    }
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    private void showCancelConfirmationDialog(final CoverageItem item) {
        String requesterName = (item.getRequesterName() != null && !item.getRequesterName().isEmpty())
                ? item.getRequesterName()
                : "N/A";
        new AlertDialog.Builder(this)
                .setTitle("Confirm Cancellation")
                .setMessage("Are you sure you want to cancel this coverage?\n \n" +
                        "Covering for: " + requesterName + "\n" +
                        "Position: " + item.getPosition() + "\n" +
                        "Date: " + item.getCoverageDate() + "\n" +
                        "Time: " + item.getCoverageTime() + "\n" +
                        "Hours: " + item.getForCoverageHours())
                .setPositiveButton("Yes", (dialog, which) -> cancelCoverage(item))
                .setNegativeButton("No", null)
                .setCancelable(false)
                .show();
    }
    private void cancelCoverage(final CoverageItem item) {
        if (item.getCoverageID() == null) return;

        DatabaseReference itemRef = coverageRef.child(item.getCoverageID());
        itemRef.child("CoverageStatus").setValue("Available");

        DatabaseReference coveredbyRef = FirebaseDatabase.getInstance().getReference("Coveredby").child(item.getCoverageID());
        coveredbyRef.removeValue();
        allNonAvailableCoverageList.remove(item);
        fullCoverageList.add(item);

        filterAvailableCoverageData();
        filterTakenCoverageData();
    }
    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                openHome();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                openProfile();
                return true;
            } else if (itemId == R.id.navigation_requests) {
                openRequests();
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
    private void openRequests() {
        Intent intent = new Intent(this, Requests.class);
        startActivity(intent);
    }
    private void openAttendance() {
        Intent intent = new Intent(this, Attendance.class);
        intent.putExtra("SOURCE_ACTIVITY", "ProfileActivity");
        startActivity(intent);
    }
}