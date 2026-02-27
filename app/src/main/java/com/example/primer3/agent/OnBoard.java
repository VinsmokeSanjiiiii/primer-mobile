package com.example.primer3.agent;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Spannable;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.startups.Attendance;
import com.example.primer3.startups.Clock;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.bumptech.glide.request.RequestOptions;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.MaterialCalendarView;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;
import com.prolificinteractive.materialcalendarview.spans.DotSpan;
import android.app.TimePickerDialog;

public class OnBoard extends BaseActivity {
    private TextView fullNameText, roleText, primerEmailText, scheduleText, daysOffText;
    private TextView slvlText, vlLeaveText, blLeaveText, positionText, teamText, dateStartedText, tenureText, statusText, empIdText;
    private TextView indicatorText, mergedLeaveRecords;
    private ImageView profileImageView;
    private ProgressBar progressBar;
    private Button retryButton;
    private DatabaseReference userRef;
    private String employeeId;
    private int sickLeaveCredits = 0;
    private int vacationLeaveCredits = 0;
    private int bereavementLeaveCredits = 0;
    private String daysOff;
    private String phoneName;
    private MaterialCalendarView calendarView;
    private AlertDialog loadingDialog;
    private AlertDialog calendarDialog;
    private int mSelectedTechIssueHours = -1;
    private int mSelectedTechIssueMinutes = 0;
    private int mSelectedOTHours = -1;
    private int mSelectedOTMinutes = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_on_board);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        loadingDialog = createLoadingDialog();
        initializeViews();
        setupBottomNavigation();
        fetchUserData();
        fetchClockStatus(employeeId);
        fetchMergedLeaveRecords();
        setupLeaveRequestListener();
        retryButton.setOnClickListener(v -> {
            progressBar.setVisibility(View.VISIBLE);
            retryButton.setVisibility(View.GONE);
            fetchUserData();
        });
        Button requestLeaveButton = findViewById(R.id.requestLeaveButton);
        requestLeaveButton.setOnClickListener(v -> requestLeaveFlow());
        LinearLayout twoLayout = findViewById(R.id.two);
        MaterialCardView infractionCard = findViewById(R.id.card_infractions);
        twoLayout.setOnClickListener(v -> {
            Intent intent = new Intent(OnBoard.this, Clock.class);
            startActivity(intent);
            finish();
        });
        infractionCard.setOnClickListener(v -> {
            Intent intent = new Intent(OnBoard.this, InfractionsActivity.class);
            startActivity(intent);
        });
    }
    private void initializeViews() {
        fullNameText = findViewById(R.id.fullNameText);
        roleText = findViewById(R.id.roleText);
        positionText = findViewById(R.id.positionText);
        primerEmailText = findViewById(R.id.primerEmailText);
        scheduleText = findViewById(R.id.scheduleText);
        daysOffText = findViewById(R.id.daysOffText);
        slvlText = findViewById(R.id.slvlText);
        vlLeaveText = findViewById(R.id.vlLeaveText);
        blLeaveText = findViewById(R.id.blLeaveText);
        teamText = findViewById(R.id.teamText);
        dateStartedText = findViewById(R.id.dateStartedText);
        tenureText = findViewById(R.id.tenureText);
        statusText = findViewById(R.id.statusText);
        empIdText = findViewById(R.id.empIdText);
        profileImageView = findViewById(R.id.profileImageView);
        progressBar = findViewById(R.id.progressBar);
        retryButton = findViewById(R.id.retryButton);
        indicatorText = findViewById(R.id.indicator);
        mergedLeaveRecords = findViewById(R.id.mergedLeaveRecords);
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        employeeId = sharedPreferences.getString("Employee_ID_Number", "");
        if (employeeId.isEmpty()) {
            showError("Error: Employee ID not found. Please log in again.");
            return;
        }
        phoneName = sharedPreferences.getString("Phone_Name", "");
        if (employeeId.isEmpty()) {
            showError("Error: Phone Name not found. Please log in again.");
            return;
        }
        userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
    }
    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.navigation_home);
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
    }
    private void requestLeaveFlow() {
        String[] options = {"Request Leave", "Request for OverTime", "Tech Issue Coverage"};
        new AlertDialog.Builder(OnBoard.this)
                .setTitle("Select Request Type")
                .setItems(options, (dialog, which) -> {
                    String selectedOption = options[which];
                    switch (selectedOption) {
                        case "Request Leave":
                            requestLeaveTypeSelection();
                            break;
                        case "Request for OverTime":
                            try {
                                requestOTTypeSelection();
                            } catch (Exception e) {
                                Toast.makeText(OnBoard.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                            break;
                        case "Tech Issue Coverage":
                            promptForTechIssueDate();
                            break;
                    }
                })
                .show();
    }
    private void promptForTechIssueDate() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_calendar, null);
        builder.setView(dialogView);
        calendarView = dialogView.findViewById(R.id.calendarView);
        TextView legendText = dialogView.findViewById(R.id.legendText);
        if (legendText != null) {
            legendText.setVisibility(View.GONE);
        }
        Calendar sevenDaysAgo = Calendar.getInstance();
        sevenDaysAgo.add(Calendar.DATE, -7);

        calendarView.state().edit()
                .setMinimumDate(CalendarDay.from(sevenDaysAgo))
                .setMaximumDate(CalendarDay.today())
                .commit();
        calendarDialog = builder.create();
        calendarDialog.show();
        calendarView.setOnDateChangedListener((widget, date, selected) -> {
            if (selected) {
                @SuppressLint("DefaultLocale") String formattedDate = String.format("%01d/%01d/%04d",
                        date.getMonth() + 1,
                        date.getDay(),
                        date.getYear());
                promptForTechIssueDetails(formattedDate);
                calendarDialog.dismiss();
            }
        });
    }
    private void promptForTechIssueDetails(String issueDate) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Tech Issue Details | " + issueDate);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText etTimeRange = new EditText(this);
        etTimeRange.setHint("Time of Issue (e.g., 9:00-11:00)");
        layout.addView(etTimeRange);

        final TextView tvSelectedDuration = new TextView(this);
        tvSelectedDuration.setHint("Total Hours Lost");
        tvSelectedDuration.setPadding(10, 20, 10, 20);
        tvSelectedDuration.setTextSize(16);
        layout.addView(tvSelectedDuration);

        Button btnSelectDuration = new Button(this);
        btnSelectDuration.setText("Set Duration");
        btnSelectDuration.setOnClickListener(v -> showDurationPicker((hours, minutes) -> {
            mSelectedTechIssueHours = hours;
            mSelectedTechIssueMinutes = minutes;
            tvSelectedDuration.setText(String.format(Locale.getDefault(), "%d hours, %d minutes", hours, minutes));
        }));
        layout.addView(btnSelectDuration);

        final EditText etReason = new EditText(this);
        etReason.setHint("Reason (e.g., Internet outage)");
        layout.addView(etReason);

        builder.setView(layout);

        AlertDialog dialog = builder.setPositiveButton("Next", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(v -> {
                String timeRange = etTimeRange.getText().toString().trim();
                String reason = etReason.getText().toString().trim();

                if (mSelectedTechIssueHours == -1) {
                    Toast.makeText(OnBoard.this, "Please select the duration of hours lost.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (timeRange.isEmpty() || reason.isEmpty()) {
                    Toast.makeText(OnBoard.this, "All fields are required.", Toast.LENGTH_SHORT).show();
                    return;
                }

                double hoursDecimal = mSelectedTechIssueHours + (mSelectedTechIssueMinutes / 60.0);
                String hoursLostStr = String.format(Locale.US, "%.2f", hoursDecimal);

                dialog.dismiss();
                mSelectedTechIssueHours = -1;
                mSelectedTechIssueMinutes = 0;
                showTechIssueReviewDialog(issueDate, timeRange, hoursLostStr, reason);
            });
        });
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }
    private void showTechIssueReviewDialog(String issueDate, String timeRange, String hoursLost, String reason) {
        String fullName = fullNameText.getText().toString();

        StringBuilder reviewMessage = new StringBuilder();
        reviewMessage.append("Employee: ").append(fullName).append("\n")
                .append("Date: ").append(issueDate).append("\n")
                .append("Time: ").append(timeRange).append("\n")
                .append("Hours Lost: ").append(hoursLost).append("\n")
                .append("Reason: ").append(reason);

        new AlertDialog.Builder(this)
                .setTitle("Review Tech Issue Coverage")
                .setMessage(reviewMessage.toString())
                .setPositiveButton("Confirm", (dialog, which) ->
                        createTechIssueCoverageRecord(issueDate, timeRange, hoursLost, reason, fullName)
                )
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Previous", (dialog, which) ->
                        promptForTechIssueDetails(issueDate)
                )
                .show();
    }
    private void createTechIssueCoverageRecord(String issueDate, String timeRange, String hoursLost, String reason, String fullName) {
        showLoadingDialog("Creating coverage request...");

        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        String uniqueCoverageID = generateUniqueCoverageID();
        DatabaseReference newCoverageRef = coverageRef.child(uniqueCoverageID);

        Map<String, Object> coverageData = new HashMap<>();

        String position = positionText.getText().toString();
        String schedule = scheduleText.getText().toString();
        String daysOff = daysOffText.getText().toString();

        SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
        try {
            Date date = sdf.parse(issueDate);
            Calendar calendar = Calendar.getInstance();
            assert date != null;
            calendar.setTime(date);
            String year = String.valueOf(calendar.get(Calendar.YEAR));
            String month = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());

            coverageData.put("CoverageDate", issueDate);
            coverageData.put("CoverageID", uniqueCoverageID);
            coverageData.put("CoverageStatus", "Available");
            coverageData.put("CoverageTime", timeRange);
            coverageData.put("CoverageType", "Tech Issue");
            coverageData.put("CoveredHours", "0");
            coverageData.put("Days_Off", daysOff);
            coverageData.put("Employee_ID_Number", employeeId);
            coverageData.put("Phone_Name", phoneName);
            coverageData.put("Schedule", schedule);
            coverageData.put("forCoverageHours", hoursLost);
            coverageData.put("Position", position);
            coverageData.put("month", month);
            coverageData.put("year", year);
            coverageData.put("reason", reason);

            coverageData.put("requesterId", employeeId);
            coverageData.put("requesterName", fullName);

            userRef.child("Team").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot teamSnapshot) {
                    String team = teamSnapshot.getValue(String.class);
                    coverageData.put("Team", team);
                    newCoverageRef.setValue(coverageData)
                            .addOnCompleteListener(task -> {
                                hideLoadingDialog();
                                if (task.isSuccessful()) {
                                    Toast.makeText(OnBoard.this, "Tech Issue coverage request created.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(OnBoard.this, "Failed to create request.", Toast.LENGTH_SHORT).show();
                                }
                            });
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    hideLoadingDialog();
                    Toast.makeText(OnBoard.this, "Failed to fetch team.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (ParseException e) {
            e.printStackTrace();
            hideLoadingDialog();
            Toast.makeText(OnBoard.this, "Error parsing date.", Toast.LENGTH_SHORT).show();
        }
    }
    private void requestLeaveTypeSelection() {
        String[] leaveOptions = {"Vacation Leave", "Sick Leave", "Bereavement Leave", "Birthday Leave"};
        new AlertDialog.Builder(OnBoard.this)
                .setTitle("Select Leave Type")
                .setItems(leaveOptions, (dialog, which) -> {
                    String selectedLeave = leaveOptions[which];
                    if (selectedLeave.equals("Vacation Leave") && vacationLeaveCredits <= 0) {
                        new AlertDialog.Builder(OnBoard.this)
                                .setTitle("Insufficient Credits")
                                .setMessage("You have insufficient Vacation Leave credits. Do you still want to make a request?")
                                .setPositiveButton("Yes", (confirmDialog, confirmWhich) -> promptForNumberOfDays(selectedLeave))
                                .setNegativeButton("No", null)
                                .show();
                    } else if (selectedLeave.equals("Birthday Leave") && bereavementLeaveCredits <= 0) {
                        Toast.makeText(OnBoard.this, "Insufficient Birthday Leave credits.", Toast.LENGTH_LONG).show();
                    } else if (selectedLeave.equals("Sick Leave") && sickLeaveCredits <= 0) {
                        requestSickLeaveWithoutCredits();
                    } else {
                        promptForNumberOfDays(selectedLeave);
                    }
                })
                .show();
    }
    private void requestSickLeaveWithoutCredits() {
        String[] leaveOptions = {"Sick Leave"};
        new AlertDialog.Builder(OnBoard.this)
                .setTitle("Select Leave Type")
                .setItems(leaveOptions, (dialog, which) -> {
                    String selectedLeave = leaveOptions[which];
                    promptForNumberOfDays(selectedLeave);
                })
                .show();
    }
    private void requestOTTypeSelection() {
        try {
            String[] otOptions = {"OverTime", "RestDay OverTime"};
            new AlertDialog.Builder(OnBoard.this)
                    .setTitle("Select OT Type")
                    .setItems(otOptions, (dialog, which) -> {
                        String selectedOT = otOptions[which];
                        if (selectedOT.equals("OverTime")) {
                            requestOTShiftSelection();
                        } else {
                            promptForOTDate(selectedOT);
                        }
                    })
                    .show();
        } catch (Exception e) {
            Toast.makeText(OnBoard.this, "Error in OT selection: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    public static class RestDayOTDecorator implements DayViewDecorator {
        private final List<Integer> restDays;
        public RestDayOTDecorator(List<Integer> restDays) {
            this.restDays = restDays;
        }
        @Override
        public boolean shouldDecorate(CalendarDay day) {
            Calendar calendar = Calendar.getInstance();
            calendar.set(day.getYear(), day.getMonth(), day.getDay());
            int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
            return !restDays.contains(dayOfWeek);
        }
        @Override
        public void decorate(DayViewFacade view) {
            view.setDaysDisabled(true);
        }
    }
    private void requestOTShiftSelection() {
        String[] shiftOptions = {"Pre-Shift", "Post-Shift"};
        new AlertDialog.Builder(OnBoard.this)
                .setTitle("Select Shift Type")
                .setItems(shiftOptions, (dialog, which) -> {
                    String selectedShift = shiftOptions[which];
                    promptForOTDate("OverTime - " + selectedShift);
                })
                .show();
    }
    private void promptForOTDate(String otType) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_calendar, null);
        builder.setView(dialogView);
        calendarView = dialogView.findViewById(R.id.calendarView);
        TextView legendText = dialogView.findViewById(R.id.legendText);
        if (legendText != null) {
            legendText.setVisibility(View.GONE);
        }
        calendarView.state().edit()
                .setMinimumDate(CalendarDay.today())
                .commit();
        showLoadingDialog("Loading calendar... Please wait.");
        fetchUserDaysOff(daysOff -> {
            List<Integer> disabledDays = parseDaysOff(daysOff);
            fetchHolidays(holidayDates -> {
                for (String dateStr : holidayDates) {
                    CalendarDay holidayDay = parseDate(dateStr);
                    if (holidayDay != null) {
                        calendarView.addDecorator(new EventDecorator(Color.RED, holidayDay));
                        calendarView.addDecorator(new DisabledDateDecorator(holidayDay));
                    }
                }
                if (otType.equals("RestDay OverTime")) {
                    calendarView.addDecorator(new RestDayOTDecorator(disabledDays));
                } else {
                    calendarView.addDecorator(new DisabledDaysDecorator(disabledDays));
                }
                hideLoadingDialog();
                calendarDialog = builder.create();
                calendarDialog.setOnDismissListener(dialog -> hideLoadingDialog());
                calendarDialog.show();
                calendarView.setOnDateChangedListener((widget, date, selected) -> {
                    if (selected) {
                        @SuppressLint("DefaultLocale") String formattedDate = String.format("%01d/%01d/%04d",
                                date.getMonth() + 1,
                                date.getDay(),
                                date.getYear());
                        promptForOTDetails(otType, formattedDate);
                        calendarDialog.dismiss();
                    }
                });
            });
        });
    }
    private void promptForOTDetails(String otType, String otDate) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        String dialogTitle = otType + " | Request Details";
        builder.setTitle(dialogTitle);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText etFullName = new EditText(this);
        etFullName.setText(fullNameText.getText().toString());
        layout.addView(etFullName);

        final EditText etReason = new EditText(this);
        etReason.setHint("Reason for OverTime");
        layout.addView(etReason);

        final TextView tvSelectedDuration = new TextView(this);
        tvSelectedDuration.setHint("OT Duration");
        tvSelectedDuration.setPadding(10, 20, 10, 20);
        tvSelectedDuration.setTextSize(16);
        layout.addView(tvSelectedDuration);

        Button btnSelectDuration = new Button(this);
        btnSelectDuration.setText("Select Duration");
        btnSelectDuration.setOnClickListener(v -> showDurationPicker((hours, minutes) -> {
            mSelectedOTHours = hours;
            mSelectedOTMinutes = minutes;
            tvSelectedDuration.setText(String.format(Locale.getDefault(), "%d hours, %d minutes", hours, minutes));
        }));
        layout.addView(btnSelectDuration);

        builder.setView(layout);

        AlertDialog dialog = builder.setPositiveButton("Next", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(dlg -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String fullName = etFullName.getText().toString().trim();
                String reason = etReason.getText().toString().trim();

                if (fullName.isEmpty()) {
                    Toast.makeText(OnBoard.this, "Please enter your full name.", Toast.LENGTH_LONG).show();
                    return;
                }

                if (mSelectedOTHours == -1) {
                    Toast.makeText(OnBoard.this, "Please select the OT duration.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!reason.isEmpty() && reason.length() < 4) {
                    Toast.makeText(OnBoard.this, "Minimum of 4 letters is needed.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (!reason.isEmpty() && isRepetitive(reason)) {
                    Toast.makeText(OnBoard.this, "Reason contains repetitive letters. Please input a valid reason.", Toast.LENGTH_LONG).show();
                    return;
                }
                dialog.dismiss();
                showOTReviewDialog(otType, otDate, fullName, reason, mSelectedOTHours, mSelectedOTMinutes);

                mSelectedOTHours = -1;
                mSelectedOTMinutes = 0;
            });
            Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            negative.setOnClickListener(v -> showCancelWarning(dialog));
        });
        dialog.show();
    }
    private void showOTReviewDialog(String otType, String otDate, String fullName, String reason, int hours, int minutes) {
        StringBuilder reviewMessage = new StringBuilder();
        reviewMessage.append("OT Type: ").append(otType).append("\n")
                .append("OT Date: ").append(otDate).append("\n")
                .append("Duration: ").append(hours).append(" hours, ").append(minutes).append(" minutes").append("\n")
                .append("Full Name: ").append(fullName).append("\n");
        if (!reason.isEmpty()) {
            reviewMessage.append("Reason: ").append(reason).append("\n");
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Review Your OT Request")
                .setMessage(reviewMessage.toString())
                .setPositiveButton("Confirm", (dialog, which) -> createOTCoverageRecord(otType, otDate, fullName, reason, hours, minutes))
                .setNegativeButton("Cancel", (dialog, which) -> showCancelWarning((AlertDialog) dialog))
                .setNeutralButton("Previous", (dialog, which) -> promptForOTDetails(otType, otDate));
        AlertDialog dialog = builder.create();
        dialog.show();
    }
    private void createOTCoverageRecord(String otType, String otDate, String fullName, String reason, int hours, int minutes) {
        showLoadingDialog("Sending request... Please wait.");

        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        String uniqueCoverageID = generateUniqueCoverageID();
        DatabaseReference newCoverageRef = coverageRef.child(uniqueCoverageID);

        Map<String, Object> coverageData = new HashMap<>();

        String position = positionText.getText().toString();
        String schedule = scheduleText.getText().toString();
        String daysOff = daysOffText.getText().toString();

        String coverageType;
        if (otType.equals("OverTime - Pre-Shift")) {
            coverageType = "PREOT";
        } else if (otType.equals("OverTime - Post-Shift")) {
            coverageType = "POSTOT";
        } else {
            coverageType = "RDOT";
        }

        double hoursDecimal = hours + (minutes / 60.0);
        String forCoverageHours = String.format(Locale.US, "%.2f", hoursDecimal);

        coverageData.put("CoverageStatus", "For Approval");
        coverageData.put("CoverageType", coverageType);

        SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
        try {
            Date date = sdf.parse(otDate);
            Calendar calendar = Calendar.getInstance();
            assert date != null;
            calendar.setTime(date);
            String year = String.valueOf(calendar.get(Calendar.YEAR));
            String month = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());

            coverageData.put("CoverageDate", otDate);
            coverageData.put("CoverageID", uniqueCoverageID);
            coverageData.put("CoverageTime", schedule);
            coverageData.put("CoveredHours", "0");
            coverageData.put("Days_Off", daysOff);
            coverageData.put("Employee_ID_Number", employeeId);
            coverageData.put("Phone_Name", phoneName);
            coverageData.put("Schedule", schedule);
            coverageData.put("forCoverageHours", forCoverageHours);
            coverageData.put("Position", position);
            coverageData.put("month", month);
            coverageData.put("year", year);
            coverageData.put("reason", reason);

            coverageData.put("requesterId", employeeId);
            coverageData.put("requesterName", fullName);

            userRef.child("Team").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot teamSnapshot) {
                    String team = teamSnapshot.getValue(String.class);
                    coverageData.put("Team", team);

                    newCoverageRef.setValue(coverageData)
                            .addOnCompleteListener(task -> {
                                hideLoadingDialog();
                                if (task.isSuccessful()) {
                                    Toast.makeText(OnBoard.this, "OT request submitted for approval.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(OnBoard.this, "Failed to create request.", Toast.LENGTH_SHORT).show();
                                }
                            });
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    hideLoadingDialog();
                    Toast.makeText(OnBoard.this, "Failed to fetch team.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (ParseException e) {
            e.printStackTrace();
            hideLoadingDialog();
            Toast.makeText(OnBoard.this, "Error parsing date.", Toast.LENGTH_SHORT).show();
        }
    }
    private void promptForNumberOfDays(String leaveType) {
        if (leaveType.equals("Birthday Leave")) {
            showCalendarDialog(leaveType, 1, new ArrayList<>());
        } else if (leaveType.equals("Bereavement Leave")) {
            showCalendarDialog(leaveType, 0, new ArrayList<>());
        } else {
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(50, 40, 50, 10);
            final EditText daysInput = new EditText(this);
            daysInput.setHint("Please enter the number of leave days.");
            daysInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            layout.addView(daysInput);
            AlertDialog dialog = new AlertDialog.Builder(OnBoard.this)
                    .setTitle("Leave Days")
                    .setView(layout)
                    .setPositiveButton("Next", null)
                    .setNegativeButton("Cancel", null)
                    .create();
            dialog.setOnShowListener(dialogInterface -> {
                Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                positiveButton.setOnClickListener(v -> {
                    String daysStr = daysInput.getText().toString().trim();
                    if (daysStr.isEmpty()) {
                        Toast.makeText(OnBoard.this, "Please enter the number of days.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    int daysCount;
                    try {
                        daysCount = Integer.parseInt(daysStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(OnBoard.this, "Invalid number entered.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (daysCount <= 0) {
                        Toast.makeText(OnBoard.this, "Number of days must be positive.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    int availableCredits = 0;
                    switch (leaveType) {
                        case "Vacation Leave":
                            availableCredits = vacationLeaveCredits;
                            break;
                        case "Sick Leave":
                            availableCredits = sickLeaveCredits;
                            break;
                    }
                    if (daysCount > availableCredits && leaveType.equals("Vacation Leave")) {
                        new AlertDialog.Builder(OnBoard.this)
                                .setTitle("Insufficient Credits")
                                .setMessage("You do not have enough vacation leave credits. Do you still want to proceed with the request?")
                                .setPositiveButton("Yes", (confirmDialog, which) -> {
                                    ArrayList<String> selectedDates = new ArrayList<>();
                                    showCalendarDialog(leaveType, daysCount, selectedDates);
                                    dialog.dismiss();
                                })
                                .setNegativeButton("No", null)
                                .show();
                    } else {
                        ArrayList<String> selectedDates = new ArrayList<>();
                        showCalendarDialog(leaveType, daysCount, selectedDates);
                        dialog.dismiss();
                    }
                });
            });
            dialog.setCanceledOnTouchOutside(false);
            dialog.show();
        }
    }
    private void fetchUserDaysOff(Callback<String> callback) {
        if (userRef == null) {
            callback.onResult(null);
            return;
        }
        userRef.child("Days_Off").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String daysOff = snapshot.getValue(String.class);
                    callback.onResult(daysOff);
                } else {
                    callback.onResult(null);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onResult(null);
            }
        });
    }
    private interface Callback<T> {
        void onResult(T result);
    }
    private interface DurationCallback {
        void onDurationSet(int hours, int minutes);
    }
    private void showDurationPicker(final DurationCallback callback) {
        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    if (hourOfDay < 1) {
                        Toast.makeText(OnBoard.this, "Minimum duration is 1 hour.", Toast.LENGTH_SHORT).show();
                    } else if (hourOfDay > 6 || (hourOfDay == 6 && minute > 0)) {
                        Toast.makeText(OnBoard.this, "Maximum duration is 6 hours.", Toast.LENGTH_SHORT).show();
                    } else {
                        callback.onDurationSet(hourOfDay, minute);
                    }
                }, 1, 0, true);

        timePickerDialog.setTitle("Select Duration (HH:MM)");
        timePickerDialog.show();
    }
    private List<Integer> parseDaysOff(String daysOff) {
        List<Integer> disabledDays = new ArrayList<>();
        if (daysOff != null) {
            String[] days = daysOff.split("-");
            for (String day : days) {
                switch (day.toUpperCase()) {
                    case "MON":
                        disabledDays.add(Calendar.MONDAY);
                        break;
                    case "TUE":
                        disabledDays.add(Calendar.TUESDAY);
                        break;
                    case "WED":
                        disabledDays.add(Calendar.WEDNESDAY);
                        break;
                    case "THU":
                        disabledDays.add(Calendar.THURSDAY);
                        break;
                    case "FRI":
                        disabledDays.add(Calendar.FRIDAY);
                        break;
                    case "SAT":
                        disabledDays.add(Calendar.SATURDAY);
                        break;
                    case "SUN":
                        disabledDays.add(Calendar.SUNDAY);
                        break;
                }
            }
        }
        return disabledDays;
    }
    private void fetchHolidays(Callback<List<String>> callback) {
        DatabaseReference holidaysRef = FirebaseDatabase.getInstance().getReference("Holidays");
        holidaysRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> holidayDates = new ArrayList<>();
                for (DataSnapshot holidaySnapshot : snapshot.getChildren()) {
                    String hDate = holidaySnapshot.child("HDate").getValue(String.class);
                    if (hDate != null) {
                        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
                        try {
                            Date date = sdf.parse(hDate);
                            sdf.applyPattern("MM/dd/yyyy");
                            assert date != null;
                            holidayDates.add(sdf.format(date));
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                }
                callback.onResult(holidayDates);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onResult(new ArrayList<>());
            }
        });
    }
    @SuppressLint("SetTextI18n")
    private void showCalendarDialog(String leaveType, int daysCount, ArrayList<String> selectedDates) {
        fetchUserDaysOff(daysOff -> {
            List<Integer> disabledDays = parseDaysOff(daysOff);
            fetchHolidays(holidayDates -> {
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                View dialogView = getLayoutInflater().inflate(R.layout.dialog_calendar, null);
                builder.setView(dialogView);
                calendarView = dialogView.findViewById(R.id.calendarView);
                TextView legendText = dialogView.findViewById(R.id.legendText);
                legendText.setText("Legend:\n \n" +
                        "Green   = Occupied / Available\n" +
                        "Gray    = Unoccupied / Available\n" +
                        "Peach   = Partially Occupied / Available\n" +
                        "Red     = Unavailable\n \n \n" +
                        "NOTE: Grayed out days/dates are also unavailable.");
                calendarView.addDecorator(new DisabledDaysDecorator(disabledDays));
                Calendar calendar = Calendar.getInstance();
                CalendarDay minDate;
                if ("Sick Leave".equals(leaveType) || "Bereavement Leave".equals(leaveType)) {
                    Calendar sevenDaysAgo = Calendar.getInstance();
                    sevenDaysAgo.add(Calendar.DATE, -7);
                    minDate = CalendarDay.from(sevenDaysAgo);
                } else {
                    calendar.add(Calendar.DATE, 15);
                    minDate = CalendarDay.from(calendar);
                }
                if ("Vacation Leave".equals(leaveType) || "Birthday Leave".equals(leaveType)) {
                    if ("Birthday Leave".equals(leaveType)) {
                        fetchUserBirthday(calendarView, leaveType, daysCount, selectedDates, dialogView);
                    } else {
                        calendarView.state().edit()
                                .setMinimumDate(minDate)
                                .commit();
                        showLoadingDialog("Loading calendar... Please wait.");
                        fetchDateAvailability(calendarView, () -> {
                            hideLoadingDialog();
                            calendarDialog = builder.create();
                            calendarDialog.setCanceledOnTouchOutside(false);
                            calendarDialog.setOnDismissListener(dialog -> hideLoadingDialog());
                            calendarDialog.show();
                            for (String dateStr : selectedDates) {
                                CalendarDay date = parseDate(dateStr);
                                if (date != null) {
                                    calendarView.addDecorator(new EventDecorator(Color.BLUE, date));
                                    calendarView.addDecorator(new DisabledDateDecorator(date));
                                }
                            }
                            calendarView.setOnDateChangedListener((widget, date, selected) -> {
                                String formattedDate = String.format(Locale.getDefault(), "%01d/%01d/%04d",
                                        date.getMonth() + 1,
                                        date.getDay(),
                                        date.getYear());
                                if (selected) {
                                    handleDateSelection(date, formattedDate, selectedDates, daysCount, leaveType, disabledDays);
                                }
                            });
                            disableRedIndicatorDates(calendarView, holidayDates, disabledDays);
                        });
                    }
                } else if ("Bereavement Leave".equals(leaveType) || "Sick Leave".equals(leaveType)) {
                    calendarView.state().edit()
                            .setMinimumDate(minDate)
                            .commit();
                    showLoadingDialog("Loading calendar... Please wait.");
                    fetchDateAvailability(calendarView, () -> {
                        hideLoadingDialog();
                        calendarDialog = builder.create();
                        calendarDialog.setCanceledOnTouchOutside(false);
                        calendarDialog.setOnDismissListener(dialog -> hideLoadingDialog());
                        calendarDialog.show();
                        for (String dateStr : selectedDates) {
                            CalendarDay date = parseDate(dateStr);
                            if (date != null) {
                                calendarView.addDecorator(new EventDecorator(Color.BLUE, date));
                                calendarView.addDecorator(new DisabledDateDecorator(date));
                            }
                        }
                        calendarView.setOnDateChangedListener((widget, date, selected) -> {
                            String formattedDate = String.format(Locale.getDefault(), "%01d/%01d/%04d",
                                    date.getMonth() + 1,
                                    date.getDay(),
                                    date.getYear());
                            if (selected) {
                                handleDateSelection(date, formattedDate, selectedDates, daysCount, leaveType, disabledDays);
                            }
                        });
                    });
                } else {
                    calendarView.state().edit()
                            .setMinimumDate(CalendarDay.today())
                            .commit();
                    showLoadingDialog("Loading calendar... Please wait.");
                    fetchDateAvailability(calendarView, () -> {
                        hideLoadingDialog();
                        calendarDialog = builder.create();
                        calendarDialog.setCanceledOnTouchOutside(false);
                        calendarDialog.setOnDismissListener(dialog -> hideLoadingDialog());
                        calendarDialog.show();
                        for (String dateStr : selectedDates) {
                            CalendarDay date = parseDate(dateStr);
                            if (date != null) {
                                calendarView.addDecorator(new EventDecorator(Color.BLUE, date));
                                calendarView.addDecorator(new DisabledDateDecorator(date));
                            }
                        }
                        calendarView.setOnDateChangedListener((widget, date, selected) -> {
                            String formattedDate = String.format(Locale.getDefault(), "%01d/%01d/%04d",
                                    date.getMonth() + 1,
                                    date.getDay(),
                                    date.getYear());
                            if (selected) {
                                handleDateSelection(date, formattedDate, selectedDates, daysCount, leaveType, disabledDays);
                            }
                        });
                        disableRedIndicatorDates(calendarView, holidayDates, disabledDays);
                    });
                }
            });
        });
    }
    public static class DisabledDaysDecorator implements DayViewDecorator {
        private final List<Integer> disabledDays;
        public DisabledDaysDecorator(List<Integer> disabledDays) {
            this.disabledDays = disabledDays;
        }
        @Override
        public boolean shouldDecorate(CalendarDay day) {
            Calendar calendar = Calendar.getInstance();
            calendar.set(day.getYear(), day.getMonth(), day.getDay());
            int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
            return disabledDays.contains(dayOfWeek);
        }
        @Override
        public void decorate(DayViewFacade view) {
            view.setDaysDisabled(true);
        }
    }
    public static class DisabledDateDecorator implements DayViewDecorator {
        private final CalendarDay date;
        public DisabledDateDecorator(CalendarDay date) {
            this.date = date;
        }
        @Override
        public boolean shouldDecorate(CalendarDay day) {
            return day.equals(date);
        }
        @Override
        public void decorate(DayViewFacade view) {
            view.setDaysDisabled(false);
        }
    }
    private void disableRedIndicatorDates(MaterialCalendarView calendarView, List<String> holidayDates, List<Integer> disabledDays) {
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH);
        int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
        for (int year = currentYear; year <= currentYear + 1; year++) {
            for (int month = 0; month < 12; month++) {
                int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                for (int day = 1; day <= daysInMonth; day++) {
                    CalendarDay calendarDay = CalendarDay.from(year, month, day);
                    Log.d("CalendarDebug", "Disabling date if needed: " + calendarDay);
                    if (calendarDay.isBefore(CalendarDay.from(currentYear, currentMonth, currentDay))) {
                        calendarView.addDecorator(new DisabledDateDecorator(calendarDay));
                    } else {
                        Calendar tempCalendar = Calendar.getInstance();
                        tempCalendar.set(year, month, day);
                        int dayOfWeek = tempCalendar.get(Calendar.DAY_OF_WEEK);
                        if (disabledDays.contains(dayOfWeek)) {
                            calendarView.addDecorator(new DisabledDateDecorator(calendarDay));
                        }
                        @SuppressLint("DefaultLocale") String formattedDate = String.format("%01d/%01d/%04d",
                                month + 1, day, year);
                        if (holidayDates.contains(formattedDate)) {
                            calendarView.addDecorator(new EventDecorator(Color.RED, calendarDay));
                            calendarView.addDecorator(new DisabledDateDecorator(calendarDay));
                        }
                    }
                }
            }
        }
    }
    private void highlightSelectedDate(CalendarDay date) {
        calendarView.addDecorator(new EventDecorator(Color.BLUE, date));
    }
    private boolean isDateConsecutive(List<String> selectedDates, String newDate) {
        if (selectedDates.isEmpty()) return false;
        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
        try {
            Date newDateObj = sdf.parse(newDate);
            for (String dateStr : selectedDates) {
                Date dateObj = sdf.parse(dateStr);
                assert newDateObj != null;
                assert dateObj != null;
                long diff = Math.abs(newDateObj.getTime() - dateObj.getTime());
                if (diff <= 86400000L) {
                    int consecutiveCount = 1;
                    for (int i = 0; i < selectedDates.size() - 1; i++) {
                        Date current = sdf.parse(selectedDates.get(i));
                        Date next = sdf.parse(selectedDates.get(i + 1));
                        assert next != null;
                        assert current != null;
                        if (Math.abs(next.getTime() - current.getTime()) <= 86400000L) {
                            consecutiveCount++;
                            if (consecutiveCount >= 3) {
                                return true;
                            }
                        } else {
                            consecutiveCount = 1;
                        }
                    }
                }
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }
    private boolean isTotalConsecutiveDaysValid(String leaveDatesStr, List<Integer> disabledDays) {
        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
        try {
            String[] dateStrs = leaveDatesStr.split(",");
            List<Date> leaveDates = new ArrayList<>();
            for (String dateStr : dateStrs) {
                leaveDates.add(sdf.parse(dateStr.trim()));
            }
            if (leaveDates.isEmpty()) {
                return true;
            }
            Collections.sort(leaveDates);
            Date earliestDate = leaveDates.get(0);
            Date latestDate = leaveDates.get(leaveDates.size() - 1);
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(earliestDate);
            Date startDate = calendar.getTime();
            calendar.setTime(latestDate);
            Date endDate = calendar.getTime();
            calendar.setTime(startDate);
            List<Date> allDatesInRange = new ArrayList<>();
            Map<Date, Boolean> isLeaveOrDayOff = new HashMap<>();
            Date currentDate = calendar.getTime();
            while (!currentDate.after(endDate)) {
                allDatesInRange.add(currentDate);
                isLeaveOrDayOff.put(currentDate, false);
                calendar.add(Calendar.DATE, 1);
                currentDate = calendar.getTime();
            }
            for (Date leaveDate : leaveDates) {
                for (Date date : allDatesInRange) {
                    if (sdf.format(date).equals(sdf.format(leaveDate))) {
                        isLeaveOrDayOff.put(date, true);
                        break;
                    }
                }
            }
            for (Date date : allDatesInRange) {
                calendar.setTime(date);
                int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
                if (disabledDays.contains(dayOfWeek)) {
                    isLeaveOrDayOff.put(date, true);
                }
            }
            int currentStreak = 0;
            int maxStreak = 0;
            for (Date date : allDatesInRange) {
                if (Boolean.TRUE.equals(isLeaveOrDayOff.get(date))) {
                    currentStreak++;
                    maxStreak = Math.max(maxStreak, currentStreak);
                    if (maxStreak > 5) {
                        return false;
                    }
                } else {
                    currentStreak = 0;
                }
            }
            return true;
        } catch (ParseException e) {
            e.printStackTrace();
            return false;
        }
    }
    private void validateLeaveRequest(List<String> selectedDates, ValidationCallback callback) {
        fetchUserLeaveRequestsForMonth(leaveRequests -> {
            fetchUserDaysOff(daysOff -> {
                List<Integer> disabledDays = parseDaysOff(daysOff);
                List<String> allDates = new ArrayList<>(leaveRequests);
                allDates.addAll(selectedDates);
                allDates.sort((d1, d2) -> {
                    @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
                    try {
                        Date date1 = sdf.parse(d1);
                        Date date2 = sdf.parse(d2);
                        assert date1 != null;
                        return date1.compareTo(date2);
                    } catch (ParseException e) {
                        e.printStackTrace();
                        return 0;
                    }
                });
                String allDatesStr = String.join(",", allDates);
                if (!isTotalConsecutiveDaysValid(allDatesStr, disabledDays)) {
                    callback.onValidationFailure("This request would exceed the maximum of 5 consecutive days off (including your days off).");
                    return;
                }
                callback.onValidationSuccess();
            });
        });
    }
    private void fetchUserLeaveRequestsForMonth(LeaveRequestsCallback callback) {
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH);
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        leaveRequestRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> leaveRequests = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    if (employeeId.equals(employeeIdFromRequest)) {
                        String status = child.child("status").getValue(String.class);
                        if ("Approved".equals(status)) {
                            String leaveDate = child.child("leaveDate").getValue(String.class);
                            if (leaveDate != null) {
                                String[] dates = leaveDate.split(",");
                                for (String date : dates) {
                                    date = date.trim();
                                    try {
                                        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
                                        Date parsedDate = sdf.parse(date);
                                        Calendar leaveCalendar = Calendar.getInstance();
                                        assert parsedDate != null;
                                        leaveCalendar.setTime(parsedDate);
                                        if (leaveCalendar.get(Calendar.YEAR) == currentYear && leaveCalendar.get(Calendar.MONTH) == currentMonth) {
                                            leaveRequests.add(date);
                                        }
                                    } catch (ParseException e) {
                                        e.printStackTrace();
                                    }
                                }
                            }
                        }
                    }
                }
                callback.onLeaveRequestsFetched(leaveRequests);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onLeaveRequestsFetched(new ArrayList<>());
            }
        });
    }
    private interface LeaveRequestsCallback {
        void onLeaveRequestsFetched(List<String> leaveRequests);
    }
    private interface ValidationCallback {
        void onValidationSuccess();
        void onValidationFailure(String message);
    }
    private void fetchUserBirthday(MaterialCalendarView calendarView, String leaveType, int daysCount, ArrayList<String> selectedDates, View dialogView) {
        userRef.child("Birth_date").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String birthDateStr = snapshot.getValue(String.class);
                    if (birthDateStr != null) {
                        try {
                            Date birthDate = null;
                            try {
                                SimpleDateFormat sdfWithTime = new SimpleDateFormat("M/d/yyyy h:mm:ss a", Locale.getDefault());
                                birthDate = sdfWithTime.parse(birthDateStr);
                            } catch (ParseException e) {
                                SimpleDateFormat sdfWithoutTime = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
                                birthDate = sdfWithoutTime.parse(birthDateStr);
                            }
                            if (birthDate == null) {
                                Toast.makeText(OnBoard.this, "Error parsing birthday date format.", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            Calendar birthCalendar = Calendar.getInstance();
                            birthCalendar.setTime(birthDate);
                            int birthMonth = birthCalendar.get(Calendar.MONTH);
                            int birthDay = birthCalendar.get(Calendar.DAY_OF_MONTH);
                            Calendar currentCalendar = Calendar.getInstance();
                            int currentMonth = currentCalendar.get(Calendar.MONTH);
                            Calendar birthdayThisYear = (Calendar) birthCalendar.clone();
                            birthdayThisYear.set(Calendar.YEAR, currentCalendar.get(Calendar.YEAR));
                            if (currentMonth > birthMonth) {
                                Toast.makeText(OnBoard.this, "Your birthday has already passed for this year. You cannot send a birthday leave request.", Toast.LENGTH_LONG).show();
                                return;
                            }
                            if (currentMonth == birthMonth && currentCalendar.get(Calendar.DAY_OF_MONTH) > birthDay) {
                                Toast.makeText(OnBoard.this, "Your birthday has already passed this month. You cannot send a birthday leave request.", Toast.LENGTH_LONG).show();
                                return;
                            }
                            long diffMillis = birthdayThisYear.getTimeInMillis() - currentCalendar.getTimeInMillis();
                            long diffDays = TimeUnit.MILLISECONDS.toDays(diffMillis);
                            if (diffDays < 15) {
                                Toast.makeText(OnBoard.this, "Birthday leave request cannot be made within 15 days of your birthday.", Toast.LENGTH_LONG).show();
                                return;
                            }
                            Calendar restrictionStartCalendar = (Calendar) currentCalendar.clone();
                            restrictionStartCalendar.add(Calendar.DAY_OF_YEAR, 15);
                            Calendar restrictionEndCalendar = (Calendar) birthdayThisYear.clone();
                            restrictionEndCalendar.add(Calendar.DAY_OF_YEAR, 7);
                            calendarView.state().edit()
                                    .setMinimumDate(CalendarDay.from(restrictionStartCalendar))
                                    .setMaximumDate(CalendarDay.from(restrictionEndCalendar))
                                    .commit();
                            showLoadingDialog("Loading calendar... Please wait.");
                            fetchDateAvailability(calendarView, () -> {
                                hideLoadingDialog();
                                calendarDialog = new AlertDialog.Builder(OnBoard.this)
                                        .setView(dialogView)
                                        .create();
                                calendarDialog.setOnDismissListener(dialog -> hideLoadingDialog());
                                calendarDialog.show();
                                calendarView.setOnDateChangedListener((widget, date, selected) -> {
                                    @SuppressLint("DefaultLocale") String formattedDate = String.format("%01d/%01d/%04d",
                                            date.getMonth() + 1,
                                            date.getDay(),
                                            date.getYear());
                                    isDateAvailable(formattedDate, result -> {
                                        if (result) {
                                            selectedDates.add(formattedDate);
                                            if (selectedDates.size() < daysCount) {
                                                Toast.makeText(OnBoard.this, "Select more dates.", Toast.LENGTH_SHORT).show();
                                            } else {
                                                String datesString = String.join(",", selectedDates);
                                                promptForLeaveDetails(leaveType, datesString);
                                                calendarDialog.dismiss();
                                            }
                                        } else {
                                            Toast.makeText(OnBoard.this, "Selected date is fully occupied. Please choose another date.", Toast.LENGTH_LONG).show();
                                        }
                                    });
                                });
                            });
                        } catch (ParseException e) {
                            e.printStackTrace();
                            Toast.makeText(OnBoard.this, "Error parsing birthday date.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OnBoard.this, "Failed to fetch birthday date.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void fetchDateAvailability(MaterialCalendarView calendarView, Runnable onComplete) {
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        leaveRequestRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                calendarView.removeDecorators();
                Map<CalendarDay, Integer> dateCountMap = new HashMap<>();
                Map<CalendarDay, Integer> positionCountMap = new HashMap<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String status = child.child("status").getValue(String.class);
                    if ("Approved".equals(status)) {
                        String leaveDate = child.child("leaveDate").getValue(String.class);
                        String position = child.child("Position").getValue(String.class);
                        if (leaveDate != null) {
                            String[] dates = leaveDate.split(",");
                            for (String date : dates) {
                                date = date.trim();
                                CalendarDay calendarDay = parseDate(date);
                                if (calendarDay != null) {
                                    dateCountMap.put(calendarDay, dateCountMap.getOrDefault(calendarDay, 0) + 1);
                                    if (position != null) {
                                        positionCountMap.put(calendarDay, positionCountMap.getOrDefault(calendarDay, 0) + 1);
                                    }
                                }
                            }
                        }
                    }
                }
                Calendar calendar = Calendar.getInstance();
                int currentYear = calendar.get(Calendar.YEAR);
                int currentMonth = calendar.get(Calendar.MONTH);
                int currentDay = calendar.get(Calendar.DAY_OF_MONTH);
                fetchHolidays(holidayDates -> {
                    for (int year = currentYear; year <= currentYear + 1; year++) {
                        for (int month = 0; month < 12; month++) {
                            int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                            for (int day = 1; day <= daysInMonth; day++) {
                                CalendarDay calendarDay = CalendarDay.from(year, month, day);
                                if (calendarDay.isBefore(CalendarDay.from(currentYear, currentMonth, currentDay))) {
                                    calendarView.addDecorator(new DisabledDateDecorator(calendarDay));
                                } else if (dateCountMap.containsKey(calendarDay)) {
                                    int count = dateCountMap.get(calendarDay);
                                    if (count < 5) {
                                        calendarView.addDecorator(new EventDecorator(Color.GREEN, calendarDay));
                                    } else if (count < 10) {
                                        int decoratorColor = ContextCompat.getColor(getApplicationContext(), R.color.salmon_light);
                                        calendarView.addDecorator(new EventDecorator(decoratorColor, calendarDay));
                                    } else {
                                        calendarView.addDecorator(new EventDecorator(Color.RED, calendarDay));
                                    }
                                } else {
                                    calendarView.addDecorator(new EventDecorator(Color.GRAY, calendarDay));
                                }
                                @SuppressLint("DefaultLocale") String formattedDate = String.format("%01d/%01d/%04d", month + 1, day, year);
                                if (holidayDates.contains(formattedDate)) {
                                    calendarView.addDecorator(new EventDecorator(Color.RED, calendarDay));
                                    calendarView.addDecorator(new DisabledDateDecorator(calendarDay));
                                }
                            }
                        }
                    }
                    forcefullyAddIndicators(calendarView);
                    onComplete.run();
                });
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                hideLoadingDialog();
                Toast.makeText(OnBoard.this, "Failed to check date availability.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void forcefullyAddIndicators(MaterialCalendarView calendarView) {
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        for (int year = currentYear; year <= currentYear + 1; year++) {
            for (int month = 0; month < 12; month++) {
                CalendarDay calendarDay = CalendarDay.from(year, month, 31);
                calendar.set(year, month, 1);
                int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                if (daysInMonth == 31) {
                    calendarView.addDecorator(new EventDecorator(Color.GRAY, calendarDay));
                }
            }
        }
    }
    private CalendarDay parseDate(String dateStr) {
        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
        try {
            Date date = sdf.parse(dateStr);
            Calendar calendar = Calendar.getInstance();
            assert date != null;
            calendar.setTime(date);
            return CalendarDay.from(calendar);
        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }
    @SuppressLint("SetTextI18n")
    private AlertDialog createLoadingDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        builder.setView(dialogView);
        builder.setCancelable(false);
        TextView loadingMessage = dialogView.findViewById(R.id.tvLoadingMessage);
        ProgressBar progressBar = dialogView.findViewById(R.id.progressBar);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(dialogInterface -> {
            loadingMessage.setText("Loading...");
            progressBar.setVisibility(View.VISIBLE);
        });
        return dialog;
    }
    private void showLoadingDialog(String message) {
        if (loadingDialog != null) {
            TextView loadingMessage = loadingDialog.findViewById(R.id.tvLoadingMessage);
            if (loadingMessage != null) {
                loadingMessage.setText(message);
            }
            loadingDialog.show();
        }
    }
    private void hideLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }
    private void isDateAvailable(String date, DateAvailabilityCallback callback) {
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance()
                .getReference("LeaveRequests");
        String employeePosition = roleText.getText().toString();
        leaveRequestRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int positionCount = 0;
                int totalCount = 0;
                boolean userHasLeaveRequest = false;
                for (DataSnapshot child : snapshot.getChildren()) {
                    String leaveDate = child.child("leaveDate").getValue(String.class);
                    String position = child.child("Position").getValue(String.class);
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    String status = child.child("status").getValue(String.class);
                    if (leaveDate != null && leaveDate.contains(date)) {
                        if (!"Cancelled".equals(status)) {
                            totalCount++;
                            if (position != null && position.equals(employeePosition)) {
                                positionCount++;
                            }
                            if (employeeId.equals(employeeIdFromRequest)) {
                                userHasLeaveRequest = true;
                            }
                        }
                    }
                }
                boolean isAvailable = !userHasLeaveRequest && totalCount < 10 && positionCount < 5;
                if (!isAvailable) {
                    if (userHasLeaveRequest) {
                        Toast.makeText(OnBoard.this, "You have already requested a leave on this date. Please try selecting other dates.", Toast.LENGTH_LONG).show();
                    } else if (positionCount >= 5) {
                        Toast.makeText(OnBoard.this, "Maximum number of people from your position already have leave on this date.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(OnBoard.this, "Maximum number of people already have leave on this date.", Toast.LENGTH_LONG).show();
                    }
                }
                callback.onResult(isAvailable);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OnBoard.this, "Failed to check date availability.", Toast.LENGTH_SHORT).show();
                callback.onResult(false);
            }
        });
    }
    private interface DateAvailabilityCallback {
        void onResult(boolean isAvailable);
    }
    private void promptForLeaveDetails(String leaveType, String leaveDates) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dailog_leave_request, null);
        builder.setView(dialogView);
        final EditText etFullName = dialogView.findViewById(R.id.etFullName);
        final EditText etReason = dialogView.findViewById(R.id.etReason);
        etFullName.setText(fullNameText.getText().toString());
        String dialogTitle = leaveType + " | Request Details";
        AlertDialog dialog = builder.setTitle(dialogTitle)
                .setPositiveButton("Next", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(dlg -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String fullName = etFullName.getText().toString().trim();
                String reason = etReason.getText().toString().trim();
                if (fullName.isEmpty()) {
                    Toast.makeText(OnBoard.this, "Please enter your full name.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (leaveType.equals("Birthday Leave") && reason.isEmpty()) {
                    reason = "Birthday Leave/Celebration";
                }
                if (!leaveType.equals("Birthday Leave") && reason.isEmpty()) {
                    Toast.makeText(OnBoard.this, "Please enter your reason for leave.", Toast.LENGTH_LONG).show();
                    return;
                }
                dialog.dismiss();
                List<String> leaveDatesList = Arrays.asList(leaveDates.split(","));
                showReviewDialog(leaveType, leaveDatesList, fullName, reason);
            });
            Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            negative.setOnClickListener(v -> showCancelWarning(dialog));
        });
        dialog.show();
    }
    private void showCancelWarning(AlertDialog dialog) {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Request")
                .setMessage("Are you sure you want to cancel your request?")
                .setPositiveButton("Yes", (dialogInterface, i) -> dialog.dismiss())
                .setNegativeButton("No", null)
                .show();
    }
    private boolean isRepetitive(String reason) {
        for (int i = 0; i < reason.length() - 1; i++) {
            if (reason.charAt(i) == reason.charAt(i + 1)) {
                return true;
            }
        }
        return false;
    }
    private void showReviewDialog(String leaveType, List<String> leaveDates, String fullName, String reason) {
        StringBuilder reviewMessage = new StringBuilder();
        reviewMessage.append("Leave Type: ").append(leaveType).append("\n")
                .append("Leave Dates: ").append(String.join(", ", leaveDates)).append("\n")
                .append("Full Name: ").append(fullName).append("\n");
        if (!reason.isEmpty()) {
            reviewMessage.append("Reason: ").append(reason).append("\n");
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Review Your Request")
                .setMessage(reviewMessage.toString())
                .setPositiveButton("Confirm", (dialog, which) -> sendLeaveRequest(leaveType, leaveDates, fullName, reason))
                .setNegativeButton("Cancel", (dialog, which) -> showCancelWarning((AlertDialog) dialog))
                .setNeutralButton("Previous", (dialog, which) -> promptForLeaveDetailsWithProgress(leaveType, leaveDates, fullName, reason));
        AlertDialog dialog = builder.create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }
    private void promptForLeaveDetailsWithProgress(String leaveType, List<String> leaveDates, String fullName, String reason) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dailog_leave_request, null);
        builder.setView(dialogView);
        final EditText etFullName = dialogView.findViewById(R.id.etFullName);
        final EditText etReason = dialogView.findViewById(R.id.etReason);
        etFullName.setText(fullName);
        etReason.setText(reason);
        String dialogTitle = leaveType + " | Request Details";
        AlertDialog dialog = builder.setTitle(dialogTitle)
                .setPositiveButton("Next", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnShowListener(dlg -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String updatedFullName = etFullName.getText().toString().trim();
                String updatedReason = etReason.getText().toString().trim();
                if (updatedFullName.isEmpty()) {
                    Toast.makeText(OnBoard.this, "Please enter your full name.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (updatedReason.isEmpty()) {
                    Toast.makeText(OnBoard.this, "Please enter your reason for leave.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (updatedReason.length() < 4) {
                    Toast.makeText(OnBoard.this, "Minimum of 4 letters is needed. Please input a valid reason.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (isRepetitive(updatedReason)) {
                    Toast.makeText(OnBoard.this, "Reason contains repetitive letters. Please input a valid reason.", Toast.LENGTH_LONG).show();
                    return;
                }
                dialog.dismiss();
                showReviewDialog(leaveType, leaveDates, updatedFullName, updatedReason);
            });
            Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            negative.setOnClickListener(v -> showCancelWarning(dialog));
        });
        dialog.show();
    }
    private void sendLeaveRequest(String leaveType, List<String> leaveDates, String fullName, String reason) {
        showLoadingDialog("Sending request... Please wait.");
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        String position = positionText.getText().toString();
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy h:mm:ss a", Locale.getDefault());
        String convertedTimestamp = sdf.format(calendar.getTime());
        String schedule = scheduleText.getText().toString();
        String daysOff = daysOffText.getText().toString();
        userRef.child("proofUrl").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String proofUrl = snapshot.exists() ? snapshot.getValue(String.class) : "No proof URL provided";
                int availableCredits = vacationLeaveCredits;
                int daysToDeduct = Math.min(availableCredits, leaveDates.size());
                for (int i = 0; i < leaveDates.size(); i++) {
                    String leaveDate = leaveDates.get(i);
                    String requestId = leaveRequestRef.push().getKey();
                    if (requestId == null) {
                        hideLoadingDialog();
                        Toast.makeText(OnBoard.this, "Error generating request ID.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String status = (i < daysToDeduct) ? "Approved" : "Pending";
                    SimpleDateFormat dateFormatter = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
                    try {
                        Date date = dateFormatter.parse(leaveDate);
                        assert date != null;
                        calendar.setTime(date);
                        String monthName = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());
                        LeaveRequest request = new LeaveRequest(requestId, leaveType, status, System.currentTimeMillis(),
                                leaveDate, reason, proofUrl, fullName, "", position, year, monthName, convertedTimestamp,
                                employeeId, daysOff, schedule, phoneName, "None", "None");
                        leaveRequestRef.child(requestId).setValue(request)
                                .addOnCompleteListener(task -> {
                                    if (task.isSuccessful() && "Approved".equals(status)) {
                                        createCoverageRecord(leaveType, leaveDate, schedule, daysOff, position, employeeId, phoneName);
                                    }
                                });
                    } catch (ParseException e) {
                        e.printStackTrace();
                    }
                }
                hideLoadingDialog();
                Toast.makeText(OnBoard.this, "Leave request submitted.", Toast.LENGTH_SHORT).show();
                if (leaveType.equals("Vacation Leave")) {
                    updateCredit(leaveType, daysToDeduct);
                } else if (leaveType.equals("Birthday Leave")) {
                    updateCredit(leaveType, 1);
                }
                if ("Vacation Leave".equals(leaveType) || "Birthday Leave".equals(leaveType)) {
                    for (String leaveDate : leaveDates) {
                        createAttendanceRecord(leaveType, leaveDate);
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                hideLoadingDialog();
                Toast.makeText(OnBoard.this, "Failed to fetch proof URL.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private String generateUniqueCoverageID() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        StringBuilder coverageId = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < 14; i++) {
            coverageId.append(characters.charAt(random.nextInt(characters.length())));
        }

        return coverageId.toString();
    }
    private void createCoverageRecord(String leaveType, String leaveDate, String schedule, String daysOff, String position, String employeeId, String phoneName) {
        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");
        String uniqueCoverageID = generateUniqueCoverageID();
        DatabaseReference newCoverageRef = coverageRef.child(uniqueCoverageID);
        Map<String, Object> coverageData = new HashMap<>();

        String requesterFullName = fullNameText.getText().toString();

        SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
        try {
            Date date = sdf.parse(leaveDate);
            Calendar calendar = Calendar.getInstance();
            assert date != null;
            calendar.setTime(date);
            String year = String.valueOf(calendar.get(Calendar.YEAR));
            String month = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());
            coverageData.put("CoverageDate", leaveDate);
            coverageData.put("CoverageID", uniqueCoverageID);
            coverageData.put("CoverageStatus", "Available");
            coverageData.put("CoverageTime", schedule);
            coverageData.put("CoverageType", leaveType);
            coverageData.put("CoveredHours", "0");
            coverageData.put("Days_Off", daysOff);
            coverageData.put("Employee_ID_Number", employeeId);
            coverageData.put("Phone_Name", phoneName);
            coverageData.put("Schedule", schedule);
            coverageData.put("forCoverageHours", "8");
            coverageData.put("Position", position);
            coverageData.put("month", month);
            coverageData.put("year", year);

            coverageData.put("requesterId", employeeId);
            coverageData.put("requesterName", requesterFullName);

            userRef.child("Team").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot teamSnapshot) {
                    String team = teamSnapshot.getValue(String.class);
                    coverageData.put("Team", team);
                    newCoverageRef.setValue(coverageData);
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(OnBoard.this, "Failed to fetch team.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (ParseException e) {
            e.printStackTrace();
            Toast.makeText(OnBoard.this, "Error parsing date.", Toast.LENGTH_SHORT).show();
        }
    }
    private void updateCredit(String leaveType, int numberOfDaysToDeduct) {
        DatabaseReference userCreditRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);

        switch (leaveType) {
            case "Vacation Leave":
                int newCredit = vacationLeaveCredits - numberOfDaysToDeduct;
                userCreditRef.child("VL_Credits").setValue(newCredit).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        vacationLeaveCredits = newCredit;
                        vlLeaveText.setText(String.valueOf(vacationLeaveCredits));
                    } else {
                        Toast.makeText(OnBoard.this, "Failed to update " + leaveType + " credits.", Toast.LENGTH_SHORT).show();
                    }
                });
                break;
            case "Sick Leave":
                int newSLCredit = sickLeaveCredits - numberOfDaysToDeduct;
                userCreditRef.child("SL_Credits").setValue(newSLCredit).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        sickLeaveCredits = newSLCredit;
                        slvlText.setText(String.valueOf(sickLeaveCredits));
                    } else {
                        Toast.makeText(OnBoard.this, "Failed to update " + leaveType + " credits.", Toast.LENGTH_SHORT).show();
                    }
                });
                break;
            case "Birthday Leave":
                int newBLCredit = bereavementLeaveCredits - numberOfDaysToDeduct;
                userCreditRef.child("BL_Credit").setValue(newBLCredit).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        bereavementLeaveCredits = newBLCredit;
                        blLeaveText.setText(String.valueOf(bereavementLeaveCredits));
                    } else {
                        Toast.makeText(OnBoard.this, "Failed to update " + leaveType + " credits.", Toast.LENGTH_SHORT).show();
                    }
                });
                break;
        }
    }
    public static class OTRequest {
        public String requestId;
        public String otType;
        public String status;
        public long timestamp;
        public String otDate;
        public String reason;
        public String fullName;
        public String position;
        public OTRequest() {
        }
        public OTRequest(String requestId, String otType, String status, long timestamp, String otDate,
                         String reason, String fullName, String position) {
            this.requestId = requestId;
            this.otType = otType;
            this.status = status;
            this.timestamp = timestamp;
            this.otDate = otDate;
            this.reason = reason;
            this.fullName = fullName;
            this.position = position;
        }
    }

    public static class LeaveRequest {
        public String requestId;
        public String leaveType;
        public String status;
        public long timestamp;
        public String leaveDate;
        public String reason;
        public String proofUrl;
        public String Full_Name;
        public String days;
        public String position;
        public int year;
        public String month;
        public String convertedTimestamp;
        public String Employee_ID_Number;
        public String Days_Off;
        public String Schedule;
        public String Phone_Name;
        public String Coverage_Status;
        public String Cancellation_Reason;
        public LeaveRequest() {
        }
        public LeaveRequest(String requestId, String leaveType, String status, long timestamp, String leaveDate,
                            String reason, String proofUrl, String Full_Name, String days,
                            String position, int year, String month, String convertedTimestamp, String Employee_ID_Number,
                            String Days_Off, String Schedule, String Phone_Name, String Coverage_Status, String Cancellation_Reason) {
            this.requestId = requestId;
            this.leaveType = leaveType;
            this.status = status;
            this.timestamp = timestamp;
            this.leaveDate = leaveDate;
            this.reason = reason;
            this.proofUrl = proofUrl;
            this.Full_Name = Full_Name;
            this.days = days;
            this.position = position;
            this.year = year;
            this.month = month;
            this.convertedTimestamp = convertedTimestamp;
            this.Employee_ID_Number = Employee_ID_Number;
            this.Days_Off = Days_Off;
            this.Schedule = Schedule;
            this.Phone_Name = Phone_Name;
            this.Coverage_Status = Coverage_Status;
            this.Cancellation_Reason = Cancellation_Reason;
        }
    }
    private void fetchClockStatus(String employeeId) {
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
        userRef.child("isClockedIn").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean isClockedIn = snapshot.exists() && snapshot.getValue(Boolean.class) != null && Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                updateClockIndicator(isClockedIn);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OnBoard.this, "Failed to fetch clock status.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    @SuppressLint("SetTextI18n")
    private void updateClockIndicator(boolean isClockedIn) {
        if (isClockedIn) {
            indicatorText.setText("Clocked-In");
            indicatorText.setTextColor(getResources().getColor(R.color.green));
        } else {
            indicatorText.setText("Clocked-Out");
            indicatorText.setTextColor(getResources().getColor(R.color.red));
        }
    }
    private void fetchUserData() {
        if (userRef == null) {
            showError("Error: User reference is null.");
            return;
        }
        progressBar.setVisibility(View.VISIBLE);
        retryButton.setVisibility(View.GONE);
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                if (!snapshot.exists()) {
                    showError("No profile data found.");
                    return;
                }
                fullNameText.setText(getValue(snapshot, "Full_Name", "Hello, Agent"));
                roleText.setText(getValue(snapshot, "Role", "N/A"));
                primerEmailText.setText(getValue(snapshot, "Primer_Email", "N/A"));
                scheduleText.setText(getValue(snapshot, "Schedule", "N/A"));
                daysOffText.setText(getValue(snapshot, "Days_Off", "N/A"));
                slvlText.setText(getValue(snapshot, "SL_Credits", "N/A"));
                vlLeaveText.setText(getValue(snapshot, "VL_Credits", "N/A"));
                blLeaveText.setText(getValue(snapshot, "BL_Credit", "N/A"));
                teamText.setText(getValue(snapshot, "Team", "N/A"));
                positionText.setText(getValue(snapshot, "Position", "N/A"));
                dateStartedText.setText(getValue(snapshot, "Date_Started", "N/A"));
                tenureText.setText(getValue(snapshot, "Tenure", "N/A"));
                statusText.setText(getValue(snapshot, "Status", "N/A"));
                empIdText.setText(getValue(snapshot, "Employee_ID_Number", "N/A"));
                String encodedImage = snapshot.child("Profile_Image").getValue(String.class);
                setProfileImage(encodedImage);
                if (encodedImage != null && !encodedImage.isEmpty()) {
                    profileImageView.setImageBitmap(decodeImage(encodedImage));
                } else {
                    profileImageView.setImageResource(R.drawable.default_profile);
                }
                try {
                    sickLeaveCredits = Integer.parseInt(getValue(snapshot, "SL_Credits", "0"));
                } catch (Exception e) {
                    sickLeaveCredits = 0;
                }
                try {
                    vacationLeaveCredits = Integer.parseInt(getValue(snapshot, "VL_Credits", "0"));
                } catch (Exception e) {
                    vacationLeaveCredits = 0;
                }
                try {
                    bereavementLeaveCredits = Integer.parseInt(getValue(snapshot, "BL_Credit", "0"));
                } catch (Exception e) {
                    bereavementLeaveCredits = 0;
                }
                daysOff = getValue(snapshot, "Days_Off", "N/A");
                phoneName = getValue(snapshot, "Phone_Name", "N/A");
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                showError("Error fetching data: " + error.getMessage());
            }
        });
    }
    private void setProfileImage(String encodedImage) {
        if (encodedImage != null && !encodedImage.isEmpty()) {
            if (!isFinishing() && !isDestroyed()) {
                byte[] decodedBytes = Base64.decode(encodedImage, Base64.DEFAULT);
                Glide.with(this)
                        .load(decodedBytes)
                        .apply(RequestOptions.bitmapTransform(new CircleCrop()))
                        .into(profileImageView);
            }
        }
    }
    private String getValue(DataSnapshot snapshot, String key, String defaultValue) {
        if (!snapshot.child(key).exists()) return defaultValue;
        Object value = snapshot.child(key).getValue();
        if (value instanceof String) {
            return (String) value;
        } else if (value instanceof Long || value instanceof Double || value instanceof Integer) {
            return String.valueOf(value);
        } else {
            return defaultValue;
        }
    }
    private Bitmap decodeImage(String encodedImage) {
        byte[] decodedBytes = Base64.decode(encodedImage, Base64.DEFAULT);
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
    }
    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        retryButton.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
        intent.putExtra("SOURCE_ACTIVITY", "OnBoard");
        startActivity(intent);
    }
    private void fetchMergedLeaveRecords() {
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        DatabaseReference coverageRef = FirebaseDatabase.getInstance().getReference("CoverageList");

        leaveRequestRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                SpannableStringBuilder sb = new SpannableStringBuilder();
                final boolean[] isFirst = {true};
                List<Map.Entry<Long, DataSnapshot>> leaveEntries = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    if (employeeId.equals(employeeIdFromRequest)) {
                        String status = child.child("status").getValue(String.class);
                        if ("Pending".equals(status) || "Change Pending".equals(status)) {
                            long timestamp = child.child("timestamp").getValue(Long.class);
                            leaveEntries.add(new AbstractMap.SimpleEntry<>(timestamp, child));
                        }
                    }
                }
                leaveEntries.sort(Map.Entry.comparingByKey());
                fetchProofUrl(proofUrl -> {
                    for (Map.Entry<Long, DataSnapshot> entry : leaveEntries) {
                        DataSnapshot child = entry.getValue();
                        String leaveType = child.child("leaveType").getValue(String.class);
                        String leaveDate = child.child("leaveDate").getValue(String.class);
                        boolean proofAttached = Boolean.TRUE.equals(child.child("proofAttached").getValue(Boolean.class));
                        String leaveInfo = "- " + leaveType + " (" + leaveDate + ")";
                        if (!isFirst[0]) {
                            sb.append(createDynamicDivider(leaveInfo.length())).append("\n");
                        } else {
                            isFirst[0] = false;
                        }
                        sb.append(leaveInfo);
                        if ("Sick Leave".equals(leaveType) || "Bereavement Leave".equals(leaveType)) {
                            if (proofUrl != null && !proofUrl.isEmpty()) {
                                sb.append(" | ");
                                int start = sb.length();
                                sb.append("Attach a Proof");
                                if (proofAttached) {
                                    sb.append(" ✔");
                                    sb.setSpan(new ForegroundColorSpan(Color.GREEN), start, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                                } else {
                                    sb.setSpan(new ForegroundColorSpan(Color.YELLOW), start, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                                }
                                int end = sb.length();
                                sb.setSpan(new ClickableSpan() {
                                    @Override
                                    public void onClick(@NonNull View widget) {
                                        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(proofUrl));
                                        startActivity(browserIntent);
                                    }
                                }, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                        }
                        sb.append("\n");
                    }

                    coverageRef.addListenerForSingleValueEvent(new ValueEventListener() {
                        @SuppressLint("SetTextI18n")
                        @Override
                        public void onDataChange(@NonNull DataSnapshot coverageSnapshot) {
                            for (DataSnapshot child : coverageSnapshot.getChildren()) {
                                String requesterId = child.child("requesterId").getValue(String.class);
                                if (employeeId.equals(requesterId)) {
                                    String status = child.child("CoverageStatus").getValue(String.class);
                                    if ("For Approval".equals(status) || "Ongoing".equals(status) || "Completed".equals(status) || "Disapproved".equals(status)) {

                                        String coverageType = child.child("CoverageType").getValue(String.class);
                                        String coverageDate = child.child("CoverageDate").getValue(String.class);

                                        String readableType;
                                        if ("PREOT".equals(coverageType)) {
                                            readableType = "Pre-Shift OT";
                                        } else if ("POSTOT".equals(coverageType)) {
                                            readableType = "Post-Shift OT";
                                        } else if ("RDOT".equals(coverageType)) {
                                            readableType = "RestDay OT";
                                        } else {
                                            readableType = coverageType;
                                        }
                                        String info = "- " + readableType + " (" + coverageDate + ") [" + status + "]";

                                        if (!isFirst[0]) {
                                            sb.append(createDynamicDivider(info.length())).append("\n");
                                        } else {
                                            isFirst[0] = false;
                                        }
                                        sb.append(info).append("\n");
                                    }
                                }
                            }
                            if (sb.length() > 0) {
                                mergedLeaveRecords.setText(sb);
                                mergedLeaveRecords.setMovementMethod(LinkMovementMethod.getInstance());
                                mergedLeaveRecords.setHighlightColor(Color.TRANSPARENT);
                            } else {
                                mergedLeaveRecords.setText("No pending requests.");
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(OnBoard.this, "Failed to fetch coverage requests.", Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OnBoard.this, "Failed to fetch leave requests.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private String createDynamicDivider(int length) {
        StringBuilder divider = new StringBuilder();
        for (int i = 0; i < length; i++) {
            divider.append("─");
        }
        return divider.toString();
    }
    private void fetchProofUrl(ProofUrlCallback callback) {
        if (userRef != null) {
            userRef.child("proofUrl").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String proofUrl = snapshot.getValue(String.class);
                        callback.onProofUrlFetched(proofUrl);
                    }
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(OnBoard.this, "Failed to fetch proof URL.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    private interface ProofUrlCallback {
        void onProofUrlFetched(String proofUrl);
    }
    public static class EventDecorator implements DayViewDecorator {
        private final int color;
        private final CalendarDay date;
        public EventDecorator(int color, CalendarDay date) {
            this.color = color;
            this.date = date;
        }
        @Override
        public boolean shouldDecorate(CalendarDay day) {
            return day.equals(date);
        }
        @Override
        public void decorate(DayViewFacade view) {
            view.addSpan(new DotSpan(5, color));
        }
    }
    private void handleDateSelection(CalendarDay date, String formattedDate, List<String> selectedDates, int daysCount, String leaveType, List<Integer> disabledDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(date.getYear(), date.getMonth(), date.getDay());
        int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);

        if (disabledDays.contains(dayOfWeek)) {
            Toast.makeText(OnBoard.this, "This date is one of your days off and cannot be selected.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedDates.contains(formattedDate)) {
            Toast.makeText(OnBoard.this, "This date is already selected.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isDateConsecutive(selectedDates, formattedDate)) {
            Toast.makeText(OnBoard.this, "Selected dates cannot exceed 3 consecutive days for a single leave request.", Toast.LENGTH_LONG).show();
            return;
        }
        isDateAvailable(formattedDate, result -> {
            if (!result) {
                Toast.makeText(OnBoard.this, "You have already requested a leave on this date. Please select another date.", Toast.LENGTH_LONG).show();
            } else {
                selectedDates.add(formattedDate);
                highlightSelectedDate(date);
                calendarView.addDecorator(new DisabledDateDecorator(date));

                if (selectedDates.size() < daysCount) {
                    Toast.makeText(OnBoard.this, "Select more dates.", Toast.LENGTH_SHORT).show();
                } else {
                    String datesString = String.join(",", selectedDates);
                    validateLeaveRequest(selectedDates, new ValidationCallback() {
                        @Override
                        public void onValidationSuccess() {
                            promptForLeaveDetails(leaveType, datesString);
                            calendarDialog.dismiss();
                        }
                        @Override
                        public void onValidationFailure(String message) {
                            Toast.makeText(OnBoard.this, message, Toast.LENGTH_LONG).show();
                            selectedDates.remove(formattedDate);
                            calendarView.removeDecorator(new DisabledDateDecorator(date));
                        }
                    });
                }
            }
        });
    }
    private String generateUniqueAttendanceID() {
        DatabaseReference attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance");
        return attendanceRef.push().getKey();
    }
    private String determineStatus(String leaveType) {
        if ("Vacation Leave".equals(leaveType)) {
            return "Vacation Leave";
        } else if ("Birthday Leave".equals(leaveType)) {
            return "Birthday Leave";
        } else {
            return "None";
        }
    }
    private void createAttendanceRecord(String leaveType, String leaveDate) {
        String attendanceID = generateUniqueAttendanceID();
        if (attendanceID == null) {
            Toast.makeText(OnBoard.this, "Error generating attendance ID.", Toast.LENGTH_SHORT).show();
            return;
        }
        DatabaseReference attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance").child(attendanceID);
        String employeeId = empIdText.getText().toString();
        String status = determineStatus(leaveType);
        @SuppressLint("SimpleDateFormat") SimpleDateFormat sdf = new SimpleDateFormat("M/d/yyyy");
        try {
            Date date = sdf.parse(leaveDate);
            Calendar calendar = Calendar.getInstance();
            assert date != null;
            calendar.setTime(date);
            String month = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());
            int year = calendar.get(Calendar.YEAR);
            Map<String, Object> attendanceData = new HashMap<>();
            attendanceData.put("ABonus", 0);
            attendanceData.put("AttendanceID", attendanceID);
            attendanceData.put("Employee_ID_Number", employeeId);
            attendanceData.put("Infraction", 0);
            attendanceData.put("Note", "None");
            attendanceData.put("Phone_Name", phoneName);
            attendanceData.put("RHoliday", 0);
            attendanceData.put("SHoliday", 0);
            attendanceData.put("Status", status);
            attendanceData.put("date_in", leaveDate);
            attendanceData.put("date_out", leaveDate);
            attendanceData.put("isClockedIn", false);
            attendanceData.put("mins_late", 0);
            attendanceData.put("month", month);
            attendanceData.put("time_in", " ");
            attendanceData.put("time_out", " ");
            attendanceData.put("total_hours", 8);
            attendanceData.put("year", year);
            attendanceData.put("recordType", "newType");
            attendanceRef.setValue(attendanceData)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(OnBoard.this, "Leave request submitted.", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(OnBoard.this, "An error occurred on sending your request, please try again later.", Toast.LENGTH_SHORT).show();
                        }
                    });
        } catch (ParseException e) {
            e.printStackTrace();
            Toast.makeText(OnBoard.this, "Error parsing leave date.", Toast.LENGTH_SHORT).show();
        }
    }
    private void setupLeaveRequestListener() {
        DatabaseReference leaveRequestRef = FirebaseDatabase.getInstance().getReference("LeaveRequests");
        leaveRequestRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    String employeeIdFromRequest = child.child("Employee_ID_Number").getValue(String.class);
                    if (employeeId.equals(employeeIdFromRequest)) {
                        String status = child.child("status").getValue(String.class);
                        String leaveType = child.child("leaveType").getValue(String.class);
                        if ("Vacation Leave".equals(leaveType) && "Approved".equals(status)) {
                            if (vacationLeaveCredits == 0) {
                                updateCredit("Vacation Leave", 1);
                            }
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OnBoard.this, "Failed to listen for leave request changes.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
