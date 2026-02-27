package com.example.primer3.startups;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.RecordsAdapter;
import com.example.primer3.agent.OnBoard;
import com.example.primer3.agent.ProfileActivity;
import com.example.primer3.agent.Requests;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.example.primer3.AttendanceRecord;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Attendance extends BaseActivity {
    private static final String TAG = "Attendance";
    private static final String DATE_FORMAT = "M/d/yyyy";
    private static final long SIX_HOURS_MS = 6L * 60L * 60L * 1000L;
    private String employeeId;
    private Spinner firstSpinner, secondSpinner;
    private ProgressBar progressBar;
    private TextView totalHoursTextView;
    private ObjectAnimator progressAnimator;
    private RecordsAdapter adapter;
    private List<AttendanceRecord> recordsList;
    private Map<String, String> recordKeyMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        RecyclerView rv    = findViewById(R.id.recordsRecyclerView);
        firstSpinner       = findViewById(R.id.firstSpinner);
        secondSpinner      = findViewById(R.id.secondSpinner);
        TextView back      = findViewById(R.id.back);
        Button filterBtn   = findViewById(R.id.filterButton);
        totalHoursTextView = findViewById(R.id.totalHoursTextView);
        progressBar        = findViewById(R.id.progressBar);

        ViewGroup.LayoutParams lp = firstSpinner.getLayoutParams();
        secondSpinner.setLayoutParams(lp);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        employeeId = prefs.getString("Employee_ID_Number", "");

        if (employeeId.isEmpty()) {
            Toast.makeText(this, "Error: Employee ID not found.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        recordsList = new ArrayList<>();
        adapter     = new RecordsAdapter(recordsList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        List<String> dateOptions = buildDateOptions();
        ArrayAdapter<String> startAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                dateOptions
        );

        ArrayAdapter<String> endAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                dateOptions
        );

        firstSpinner.setAdapter(startAdapter);
        secondSpinner.setAdapter(endAdapter);
        Calendar cal = Calendar.getInstance();

        String defaultStart = formatDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                1
        );
        String defaultEnd = formatDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        );

        int startPos = startAdapter.getPosition(defaultStart);
        if (startPos >= 0) firstSpinner.setSelection(startPos);
        int endPos = endAdapter.getPosition(defaultEnd);
        if (endPos >= 0) secondSpinner.setSelection(endPos);

        fetchRecords(defaultStart, defaultEnd);
        String src = getIntent().getStringExtra("SOURCE_ACTIVITY");

        BottomNavigationView nav = findViewById(R.id.bottom_navigation);
        if ("Clock".equals(src)) {
            nav.setVisibility(View.GONE);
            back.setOnClickListener(v -> {
                startActivity(new Intent(this, Clock.class));
                finish();
            });
        } else {
            nav.setVisibility(View.VISIBLE);
            setupBottomNavigation();
            back.setOnClickListener(v -> {
                Intent intent = "ProfileActivity".equals(src)
                        ? new Intent(this, ProfileActivity.class)
                        : new Intent(this, OnBoard.class);
                nav.setSelectedItemId(
                        "ProfileActivity".equals(src)
                                ? R.id.navigation_profile
                                : R.id.navigation_home
                );
                startActivity(intent);
                finish();
            });
        }

        filterBtn.setOnClickListener(v -> {
            String start = firstSpinner.getSelectedItem().toString();
            String end   = secondSpinner.getSelectedItem().toString();
            if (isValidRange(start, end)) {
                fetchRecords(start, end);
            } else {
                Toast.makeText(this,
                        "Invalid date range: start cannot be after end.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
        adapter.setOnItemClickListener(this::checkLockAndOpen);
        recordKeyMap = new HashMap<>();
    }
    private interface ServerTimeCallback { void onTime(long serverMillis); }
    private void getServerTimeMillis(ServerTimeCallback cb) {
        DatabaseReference offsetRef = FirebaseDatabase.getInstance().getReference(".info/serverTimeOffset");
        offsetRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                Object val = snapshot.getValue();
                long offset = 0L;
                if (val instanceof Long) offset = (Long) val;
                else if (val instanceof Double) offset = ((Double) val).longValue();
                long now = System.currentTimeMillis() + offset;
                cb.onTime(now);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "Failed to read serverTimeOffset, using device time", error.toException());
                cb.onTime(System.currentTimeMillis());
            }
        });
    }

    private void checkLockAndOpen(int position) {
        AttendanceRecord record = recordsList.get(position);
        String recordKey = getFirebaseKeyForRecord(record);
        if (recordKey == null) {
            Toast.makeText(this, "Failed to get record key", Toast.LENGTH_SHORT).show();
            return;
        }
        DatabaseReference attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance").child(recordKey);
        getServerTimeMillis(serverNow -> attendanceRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                Long clockOutTs = snap.child("clock_out_ts").getValue(Long.class);
                Boolean noteLockedFlag = snap.child("note_locked").getValue(Boolean.class);
                String existingNote = snap.child("Note").getValue(String.class);
                boolean isLocked = false;
                if (clockOutTs != null) {
                    if (serverNow - clockOutTs >= SIX_HOURS_MS) isLocked = true;
                }
                if (noteLockedFlag != null && noteLockedFlag) isLocked = true;
                record.setClockOutTs(clockOutTs != null ? clockOutTs : 0L);
                record.setNoteLocked(isLocked);
                if (isLocked) {
                    runOnUiThread(() -> showLockedNoteDialog(existingNote != null ? existingNote : "None"));
                } else {
                    runOnUiThread(() -> showAddNoteConfirmationDialog(position));
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error checking lock", error.toException());
                runOnUiThread(() -> Toast.makeText(Attendance.this, "Error checking record lock", Toast.LENGTH_SHORT).show());
            }
        }));
    }

    private void showAddNoteConfirmationDialog(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Add Note")
                .setMessage("Do you want to add a note to this record?")
                .setPositiveButton("Yes", (dialog, which) -> showAddNoteDialog(position))
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showAddNoteDialog(int position) {
        AttendanceRecord record = recordsList.get(position);
        String recordKey = getFirebaseKeyForRecord(record);
        if (recordKey == null) {
            Toast.makeText(this, "Failed to get record key", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Note");
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(record.getNote() != null ? record.getNote() : "");
        builder.setView(input);
        builder.setPositiveButton("Save", (dialog, which) -> {
            String note = input.getText().toString();
            attemptSaveNoteWithLockCheck(recordKey, note, position);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
    private void attemptSaveNoteWithLockCheck(String recordKey, String note, int position) {
        DatabaseReference attendanceRef = FirebaseDatabase.getInstance().getReference("Attendance").child(recordKey);
        getServerTimeMillis(serverNow -> attendanceRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                Long clockOutTs = snap.child("clock_out_ts").getValue(Long.class);
                Boolean noteLockedFlag = snap.child("note_locked").getValue(Boolean.class);
                boolean isLocked = false;
                if (clockOutTs != null) {
                    if (serverNow - clockOutTs >= SIX_HOURS_MS) isLocked = true;
                }
                if (noteLockedFlag != null && noteLockedFlag) isLocked = true;
                if (isLocked) {
                    runOnUiThread(() -> showLockedNoteDialog(snap.child("Note").getValue(String.class)));
                    return;
                }
                Map<String, Object> noteUpdate = new HashMap<>();
                noteUpdate.put("Note", note.isEmpty() ? "None" : note);
                noteUpdate.put("note_last_edited_ts", serverNow);
                noteUpdate.put("note_locked", false);
                attendanceRef.updateChildren(noteUpdate).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        AttendanceRecord r = recordsList.get(position);
                        r.setNote(note.isEmpty() ? "None" : note);
                        r.setNoteLocked(false);
                        runOnUiThread(() -> {
                            adapter.notifyItemChanged(position);
                            Toast.makeText(Attendance.this, "Note saved successfully", Toast.LENGTH_SHORT).show();
                        });
                    } else {
                        Log.e(TAG, "Error saving note", task.getException());
                        runOnUiThread(() -> Toast.makeText(Attendance.this, "Failed to save note", Toast.LENGTH_SHORT).show());
                    }
                });
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching attendance record for save", error.toException());
                runOnUiThread(() -> Toast.makeText(Attendance.this, "Error fetching record", Toast.LENGTH_SHORT).show());
            }
        }));
    }

    private void showLockedNoteDialog(Object existingNoteObj) {
        String existingNote = existingNoteObj != null ? existingNoteObj.toString() : "None";
        new AlertDialog.Builder(this)
                .setTitle("Note Locked")
                .setMessage("This note is locked and cannot be edited (locked after 6 hours from clock-out).\n\nNote: " + existingNote)
                .setPositiveButton("OK", (d, w) -> d.dismiss())
                .show();
    }

    private List<String> buildDateOptions() {
        List<String> dates = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        int curYear = cal.get(Calendar.YEAR);
        for (int y = curYear; y >= curYear - 1; y--) {
            for (int m = 11; m >= 0; m--) {
                cal.set(y, m, 1);
                int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
                for (int d = 1; d <= maxDay; d++) {
                    dates.add(new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                            .format(cal.getTime()));
                }
            }
        }
        return dates;
    }

    private void setupBottomNavigation() {
        BottomNavigationView nav = findViewById(R.id.bottom_navigation);
        nav.setSelectedItemId(R.id.navigation_attendance);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_home) {
                startActivity(new Intent(Attendance.this, OnBoard.class));
                return true;
            } else if (id == R.id.navigation_profile) {
                startActivity(new Intent(Attendance.this, ProfileActivity.class));
                return true;
            } else if (id == R.id.navigation_requests) {
                startActivity(new Intent(Attendance.this, Requests.class));
                return true;
            }
            return false;
        });
    }

    private void fetchRecords(String startDate, String endDate) {
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        progressBar.setMax(100);
        progressAnimator = ObjectAnimator.ofInt(progressBar, "progress", 0, 90);
        progressAnimator.setDuration(3000);
        progressAnimator.setInterpolator(new DecelerateInterpolator());
        progressAnimator.start();
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Attendance");
        ref.orderByChild("Employee_ID_Number").equalTo(employeeId).addListenerForSingleValueEvent(new ValueEventListener() {
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                recordsList.clear();
                recordKeyMap.clear();
                double sum = 0;
                for (DataSnapshot rec : snap.getChildren()) {
                    String recordType = rec.child("recordType").getValue(String.class);
                    if ("newType".equals(recordType)) {
                        continue;
                    }
                    String dateIn = rec.child("date_in").getValue(String.class);
                    String timeIn = rec.child("time_in").getValue(String.class);
                    String dateOut = rec.child("date_out").getValue(String.class);
                    String timeOut = rec.child("time_out").getValue(String.class);
                    Double hrs = rec.child("total_hours").getValue(Double.class);
                    String note = rec.child("Note").getValue(String.class);
                    Long clockOutTs = rec.child("clock_out_ts").getValue(Long.class);
                    Boolean noteLockedFlag = rec.child("note_locked").getValue(Boolean.class);
                    boolean isLocked = (noteLockedFlag != null && noteLockedFlag);
                    if (dateIn != null && isWithin(dateIn, startDate, endDate)) {
                        String hrStr = (hrs == null) ? "0" : (hrs == Math.floor(hrs)) ? String.format(Locale.getDefault(), "%.0f", hrs) : String.format(Locale.getDefault(), "%.1f", hrs);
                        AttendanceRecord record = new AttendanceRecord(dateIn, timeIn, dateOut, timeOut, hrStr, note != null ? note : "None");
                        record.setClockOutTs(clockOutTs != null ? clockOutTs : 0L);
                        record.setNoteLocked(isLocked);
                        recordsList.add(record);
                        recordKeyMap.put(dateIn + timeIn, rec.getKey());
                        if (hrs != null) sum += hrs;
                    }
                }
                adapter.notifyDataSetChanged();
                if (progressAnimator.isRunning()) progressAnimator.cancel();
                ObjectAnimator endAnim = ObjectAnimator.ofInt(progressBar, "progress", progressBar.getProgress(), 100);
                endAnim.setDuration(500);
                endAnim.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator a) {
                        progressBar.setVisibility(View.GONE);
                    }
                });
                endAnim.start();
                String totalStr = (sum == Math.floor(sum)) ? String.format(Locale.getDefault(), "%.0f", sum) : String.format(Locale.getDefault(), "%.1f", sum);
                totalHoursTextView.setText("Total Hours: " + totalStr);
                if (recordsList.isEmpty()) {
                    Toast.makeText(Attendance.this, "No records found in that range.", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError err) {
                progressBar.setVisibility(View.GONE);
                showErrorDialog(err.getMessage());
                Log.e(TAG, "Fetch cancelled", err.toException());
            }
        });
    }

    private String getFirebaseKeyForRecord(AttendanceRecord record) {
        return recordKeyMap.get(record.getDateIn() + record.getTimeIn());
    }

    private boolean isWithin(String date, String start, String end) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
            Date d = sdf.parse(date), s = sdf.parse(start), e = sdf.parse(end);
            return d != null && !d.before(s) && !d.after(e);
        } catch (ParseException ex) {
            Log.e(TAG, "Date parse error", ex);
            return false;
        }
    }

    private boolean isValidRange(String start, String end) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
            Date s = sdf.parse(start), e = sdf.parse(end);
            return s != null && !s.after(e);
        } catch (ParseException ex) {
            Log.e(TAG, "Date range parse error", ex);
            return false;
        }
    }

    private String formatDate(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.set(y, m, d);
        return new SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
                .format(c.getTime());
    }

    private void showErrorDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Database Error")
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
    }
}