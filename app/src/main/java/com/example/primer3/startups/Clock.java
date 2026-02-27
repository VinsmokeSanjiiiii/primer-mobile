package com.example.primer3.startups;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.ReminderScheduler;
import com.example.primer3.TimeUtils;
import com.example.primer3.agent.OnBoard;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import android.app.AlertDialog;

public class Clock extends BaseActivity {
    private static final long TIME_TOLERANCE = 300000;
    private static final String PREF_FIRST_TIME_OPEN = "first_time_open";
    private TextView statusText;
    private Button actionButton;
    private DatabaseReference attendanceRef;
    private DatabaseReference userRef;
    private boolean isClockedIn = false;
    private long lastClockInTimestamp = 0;
    private String lastClockInTime = "";
    private String clockInRecordKey;
    private SharedPreferences sharedPreferences;
    private String userSchedule;
    private String employeeId;
    private String phoneName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clock);

        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        statusText = findViewById(R.id.statusText);
        actionButton = findViewById(R.id.actionButton);
        Button viewRecordsButton = findViewById(R.id.viewRecordsButton);
        Button gotoHome = findViewById(R.id.gotoHome);

        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        employeeId = sharedPreferences.getString("Employee_ID_Number", null);
        phoneName = sharedPreferences.getString("Phone_Name", null);
        String team = sharedPreferences.getString("Team", null);

        if (employeeId != null) {
            attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance");
            userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
            DatabaseReference counterRef = FirebaseDatabase.getInstance().getReference("AttendanceID").child("ID");
            checkLastAction();
        }

        actionButton.setOnClickListener(view -> handleClockAction());
        viewRecordsButton.setOnClickListener(view -> {
            Intent intent = new Intent(Clock.this, Attendance.class);
            intent.putExtra("SOURCE_ACTIVITY", "Clock");
            startActivity(intent);
        });
        gotoHome.setOnClickListener(view -> startActivity(new Intent(Clock.this, OnBoard.class)));

        fetchUserScheduleAndDaysOff();
    }
    private void checkLastAction() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    isClockedIn = snapshot.child("isClockedIn").getValue(Boolean.class) != null && Boolean.TRUE.equals(snapshot.child("isClockedIn").getValue(Boolean.class));
                    phoneName = snapshot.child("Phone_Name").getValue(String.class);
                    if (isClockedIn) {
                        fetchLastClockInRecord();
                    } else {
                        updateUI();
                    }
                } else {
                    updateUI();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Clock", "Error fetching clock status: " + error.getMessage());
                Toast.makeText(Clock.this, "Error fetching clock status", Toast.LENGTH_SHORT).show();
                updateUI();
            }
        });
    }

    private void fetchLastClockInRecord() {
        attendanceRef.orderByChild("Employee_ID_Number")
                .equalTo(employeeId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            for (DataSnapshot record : snapshot.getChildren()) {
                                Boolean isClockedInStatus = record.child("isClockedIn").getValue(Boolean.class);
                                if (isClockedInStatus != null && isClockedInStatus) {
                                    clockInRecordKey = record.getKey();

                                    SharedPreferences.Editor editor = sharedPreferences.edit();
                                    editor.putString("lastClockInRecordKey", clockInRecordKey);
                                    editor.apply();

                                    String timeIn = record.child("time_in").getValue(String.class);
                                    String dateIn = record.child("date_in").getValue(String.class);

                                    if (timeIn != null && dateIn != null) {
                                        lastClockInTime = timeIn;
                                        try {
                                            SimpleDateFormat dateTimeFormat = new SimpleDateFormat("M/d/yyyy HH:mm", Locale.getDefault());
                                            Date clockInDate = dateTimeFormat.parse(dateIn + " " + timeIn);
                                            if (clockInDate != null) {
                                                lastClockInTimestamp = clockInDate.getTime();
                                            }
                                        } catch (ParseException e) {
                                            Log.e("Clock", "Error parsing clock-in time", e);
                                        }
                                    }
                                    break;
                                }
                            }
                        }
                        updateUI();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e("Clock", "Error fetching last clock-in: " + error.getMessage());
                        Toast.makeText(Clock.this, "Error fetching last clock-in", Toast.LENGTH_SHORT).show();
                        updateUI();
                    }
                });
    }

    private void fetchSecureServerTime(final TimeCallback callback) {
        DatabaseReference offsetRef = FirebaseDatabase.getInstance().getReference(".info/serverTimeOffset");
        offsetRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Long offset = snapshot.getValue(Long.class);
                if (offset == null) offset = 0L;
                long serverTime = System.currentTimeMillis() + offset;
                long philippinesTime = convertToPhilippinesTime(serverTime);
                callback.onTimeFetched(philippinesTime);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Clock", "Error fetching secure time: " + error.getMessage());
                Toast.makeText(Clock.this, "Error fetching secure time", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private long convertToPhilippinesTime(long serverTime) {
        ZoneId philippinesZoneId = ZoneId.of("Asia/Manila");
        ZonedDateTime serverZonedDateTime = Instant.ofEpochMilli(serverTime).atZone(ZoneId.systemDefault());
        ZonedDateTime philippinesZonedDateTime = serverZonedDateTime.withZoneSameInstant(philippinesZoneId);
        return philippinesZonedDateTime.toInstant().toEpochMilli();
    }

    private void handleClockAction() {
        String message = isClockedIn ? "Are you sure you want to clock out?" : "Are you sure you want to clock in?";
        new AlertDialog.Builder(this)
                .setTitle("Confirmation")
                .setMessage(message)
                .setPositiveButton("Yes", (dialog, which) -> fetchSecureServerTime((secureTime) -> {
                    long deviceTime = System.currentTimeMillis();
                    if (Math.abs(deviceTime - secureTime) > TIME_TOLERANCE) {
                        Toast.makeText(Clock.this, "Device time is incorrect. Please sync your device time.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (isClockedIn) {
                        processClockOut(secureTime);
                    } else {
                        processClockIn(secureTime);
                    }
                }))
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void processClockIn(long secureTime) {
        if (userSchedule == null) {
            Toast.makeText(Clock.this, "Error: Schedule not available.", Toast.LENGTH_SHORT).show();
            return;
        }
        String employeeId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("Employee_ID_Number", "");
        if (employeeId.isEmpty()) {
            Toast.makeText(Clock.this, "Error: Employee ID not found.", Toast.LENGTH_SHORT).show();
            return;
        }
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(Clock.this, "No profile data found.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String team = getValue(snapshot, "Team");
                String work = getValue(snapshot,"workSetup");
                String attendanceId = attendanceRef.push().getKey();
                String[] scheduleParts = userSchedule.split("-");
                if (scheduleParts.length != 2) {
                    Toast.makeText(Clock.this, "Error: Invalid Schedule format.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String scheduledClockInTimeStr = scheduleParts[0].trim();
                SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                SimpleDateFormat dateFormat = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());
                SimpleDateFormat monthFormat = new SimpleDateFormat("MMMM", Locale.getDefault());
                SimpleDateFormat yearFormat = new SimpleDateFormat("yyyy", Locale.getDefault());
                try {
                    Calendar currentCalendar = Calendar.getInstance();
                    currentCalendar.setTimeInMillis(secureTime);
                    Date scheduledClockInTime = timeFormat.parse(scheduledClockInTimeStr);
                    if (scheduledClockInTime == null) {
                        Toast.makeText(Clock.this, "Error parsing scheduled clock-in time.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String currentTimeStr = timeFormat.format(new Date(secureTime));
                    int signedDiffMinutes = TimeUtils.signedMinutesDiff(scheduledClockInTimeStr, currentTimeStr);
                    int minsLate = Math.max(signedDiffMinutes, 0);
                    String date = dateFormat.format(new Date(secureTime));
                    String time = timeFormat.format(new Date(secureTime));
                    String month = monthFormat.format(new Date(secureTime));
                    String year = yearFormat.format(new Date(secureTime));
                    clockInRecordKey = attendanceId;
                    Map<String, Object> timeData = new HashMap<>();
                    timeData.put("date_in", date);
                    timeData.put("time_in", time);
                    timeData.put("month", month);
                    timeData.put("year", year);
                    timeData.put("isClockedIn", true);
                    timeData.put("time_out", "");
                    timeData.put("date_out", "");
                    timeData.put("Employee_ID_Number", employeeId);
                    timeData.put("Phone_Name", phoneName);
                    timeData.put("AttendanceID", attendanceId);
                    timeData.put("Infraction", 0);
                    timeData.put("ABonus", 0);
                    timeData.put("RHoliday", 0);
                    timeData.put("SHoliday", 0);
                    timeData.put("total_hours", 0.0);
                    timeData.put("mins_late", minsLate);
                    timeData.put("Status", "None");
                    timeData.put("Note", "None");
                    timeData.put("workSetup", work);
                    timeData.put("Team", team);
                    attendanceRef.child(clockInRecordKey).setValue(timeData).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            lastClockInTimestamp = secureTime;
                            lastClockInTime = time;
                            isClockedIn = true;
                            SharedPreferences.Editor editor = sharedPreferences.edit();
                            editor.putString("lastClockInRecordKey", clockInRecordKey);
                            editor.apply();
                            updateUI();
                            updateClockStatus(true);
                            Toast.makeText(Clock.this, "Clock-In Successful", Toast.LENGTH_SHORT).show();
                            promptForNote(clockInRecordKey);
                        } else {
                            Log.e("Clock", "Error recording Clock In: " + task.getException().getMessage());
                            Toast.makeText(Clock.this, "Error recording Clock In", Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (ParseException e) {
                    Log.e("Clock", "Error parsing time: " + e.getMessage());
                    Toast.makeText(Clock.this, "Error processing clock-in time.", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Clock.this, "Error fetching team data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String getValue(DataSnapshot snapshot, String key) {
        if (!snapshot.child(key).exists()) return "N/A";
        Object value = snapshot.child(key).getValue();
        if (value instanceof String) {
            return (String) value;
        } else if (value instanceof Long || value instanceof Double || value instanceof Integer) {
            return String.valueOf(value);
        } else {
            return "N/A";
        }
    }

    private void promptForNote(String attendanceRecordKey) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add a Note:");
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        builder.setView(input);
        builder.setPositiveButton("Save", (dialog, which) -> {
            String note = input.getText().toString();
            fetchSecureServerTime((secureTime) -> attendanceRef.child(attendanceRecordKey).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Long clockOutTs = snapshot.child("clock_out_ts").getValue(Long.class);
                    Boolean noteLockedFlag = snapshot.child("note_locked").getValue(Boolean.class);
                    long now = secureTime;
                    boolean isLocked = false;
                    if (clockOutTs != null) {
                        long diff = now - clockOutTs;
                        if (diff >= 6L * 60L * 60L * 1000L) {
                            isLocked = true;
                        }
                    } else if (noteLockedFlag != null && noteLockedFlag) {
                        isLocked = true;
                    }
                    if (isLocked) {
                        runOnUiThread(() -> Toast.makeText(Clock.this,
                                "Note is locked and cannot be modified (locked after 6 hours from clock-out).",
                                Toast.LENGTH_LONG).show());
                        return;
                    }
                    Map<String, Object> noteUpdate = new HashMap<>();
                    noteUpdate.put("Note", note.isEmpty() ? "None" : note);
                    noteUpdate.put("note_last_edited_ts", now);
                    if (clockOutTs != null && (now - clockOutTs) >= 6L * 60L * 60L * 1000L) {
                        noteUpdate.put("note_locked", true);
                    } else {
                        noteUpdate.put("note_locked", false);
                    }
                    attendanceRef.child(attendanceRecordKey).updateChildren(noteUpdate).addOnCompleteListener(task -> {
                        if (!task.isSuccessful()) {
                            Log.e("Clock", "Error saving note: " + task.getException());
                            runOnUiThread(() -> Toast.makeText(Clock.this, "Error saving note", Toast.LENGTH_SHORT).show());
                        }
                    });
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e("Clock", "Error fetching attendance record for note: " + error.getMessage());
                    runOnUiThread(() -> Toast.makeText(Clock.this, "Error fetching record", Toast.LENGTH_SHORT).show());
                }
            }));
        });
        builder.setNegativeButton("Skip", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void processClockOut(long secureTime) {
        String tempKey = sharedPreferences.getString("lastClockInRecordKey", null);
        if (tempKey == null && this.clockInRecordKey != null) {
            tempKey = this.clockInRecordKey;
        }
        if (tempKey == null) {
            Toast.makeText(Clock.this, "No active clock-in record found.", Toast.LENGTH_SHORT).show();
            return;
        }

        final String activeRecordKey = tempKey;

        attendanceRef.child(activeRecordKey).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String timeInStr = snapshot.child("time_in").getValue(String.class);
                    String dateInStr = snapshot.child("date_in").getValue(String.class);

                    if (timeInStr == null || dateInStr == null) {
                        Toast.makeText(Clock.this, "Invalid clock-in record. Cannot calculate worked hours.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        SimpleDateFormat dateTimeFormat = new SimpleDateFormat("M/d/yyyy HH:mm", Locale.getDefault());
                        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        SimpleDateFormat dateFormat = new SimpleDateFormat("M/d/yyyy", Locale.getDefault());

                        Date timeIn = dateTimeFormat.parse(dateInStr + " " + timeInStr);
                        if (timeIn == null) {
                            Toast.makeText(Clock.this, "Invalid clock-in time format.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        long clockInMillis = timeIn.getTime();
                        long workedMillis = secureTime - clockInMillis;

                        double workedHours = Math.round((workedMillis / (1000.0 * 60 * 60)) * 100) / 100.0;

                        if (workedHours < 0) {
                            Toast.makeText(Clock.this, "Invalid worked hours calculation.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String timeOut = timeFormat.format(new Date(secureTime));
                        String dateOut = dateFormat.format(new Date(secureTime));

                        Map<String, Object> updateData = new HashMap<>();
                        updateData.put("time_out", timeOut);
                        updateData.put("date_out", dateOut);
                        updateData.put("total_hours", workedHours);
                        updateData.put("isClockedIn", false);
                        updateData.put("clock_out_ts", secureTime);
                        updateData.put("note_locked", false);
                        updateData.put("Status", "None");
                        updateData.put("Note", "None");

                        boolean earlyOutDetected = false;
                        long scheduledEndMillis = -1L;
                        int earlyThresholdMinutes = 5;

                        try {
                            if (userSchedule != null && userSchedule.contains("-")) {
                                String[] parts = userSchedule.split("[-–—]");
                                if (parts.length >= 2) {
                                    String scheduledEndStr = parts[1].trim();
                                    Date parsedEndTime = null;
                                    try {
                                        parsedEndTime = timeFormat.parse(scheduledEndStr);
                                    } catch (Exception ignored) {
                                    }
                                    if (parsedEndTime == null) {
                                        try {
                                            parsedEndTime = new SimpleDateFormat("h:mm a", Locale.getDefault()).parse(scheduledEndStr);
                                        } catch (Exception ignored) {
                                        }
                                    }
                                    if (parsedEndTime != null) {
                                        Calendar endCal = Calendar.getInstance();
                                        endCal.setTimeInMillis(secureTime);
                                        Calendar parsedCal = Calendar.getInstance();
                                        parsedCal.setTime(parsedEndTime);
                                        endCal.set(Calendar.HOUR_OF_DAY, parsedCal.get(Calendar.HOUR_OF_DAY));
                                        endCal.set(Calendar.MINUTE, parsedCal.get(Calendar.MINUTE));
                                        endCal.set(Calendar.SECOND, 0);

                                        if (endCal.getTimeInMillis() < clockInMillis) {
                                            endCal.add(Calendar.DATE, 1);
                                        }

                                        scheduledEndMillis = endCal.getTimeInMillis();
                                        long diffMinutes = (scheduledEndMillis - secureTime) / (60 * 1000);

                                        if (diffMinutes > earlyThresholdMinutes) {
                                            earlyOutDetected = true;
                                        }
                                    }
                                }
                            }
                        } catch (Exception e) {
                            Log.w("Clock", "Failed to compute scheduled end time for early-out detection: " + e.getMessage());
                        }

                        if (earlyOutDetected) {
                            long minutesEarly = (scheduledEndMillis - secureTime) / (60 * 1000);
                            long hours = minutesEarly / 60;
                            long mins = minutesEarly % 60;
                            String timeReadable;
                            if (hours > 0) {
                                timeReadable = hours + " hours and " + mins + " minutes";
                            } else {
                                timeReadable = mins + " minutes";
                            }
                            String message = "You are attempting to clock out " + timeReadable + " before your scheduled end time. " +
                                    "Would you like to tag this as an Early Out?";

                            new AlertDialog.Builder(Clock.this)
                                    .setTitle("Early Out Detected")
                                    .setMessage(message)
                                    .setPositiveButton("Tag Early Out", (dialog, which) -> {
                                        updateData.put("Status", "Early Out");
                                        updateData.put("Note", "Early Out");

                                        attendanceRef.child(activeRecordKey).updateChildren(updateData).addOnCompleteListener(task -> {
                                            if (task.isSuccessful()) {
                                                isClockedIn = false;
                                                SharedPreferences.Editor editor = sharedPreferences.edit();
                                                editor.remove("lastClockInRecordKey");
                                                editor.apply();
                                                updateUI();
                                                updateClockStatus(false);
                                                Toast.makeText(Clock.this, "Clock-Out Successful (Tagged Early Out)", Toast.LENGTH_SHORT).show();
                                            } else {
                                                Log.e("Clock", "Error recording Clock Out: " + Objects.requireNonNull(task.getException()).getMessage());
                                                Toast.makeText(Clock.this, "Error recording Clock Out", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    })
                                    .setNeutralButton("Proceed Without Tag", (dialog, which) -> {

                                        attendanceRef.child(activeRecordKey).updateChildren(updateData).addOnCompleteListener(task -> {
                                            if (task.isSuccessful()) {
                                                isClockedIn = false;
                                                SharedPreferences.Editor editor = sharedPreferences.edit();
                                                editor.remove("lastClockInRecordKey");
                                                editor.apply();
                                                updateUI();
                                                updateClockStatus(false);
                                                Toast.makeText(Clock.this, "Clock-Out Successful", Toast.LENGTH_SHORT).show();
                                            } else {
                                                Log.e("Clock", "Error recording Clock Out: " + Objects.requireNonNull(task.getException()).getMessage());
                                                Toast.makeText(Clock.this, "Error recording Clock Out", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    })
                                    .setNegativeButton("Cancel", (dialog, which) -> dialog.cancel())
                                    .show();
                        } else {

                            attendanceRef.child(activeRecordKey).updateChildren(updateData).addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    isClockedIn = false;
                                    SharedPreferences.Editor editor = sharedPreferences.edit();
                                    editor.remove("lastClockInRecordKey");
                                    editor.apply();
                                    updateUI();
                                    updateClockStatus(false);
                                    Toast.makeText(Clock.this, "Clock-Out Successful", Toast.LENGTH_SHORT).show();
                                } else {
                                    Log.e("Clock", "Error recording Clock Out: " + Objects.requireNonNull(task.getException()).getMessage());
                                    Toast.makeText(Clock.this, "Error recording Clock Out", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }

                    } catch (ParseException e) {
                        Log.e("Clock", "Error parsing time: " + e.getMessage());
                        Toast.makeText(Clock.this, "Error parsing times.", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(Clock.this, "Attendance record not found.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Clock", "Error fetching attendance record for clock-out: " + error.getMessage());
                Toast.makeText(Clock.this, "Error fetching record", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateClockStatus(boolean status) {
        userRef.child("isClockedIn").setValue(status);
    }

    private void updateUI() {
        if (isClockedIn) {
            statusText.setText("Clocked-In at " + lastClockInTime);
            statusText.setTextColor(getResources().getColor(R.color.blue1));
            actionButton.setText("Clock Out");
            actionButton.setBackgroundColor(Color.RED);
            actionButton.setTextColor(Color.WHITE);
        } else {
            statusText.setText("Current Status: Clocked-Out");
            statusText.setTextColor(Color.RED);
            actionButton.setText("Clock In");
            actionButton.setBackgroundColor(Color.GREEN);
            actionButton.setTextColor(Color.WHITE);
        }
    }

    private void fetchUserScheduleAndDaysOff() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String schedule = snapshot.child("Schedule").getValue(String.class);
                    String daysOff = snapshot.child("Days_Off").getValue(String.class);
                    String employeeId = null;
                    if (snapshot.child("EmployeeId").exists()) {
                        employeeId = snapshot.child("EmployeeId").getValue(String.class);
                    }
                    if (employeeId == null) {
                        try {
                            if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
                                employeeId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
                            }
                        } catch (Exception e) {
                            Log.w("Clock", "FirebaseAuth unavailable when trying to get employeeId: " + e.getMessage());
                        }
                    }
                    if (schedule != null && daysOff != null) {
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString("Schedule", schedule);
                        editor.putString("Days_Off", daysOff);
                        editor.apply();
                        userSchedule = schedule;
                        Log.d("Clock", "Fetched Schedule: " + schedule);
                        Log.d("Clock", "Fetched Days Off: " + daysOff);
                        try {
                            if (employeeId != null && !employeeId.isEmpty()) {
                                ReminderScheduler.cancelExistingReminders(Clock.this, employeeId);
                                ReminderScheduler.scheduleReminders(Clock.this, schedule, daysOff, employeeId);
                                Log.d("Clock", "Cancelled previous reminders and scheduled new reminders for employee: " + employeeId);
                            } else {
                                Log.w("Clock", "employeeId is null/empty; skipping reminder scheduling.");
                            }
                        } catch (Exception e) {
                            Log.e("Clock", "Error while scheduling reminders: " + e.getMessage(), e);
                        }

                    } else {
                        Log.e("Clock", "Error: Schedule or Days Off not found in database.");
                        Toast.makeText(Clock.this, "Error: Schedule or Days Off not found", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e("Clock", "Error: User data not found in database.");
                    Toast.makeText(Clock.this, "Error: User data not found", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Clock", "Error fetching user schedule and days off: " + error.getMessage());
                Toast.makeText(Clock.this, "Error fetching user schedule and days off", Toast.LENGTH_SHORT).show();
            }
        });
    }

    interface TimeCallback {
        void onTimeFetched(long secureTime);
    }
}