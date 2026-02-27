package com.example.primer3.agent;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.bumptech.glide.request.RequestOptions;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.startups.Attendance;
import com.example.primer3.startups.Login;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.HashMap;
import java.util.Map;
import android.content.Context;

public class ProfileActivity extends BaseActivity {
    private TextView addressText, blCreditText, birthDateText, contactNumberText, dateStartedText, daysOffText, departmentText, employeeIdText, fullNameText,
            personalEmailText, phoneNameText, positionText, primerEmailText, roleText, slConversionCreditsText, slCreditsText, scheduleText, statusText,
            teamText, tenureText, vlCreditsText, clockStatusText;
    private TextView pagibigNoText, philhealthNoText, tinNoText, sssText, healthCardText;
    private Button notesButton;
    private ImageView profileImageView;
    private TextView back;
    private DatabaseReference userRef;
    private static final int PICK_IMAGE_REQUEST = 1;
    private boolean isCurrentPasswordVisible = false;
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private EditText currentPasswordInput;
    private EditText newPasswordInput;
    private EditText confirmPasswordInput;
    private ImageView toggleCurrentPasswordVisibility;
    private ImageView toggleNewPasswordVisibility;
    private ImageView toggleConfirmPasswordVisibility;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        initializeViews();
        fetchUserData();
        setupBottomNavigation();

        profileImageView.setOnClickListener(v -> pickImage());
        Button logoutButton = findViewById(R.id.logoutButton);
        Button changeLeaveButton = findViewById(R.id.records);
        Button coverageButton = findViewById(R.id.coverageButton);
        Button changePass = findViewById(R.id.changePass);

        logoutButton.setOnClickListener(v -> logoutUser());
        changeLeaveButton.setOnClickListener(view -> startActivity(new Intent(ProfileActivity.this, ChangeLeaveActivity.class)));
        coverageButton.setOnClickListener(view -> startActivity(new Intent(ProfileActivity.this, Coverage.class)));

        changePass.setOnClickListener(v -> changePass());
        notesButton.setOnClickListener(v -> showNotesDialog());
        healthCardText.setFocusable(false);
        healthCardText.setFocusableInTouchMode(false);
        healthCardText.setClickable(false);

        Button btnViewCoverage = findViewById(R.id.btn_view_coverage);

