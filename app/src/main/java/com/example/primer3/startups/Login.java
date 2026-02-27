package com.example.primer3.startups;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.agent.OnBoard;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;

public class Login extends BaseActivity {
    private EditText emailEditText, passwordEditText;
    private ProgressBar progressBar;
    private Switch rememberMeSwitch;
    private TextView errorMessageTextView;
    private ImageView showPasswordIcon;
    private Button retryButton;
    private SharedPreferences sharedPreferences;
    private boolean isPasswordVisible = false;
    private DatabaseReference databaseReference;
    private String deviceID;
    private AlertDialog loadingDialog;
    private final boolean featureEnabled = false;
    private static final String KEYSTORE_ALIAS_PREFIX = "user_key_";
    private static final String CHALLENGE = "sample_challenge";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        setupWindowAttributes();
        initializeViews();
        loadSavedData();
        setupClickListeners();
    }
    private void setupWindowAttributes() {
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }
    private void initializeViews() {
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        Button loginButton = findViewById(R.id.loginButton);
        progressBar = findViewById(R.id.progressBar);
        rememberMeSwitch = findViewById(R.id.rememberMeSwitch);
        errorMessageTextView = findViewById(R.id.errorMessageTextView);
        showPasswordIcon = findViewById(R.id.showPasswordIcon);
        retryButton = findViewById(R.id.retryButton);
        databaseReference = FirebaseDatabase.getInstance().getReference("Users");
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        deviceID = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
    }
    private void setupClickListeners() {
        showPasswordIcon.setOnClickListener(v -> togglePasswordVisibility());
        findViewById(R.id.loginButton).setOnClickListener(v -> authenticateUser());
        retryButton.setOnClickListener(v -> authenticateUser());
    }
    private void authenticateUser() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        errorMessageTextView.setText("");
        if (!isValidEmail(email)) {
            errorMessageTextView.setText("Invalid email address.");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            errorMessageTextView.setText("Please enter your password.");
            return;
        }
        if (!isNetworkAvailable()) {
            errorMessageTextView.setText("No internet connection.");
            retryButton.setVisibility(View.VISIBLE);
            return;
        }
        retryButton.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        Button loginButton = findViewById(R.id.loginButton);
        loginButton.setText("Logging In...");
        loginButton.setEnabled(false);
        animateProgress(0);
        databaseReference.orderByChild("Primer_Email").equalTo(email)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        animateProgress(100);
                        if (dataSnapshot.exists()) {
                            for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                String storedPassword = snapshot.child("Password").getValue(String.class);
                                String registeredDeviceID = snapshot.child("Device_ID").getValue(String.class);
                                String storedPublicKey = snapshot.child("PublicKey").getValue(String.class);
                                if (storedPassword != null && storedPassword.equals(password)) {
                                    if (featureEnabled) {
                                        if (registeredDeviceID == null) {
                                            promptDeviceRegistration(snapshot.getKey(), email, password);
                                        } else if (registeredDeviceID.equals(deviceID)) {
                                            if (storedPublicKey == null) {
                                                promptPublicKeyRegistration(snapshot.getKey(), email, password);
                                            } else {
                                                authenticateWithPublicKey(email, snapshot.getKey(), storedPublicKey);
                                            }
                                        } else {
                                            errorMessageTextView.setText("This account is already registered on another device.");
                                            finishLoading();
                                        }
                                    } else {
                                        loginSuccess(email, snapshot.child("Employee_ID_Number").getValue(String.class));
                                    }
                                    return;
                                }
                            }
                            errorMessageTextView.setText("Incorrect password. Please try again.");
                        } else {
                            errorMessageTextView.setText("Account does not exist. Please check your email.");
                        }
                        finishLoading();
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        errorMessageTextView.setText("Login failed. Please try again.");
                        finishLoading();
                    }
                });
    }
    private void promptDeviceRegistration(String userID, String email, String password) {
        new AlertDialog.Builder(this)
                .setTitle("Device Registration")
                .setMessage("NEW DEVICE DETECTED: Your device will be automatically registered to your account. Click YES to proceed.")
                .setPositiveButton("Yes", (dialog, which) -> registerDevice(userID, email, password))
                .setNegativeButton("No", (dialog, which) -> {
                    errorMessageTextView.setText("Device registration canceled.");
                    finishLoading();
                })
                .setCancelable(false)
                .show();
    }
    private void registerDevice(String userID, String email, String password) {
        showLoadingDialog();
        Map<String, Object> updates = new HashMap<>();
        updates.put("Device_ID", deviceID);
        databaseReference.child(userID).updateChildren(updates)
                .addOnSuccessListener(aVoid -> new Handler().postDelayed(() -> {
                    hideLoadingDialog();
                    showSuccessDialog("Device registered successfully!");
                    new Handler().postDelayed(() ->
                            promptPublicKeyRegistration(userID, email, password), 2000);
                }, 3600))
                .addOnFailureListener(e -> {
                    hideLoadingDialog();
                    errorMessageTextView.setText("Device registration failed. Please check your internet connection and try again.");
                    errorMessageTextView.setTextColor(Color.RED);
                    finishLoading();
                });
    }
    private void promptPublicKeyRegistration(String userID, String email, String password) {
        new AlertDialog.Builder(this)
                .setTitle("Public Key Registration")
                .setMessage("A secure private key pair will be automatically generated for your account. Click REGISTER to proceed.")
                .setPositiveButton("Register", (dialog, which) -> registerPublicKey(userID, email, password))
                .setNegativeButton("Cancel", (dialog, which) -> {
                    errorMessageTextView.setText("Public key registration canceled.");
                    finishLoading();
                })
                .setCancelable(false)
                .show();
    }
    private void registerPublicKey(String userID, String email, String password) {
        showLoadingDialog();
        try {
            String alias = KEYSTORE_ALIAS_PREFIX + userID;
            KeyPair keyPair = generateKeyPair(alias);
            String publicKeyString = Base64.encodeToString(keyPair.getPublic().getEncoded(), Base64.DEFAULT);
            Map<String, Object> updates = new HashMap<>();
            updates.put("PublicKey", publicKeyString);
            databaseReference.child(userID).updateChildren(updates)
                    .addOnSuccessListener(aVoid -> new Handler().postDelayed(() -> {
                        hideLoadingDialog();
                        showSuccessDialog("Public key registration successful!");
                        errorMessageTextView.setText("");
                        new Handler().postDelayed(() -> loginSuccess(email, userID), 2000);
                    }, 3600))
                    .addOnFailureListener(e -> {
                        hideLoadingDialog();
                        errorMessageTextView.setText("Public key registration failed. Please try again.");
                        errorMessageTextView.setTextColor(Color.RED);
                        finishLoading();
                    });
        } catch (Exception e) {
            hideLoadingDialog();
            errorMessageTextView.setText("Error generating key pair: " + e.getMessage());
            errorMessageTextView.setTextColor(Color.RED);
            finishLoading();
        }
    }

    private void authenticateWithPublicKey(String email, String userID, String storedPublicKeyString) {
        try {
            String alias = KEYSTORE_ALIAS_PREFIX + userID;
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);
            if (privateKey == null) {
                errorMessageTextView.setText("Private key not found. Please register again.");
                finishLoading();
                return;
            }
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(CHALLENGE.getBytes());
            byte[] signedChallenge = signature.sign();
            byte[] publicKeyBytes = Base64.decode(storedPublicKeyString, Base64.DEFAULT);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(publicKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey publicKey = keyFactory.generatePublic(spec);
            signature.initVerify(publicKey);
            signature.update(CHALLENGE.getBytes());
            boolean isVerified = signature.verify(signedChallenge);
            if (isVerified) {
                errorMessageTextView.setTextColor(getResources().getColor(R.color.green));
                errorMessageTextView.setText("User Authenticated.");
                loginSuccess(email, userID);
            } else {
                errorMessageTextView.setText("Public key authentication failed.");
                fallbackAuthentication(email, userID);
            }
        } catch (Exception e) {
            errorMessageTextView.setText("Authentication error: " + e.getMessage());
            fallbackAuthentication(email, userID);
        } finally {
            finishLoading();
        }
    }
    private void fallbackAuthentication(String email, String userID) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Fallback Authentication");
        builder.setMessage("An unexpected error occurred during secure authentication. Please enter your password to proceed.");
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setTransformationMethod(new PasswordTransformationMethod());
        builder.setView(input);
        builder.setPositiveButton("Submit", (dialog, which) -> {
            String fallbackPassword = input.getText().toString().trim();
            if (fallbackPassword.equals(passwordEditText.getText().toString().trim())) {
                Toast.makeText(Login.this, "Fallback authentication successful.", Toast.LENGTH_SHORT).show();
                loginSuccess(email, userID);
            } else {
                errorMessageTextView.setText("Fallback authentication failed. Incorrect password.");
            }
            finishLoading();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            dialog.cancel();
            errorMessageTextView.setText("Fallback authentication canceled.");
            finishLoading();
        });
        builder.setCancelable(false);
        builder.show();
    }
    private KeyPair generateKeyPair(String alias) throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA", "AndroidKeyStore");
        keyPairGenerator.initialize(
                new android.security.keystore.KeyGenParameterSpec.Builder(
                        alias,
                        android.security.keystore.KeyProperties.PURPOSE_SIGN | android.security.keystore.KeyProperties.PURPOSE_VERIFY)
                        .setAlgorithmParameterSpec(new java.security.spec.RSAKeyGenParameterSpec(2048, java.math.BigInteger.valueOf(65537)))
                        .setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256, android.security.keystore.KeyProperties.DIGEST_SHA512)
                        .setSignaturePaddings(android.security.keystore.KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                        .build());
        return keyPairGenerator.generateKeyPair();
    }
    private void loginSuccess(String email, String employeeId) {
        saveUserDetails(email, employeeId);
        navigateToDashboard();
    }
    private void loadSavedData() {
        if (sharedPreferences.getBoolean("rememberMe", false)) {
            emailEditText.setText(sharedPreferences.getString("email", ""));
            passwordEditText.setText(sharedPreferences.getString("password", ""));
            rememberMeSwitch.setChecked(true);
        }
    }
    private void saveUserDetails(String email, String employeeId) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("email", email);
        editor.putString("Employee_ID_Number", employeeId);
        editor.putBoolean("rememberMe", rememberMeSwitch.isChecked());
        if (rememberMeSwitch.isChecked()) {
            editor.putString("password", passwordEditText.getText().toString());
        } else {
            editor.remove("password");
        }
        editor.apply();
    }
    private void animateProgress(int targetProgress) {
        ValueAnimator animator = ValueAnimator.ofInt(progressBar.getProgress(), targetProgress);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> {
            int progress = (int) animation.getAnimatedValue();
            progressBar.setProgress(progress);
        });
        animator.start();
    }
    private void finishLoading() {
        animateProgress(100);
        new Handler().postDelayed(() -> {
            progressBar.setVisibility(View.GONE);
            Button loginButton = findViewById(R.id.loginButton);
            loginButton.setText("Login");
            loginButton.setEnabled(true);
        }, 500);
    }
    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            passwordEditText.setTransformationMethod(new PasswordTransformationMethod());
            showPasswordIcon.setImageResource(R.drawable.hide);
        } else {
            passwordEditText.setTransformationMethod(null);
            showPasswordIcon.setImageResource(R.drawable.show);
        }
        isPasswordVisible = !isPasswordVisible;
    }
    private boolean isValidEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
            return networkInfo != null && networkInfo.isConnected();
        }
        return false;
    }
    private void showLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        TextView tvMessage = view.findViewById(R.id.tvLoadingMessage);
        tvMessage.setText("Setting up... Please wait...");
        view.findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        view.findViewById(R.id.ivSuccess).setVisibility(View.GONE);
        setRoundedCorners(view);
        builder.setView(view);
        builder.setCancelable(false);
        loadingDialog = builder.create();
        loadingDialog.show();
    }
    private void hideLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }
    private void showSuccessDialog(String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        TextView tvMessage = view.findViewById(R.id.tvLoadingMessage);
        tvMessage.setText(message);
        tvMessage.setTextColor(getResources().getColor(R.color.green));
        view.findViewById(R.id.progressBar).setVisibility(View.GONE);
        view.findViewById(R.id.ivSuccess).setVisibility(View.VISIBLE);
        setRoundedCorners(view);
        builder.setView(view);
        builder.setCancelable(false);
        AlertDialog successDialog = builder.create();
        successDialog.show();
        new Handler().postDelayed(successDialog::dismiss, 3000);
    }
    private void setRoundedCorners(View view) {
        GradientDrawable shape = new GradientDrawable();
        float radius = 16 * getResources().getDisplayMetrics().density;
        shape.setCornerRadius(radius);
        shape.setColor(Color.WHITE);
        view.setBackground(shape);
    }
    private void navigateToDashboard() {
        Intent intent = new Intent(this, OnBoard.class);
        startActivity(intent);
        finish();
    }
}