        if (btnViewCoverage != null) {
            btnViewCoverage.setOnClickListener(view -> {
                Intent intent = new Intent(ProfileActivity.this, CoverageRecordsActivity.class);
                startActivity(intent);
            });
        }
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            uploadImageToFirebase(imageUri);
        }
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

    private void uploadImageToFirebase(Uri imageUri) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos);
            byte[] byteArray = baos.toByteArray();
            String encodedImage = Base64.encodeToString(byteArray, Base64.DEFAULT);
            userRef.child("Profile_Image").setValue(encodedImage);
            profileImageView.setImageBitmap(bitmap);
        } catch (IOException e) {
            e.printStackTrace();
            showError("Error uploading image.");
        }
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

    private void initializeViews() {
        addressText = findViewById(R.id.addressText);
        blCreditText = findViewById(R.id.blCreditText);
        birthDateText = findViewById(R.id.birthDateText);
        contactNumberText = findViewById(R.id.contactNumberText);
        dateStartedText = findViewById(R.id.dateStartedText);
        daysOffText = findViewById(R.id.daysOffText);
        departmentText = findViewById(R.id.departmentText);
        employeeIdText = findViewById(R.id.employeeIdText);
        fullNameText = findViewById(R.id.fullNameText);
        personalEmailText = findViewById(R.id.personalEmailText);
        phoneNameText = findViewById(R.id.phoneNameText);
        positionText = findViewById(R.id.positionText);
        primerEmailText = findViewById(R.id.primerEmailText);
        roleText = findViewById(R.id.roleText);
        slConversionCreditsText = findViewById(R.id.slConversionCreditsText);
        slCreditsText = findViewById(R.id.slCreditsText);
        scheduleText = findViewById(R.id.scheduleText);
        statusText = findViewById(R.id.statusText);
        teamText = findViewById(R.id.teamText);
        tenureText = findViewById(R.id.tenureText);
        vlCreditsText = findViewById(R.id.vlCreditsText);
        clockStatusText = findViewById(R.id.clockStatusText);
        profileImageView = findViewById(R.id.profileImageView);
        back = findViewById(R.id.back);
        pagibigNoText = findViewById(R.id.pagibigNo);
        philhealthNoText = findViewById(R.id.philhealthNo);
        tinNoText = findViewById(R.id.tinNo);
        sssText = findViewById(R.id.sss);
        healthCardText = findViewById(R.id.healthCard);
        notesButton = findViewById(R.id.notes);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String employeeId = sharedPreferences.getString("Employee_ID_Number", "");
        if (employeeId.isEmpty()) {
            showError("Error: Employee ID not found. Please log in again.");
            return;
        }
        userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
    }

    private void fetchUserData() {
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    showError("No profile data found.");
                    return;
                }
                setTextSafely(addressText, getValue(snapshot, "Address"));
                setTextSafely(blCreditText, getValue(snapshot, "BL_Credit"));
                setTextSafely(birthDateText, getValue(snapshot, "Birth_date"));
                setTextSafely(contactNumberText, getValue(snapshot, "Contact_Number"));
                setTextSafely(dateStartedText, getValue(snapshot, "Date_Started"));
                setTextSafely(daysOffText, getValue(snapshot, "Days_Off"));
                setTextSafely(departmentText, getValue(snapshot, "Department"));
                setTextSafely(employeeIdText, getValue(snapshot, "Employee_ID_Number"));
                setTextSafely(fullNameText, getValue(snapshot, "Full_Name"));
                setTextSafely(personalEmailText, getValue(snapshot, "Personal_Email"));
                setTextSafely(phoneNameText, getValue(snapshot, "Phone_Name"));
                setTextSafely(positionText, getValue(snapshot, "Position"));
                setTextSafely(primerEmailText, getValue(snapshot, "Primer_Email"));
                setTextSafely(roleText, getValue(snapshot, "Role"));
                setTextSafely(slConversionCreditsText, getValue(snapshot, "SL_Conversion_Credits"));
                setTextSafely(slCreditsText, getValue(snapshot, "SL_Credits"));
                setTextSafely(scheduleText, getValue(snapshot, "Schedule"));
                String status = getValue(snapshot, "Status");
                setTextSafely(statusText, status);
                setTextSafely(teamText, getValue(snapshot, "Team"));
                setTextSafely(tenureText, getValue(snapshot, "Tenure"));
                setTextSafely(vlCreditsText, getValue(snapshot, "VL_Credits"));
                boolean isClockedIn = Boolean.TRUE.equals(snapshot.child("isClockedIn").getValue(Boolean.class));
                updateClockIndicator(isClockedIn);
                String encodedImage = snapshot.child("Profile_Image").getValue(String.class);
                setProfileImage(encodedImage);

                String philHealthVal = getValue(snapshot, "PhilHealth");
                String sssVal = getValue(snapshot, "SSS");
                String tinVal = getValue(snapshot, "TIN");
                String pagIbigVal = getValue(snapshot, "Pag_Ibig");
                String healthCardVal = getValue(snapshot, "HealthCard");

                setTextSafely(philhealthNoText, philHealthVal.equals("N/A") ? "Click here to update" : philHealthVal);
                setTextSafely(sssText, sssVal.equals("N/A") ? "Click here to update" : sssVal);
                setTextSafely(tinNoText, tinVal.equals("N/A") ? "Click here to update" : tinVal);
                setTextSafely(pagibigNoText, pagIbigVal.equals("N/A") ? "Click here to update" : pagIbigVal);

                boolean needsUpdate = philHealthVal.equals("N/A") || sssVal.equals("N/A") || tinVal.equals("N/A") || pagIbigVal.equals("N/A") || healthCardVal.equals("N/A");
                if (needsUpdate) {
                    View.OnClickListener updateListener = v -> showGovIdUpdateDialog(snapshot);
                    philhealthNoText.setOnClickListener(updateListener);
                    sssText.setOnClickListener(updateListener);
                    tinNoText.setOnClickListener(updateListener);
                    pagibigNoText.setOnClickListener(updateListener);
                    healthCardText.setOnClickListener(updateListener);
                } else {
                    philhealthNoText.setOnClickListener(null);
                    sssText.setOnClickListener(null);
                    tinNoText.setOnClickListener(null);
                    pagibigNoText.setOnClickListener(null);
                    healthCardText.setOnClickListener(null);
                }

                Button coverageButton = findViewById(R.id.coverageButton);
                if ("Flextime".equals(status)) {
                    coverageButton.setVisibility(View.VISIBLE);
                } else {
                    coverageButton.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                showError("Error fetching data: " + error.getMessage());
            }
        });
    }

    @SuppressLint("SetTextI18n")
    private void updateClockIndicator(boolean isClockedIn) {
        if (clockStatusText != null) {
            if (isClockedIn) {
                clockStatusText.setText("Clocked-In");
                clockStatusText.setTextColor(getResources().getColor(R.color.green));
            } else {
                clockStatusText.setText("Clocked-Out");
                clockStatusText.setTextColor(getResources().getColor(R.color.red));
            }
        }
    }

    private void showError(String message) {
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
        intent.putExtra("SOURCE_ACTIVITY", "ProfileActivity");
        startActivity(intent);
    }

    private void logoutUser() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    Intent intent = new Intent(ProfileActivity.this, Login.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void changePass() {
        new AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setMessage("Are you sure you want to change your password?")
                .setPositiveButton("Yes", (dialog, which) -> showPasswordChangeDialog())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showPasswordChangeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Change Password");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);

        LinearLayout currentPasswordLayout = new LinearLayout(this);
        currentPasswordLayout.setOrientation(LinearLayout.HORIZONTAL);
        currentPasswordLayout.setGravity(Gravity.CENTER_VERTICAL);
        currentPasswordInput = new EditText(this);
        currentPasswordInput.setHint("Current Password");
        currentPasswordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.0f
        );

        currentPasswordInput.setLayoutParams(params);
        currentPasswordLayout.addView(currentPasswordInput);
        toggleCurrentPasswordVisibility = new ImageView(this);
        toggleCurrentPasswordVisibility.setImageResource(R.drawable.hide);
        toggleCurrentPasswordVisibility.setOnClickListener(v -> togglePasswordVisibility(currentPasswordInput));
        currentPasswordLayout.addView(toggleCurrentPasswordVisibility);
        layout.addView(currentPasswordLayout);

        LinearLayout newPasswordLayout = new LinearLayout(this);
        newPasswordLayout.setOrientation(LinearLayout.HORIZONTAL);
        newPasswordLayout.setGravity(Gravity.CENTER_VERTICAL);
        newPasswordInput = new EditText(this);
        newPasswordInput.setHint("New Password");
        newPasswordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        newPasswordInput.setLayoutParams(params);
        newPasswordLayout.addView(newPasswordInput);
        toggleNewPasswordVisibility = new ImageView(this);
        toggleNewPasswordVisibility.setImageResource(R.drawable.hide);
        toggleNewPasswordVisibility.setOnClickListener(v -> togglePasswordVisibility(newPasswordInput));
        newPasswordLayout.addView(toggleNewPasswordVisibility);
        layout.addView(newPasswordLayout);

        LinearLayout confirmPasswordLayout = new LinearLayout(this);
        confirmPasswordLayout.setOrientation(LinearLayout.HORIZONTAL);
        confirmPasswordLayout.setGravity(Gravity.CENTER_VERTICAL);
        confirmPasswordInput = new EditText(this);
        confirmPasswordInput.setHint("Confirm New Password");
        confirmPasswordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirmPasswordInput.setLayoutParams(params);
        confirmPasswordLayout.addView(confirmPasswordInput);
        toggleConfirmPasswordVisibility = new ImageView(this);
        toggleConfirmPasswordVisibility.setImageResource(R.drawable.hide);
        toggleConfirmPasswordVisibility.setOnClickListener(v -> togglePasswordVisibility(confirmPasswordInput));
        confirmPasswordLayout.addView(toggleConfirmPasswordVisibility);
        layout.addView(confirmPasswordLayout);
        builder.setView(layout);
        builder.setPositiveButton("Change", (dialog, which) -> {
            String currentPassword = currentPasswordInput.getText().toString();
            String newPassword = newPasswordInput.getText().toString();
            String confirmPassword = confirmPasswordInput.getText().toString();
            if (validatePasswords(currentPassword, newPassword, confirmPassword)) {
                updatePasswordInFirebase(currentPassword, newPassword);
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void togglePasswordVisibility(EditText editText) {
        if (editText == currentPasswordInput) {
            if (isCurrentPasswordVisible) {
                editText.setTransformationMethod(new PasswordTransformationMethod());
                toggleCurrentPasswordVisibility.setImageResource(R.drawable.hide);
            } else {
                editText.setTransformationMethod(null);
                toggleCurrentPasswordVisibility.setImageResource(R.drawable.show);
            }
            isCurrentPasswordVisible = !isCurrentPasswordVisible;
        } else if (editText == newPasswordInput) {
            if (isNewPasswordVisible) {
                editText.setTransformationMethod(new PasswordTransformationMethod());
                toggleNewPasswordVisibility.setImageResource(R.drawable.hide);
            } else {
                editText.setTransformationMethod(null);
                toggleNewPasswordVisibility.setImageResource(R.drawable.show);
            }
            isNewPasswordVisible = !isNewPasswordVisible;
        } else if (editText == confirmPasswordInput) {
            if (isConfirmPasswordVisible) {
                editText.setTransformationMethod(new PasswordTransformationMethod());
                toggleConfirmPasswordVisibility.setImageResource(R.drawable.hide);
            } else {
                editText.setTransformationMethod(null);
                toggleConfirmPasswordVisibility.setImageResource(R.drawable.show);
            }
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
        }
        editText.setSelection(editText.getText().length());
    }

    private boolean validatePasswords(String currentPassword, String newPassword, String confirmPassword) {
        if (TextUtils.isEmpty(currentPassword)) {
            showError("Current password is required.");
            return false;
        }
        if (newPassword.length() < 8 || newPassword.length() > 12) {
            showError("New password must be between 8 and 12 characters.");
            return false;
        }
        if (!newPassword.matches(".*[A-Z].*") || !newPassword.matches(".*[a-z].*") ||
                !newPassword.matches(".*[0-9].*") || !newPassword.matches(".*[!@#$%^&*_+=-].*")) {
            showError("New password must include at least one uppercase letter, one lowercase letter, one number, and one special character.");
            return false;
        }
        if (newPassword.contains(" ")) {
            showError("New password must not contain spaces.");
            return false;
        }
        if (!newPassword.equals(confirmPassword)) {
            showError("New password do not match.");
            return false;
        }
        return true;
    }

    private void updatePasswordInFirebase(String currentPassword, String newPassword) {
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String employeeId = sharedPreferences.getString("Employee_ID_Number", "");
        if (employeeId.isEmpty()) {
            showError("Error: Employee ID not found. Please log in again.");
            return;
        }
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(employeeId);
        userRef.child("Password").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String storedPassword = snapshot.getValue(String.class);
                if (storedPassword != null && storedPassword.equals(currentPassword)) {
                    userRef.child("Password").setValue(newPassword);
                    showError("Password changed successfully.");
                } else {
                    showError("Current password is incorrect.");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                showError("Error changing password: " + error.getMessage());
            }
        });
    }

    private void showGovIdUpdateDialog(DataSnapshot snapshot) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Government IDs");
        builder.setCancelable(false);

        Context context = this;
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);

        String philHealthVal = getValue(snapshot, "PhilHealth");
        String sssVal = getValue(snapshot, "SSS");
        String tinVal = getValue(snapshot, "TIN");
        String pagIbigVal = getValue(snapshot, "Pag_Ibig");

        EditText philhealthInput = new EditText(context);
        philhealthInput.setHint("PhilHealth Number");
        if (!philHealthVal.equals("N/A")) {
            philhealthInput.setText(philHealthVal);
            philhealthInput.setEnabled(false);
        }
        layout.addView(philhealthInput);

        EditText sssInput = new EditText(context);
        sssInput.setHint("SSS Number");
        if (!sssVal.equals("N/A")) {
            sssInput.setText(sssVal);
            sssInput.setEnabled(false);
        }
        layout.addView(sssInput);

        EditText tinInput = new EditText(context);
        tinInput.setHint("TIN Number");
        if (!tinVal.equals("N/A")) {
            tinInput.setText(tinVal);
            tinInput.setEnabled(false);
        }
        layout.addView(tinInput);

        EditText pagIbigInput = new EditText(context);
        pagIbigInput.setHint("Pag-Ibig Number");
        if (!pagIbigVal.equals("N/A")) {
            pagIbigInput.setText(pagIbigVal);
            pagIbigInput.setEnabled(false);
        }
        layout.addView(pagIbigInput);

        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String philHealth = philhealthInput.getText().toString().trim();
            String sss = sssInput.getText().toString().trim();
            String tin = tinInput.getText().toString().trim();
            String pagIbig = pagIbigInput.getText().toString().trim();

            if (philhealthInput.isEnabled() && philHealth.isEmpty()) {
                showError("PhilHealth Number is required.");
                return;
            }
            if (sssInput.isEnabled() && sss.isEmpty()) {
                showError("SSS Number is required.");
                return;
            }
            if (tinInput.isEnabled() && tin.isEmpty()) {
                showError("TIN Number is required.");
                return;
            }
            if (pagIbigInput.isEnabled() && pagIbig.isEmpty()) {
                showError("Pag-Ibig Number is required.");
                return;
            }

            showFinalConfirmationDialog(dialog, philHealth, sss, tin, pagIbig, philhealthInput.isEnabled(), sssInput.isEnabled(), tinInput.isEnabled(), pagIbigInput.isEnabled());
        });
    }
    private void showFinalConfirmationDialog(AlertDialog updateDialog,
                                             String philHealth, String sss, String tin, String pagIbig,
                                             boolean philHealthEnabled, boolean sssEnabled, boolean tinEnabled, boolean pagIbigEnabled) {

        new AlertDialog.Builder(this)
                .setTitle("Confirm Details")
                .setMessage("Are you sure you want to save these details?\nOnce saved, your Government ID numbers CANNOT be changed.")
                .setPositiveButton("Confirm", (dialog, which) -> {

                    Map<String, Object> updates = new HashMap<>();
                    if (philHealthEnabled) updates.put("PhilHealth", philHealth);
                    if (sssEnabled) updates.put("SSS", sss);
                    if (tinEnabled) updates.put("TIN", tin);
                    if (pagIbigEnabled) updates.put("Pag_Ibig", pagIbig);

                    if (!updates.isEmpty()) {
                        userRef.updateChildren(updates)
                                .addOnSuccessListener(aVoid -> {
                                    showError("Government IDs updated successfully.");
                                    updateDialog.dismiss();
                                })
                                .addOnFailureListener(e -> {
                                    showError("Failed to update: " + e.getMessage());
                                });
                    } else {
                        updateDialog.dismiss();
                    }
                })
                .setNegativeButton("Back", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    private void showNotesDialog() {
        userRef.child("Notes").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String currentNote = "";
                if (snapshot.exists()) {
                    currentNote = snapshot.getValue(String.class);
                }

                AlertDialog.Builder builder = new AlertDialog.Builder(ProfileActivity.this);
                builder.setTitle("My Notes");

                Context context = ProfileActivity.this;
                LinearLayout layout = new LinearLayout(context);
                layout.setOrientation(LinearLayout.VERTICAL);
                layout.setPadding(50, 40, 50, 40);

                EditText notesInput = new EditText(context);
                notesInput.setHint("Enter your notes here...");
                notesInput.setGravity(Gravity.TOP | Gravity.START);
                notesInput.setMinLines(6);
                if (currentNote != null && !currentNote.isEmpty()) {
                    notesInput.setText(currentNote);
                }

                layout.addView(notesInput);
                builder.setView(layout);

                builder.setPositiveButton("Save", (dialog, which) -> {
                    String newNote = notesInput.getText().toString().trim();
                    userRef.child("Notes").setValue(newNote)
                            .addOnSuccessListener(aVoid -> showError("Notes saved successfully."))
                            .addOnFailureListener(e -> showError("Failed to save notes: " + e.getMessage()));
                });
                builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
                builder.show();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                showError("Failed to load notes: " + error.getMessage());
            }
        });
    }

    private void setTextSafely(TextView textView, String value) {
        if (textView != null) {
            textView.setText(value);
        }
    }

    private String getValue(DataSnapshot snapshot, String key) {
        if (!snapshot.child(key).exists()) return "N/A";
        Object value = snapshot.child(key).getValue();
        if (value instanceof String) {
            String strValue = (String) value;
            return strValue.trim().isEmpty() ? "N/A" : strValue;
        } else if (value instanceof Long || value instanceof Double || value instanceof Integer) {
            return String.valueOf(value);
        } else {
            return "N/A";
        }
    }
}
