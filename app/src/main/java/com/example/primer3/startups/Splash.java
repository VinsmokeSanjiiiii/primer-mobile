package com.example.primer3.startups;

import android.animation.ValueAnimator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.example.primer3.BaseActivity;
import com.example.primer3.R;
import com.example.primer3.agent.OnBoard;
import com.google.firebase.auth.FirebaseAuth;

public class Splash extends BaseActivity {

    private ProgressBar progressBar;
    private TextView statusText, percentText;
    private Button retryButton;
    private int progressStatus = 0;
    private boolean isLoggedIn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        ImageView logoImage = findViewById(R.id.logoImage);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        percentText = findViewById(R.id.percentText);
        retryButton = findViewById(R.id.retryButton);
        fadeInAnimation(logoImage);
        fadeInAnimation(statusText);
        fadeInAnimation(progressBar);
        fadeInAnimation(percentText);
        retryButton.setVisibility(View.GONE);
        retryButton.setOnClickListener(v -> startLoading());
        isLoggedIn = isUserLoggedIn();
        startLoading();
    }
    private void startLoading() {
        progressStatus = 0;
        progressBar.setProgress(0);
        percentText.setText("0%");
        retryButton.setVisibility(View.GONE);
        statusText.setText("Checking connection...");
        ValueAnimator animator = ValueAnimator.ofInt(0, 100);
        animator.setDuration(isLoggedIn ? 3000 : 2500);
        animator.addUpdateListener(animation -> {
            progressStatus = (int) animation.getAnimatedValue();
            progressBar.setProgress(progressStatus);
            percentText.setText(progressStatus + "%");
            if (progressStatus >= 60) {
                if (checkInternet()) {
                    statusText.setText("Connected to the Internet. Please wait...");
                } else {
                    statusText.setText("No Internet Connection. Tap Retry.");
                    animator.cancel();
                    retryButton.setVisibility(View.VISIBLE);
                }
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (checkInternet()) {
                    if (isLoggedIn) {
                        startActivity(new Intent(Splash.this, OnBoard.class));
                    } else {
                        startActivity(new Intent(Splash.this, Login.class));
                    }
                    finish();
                } else {
                    statusText.setText("No Internet Connection. Tap Retry.");
                    retryButton.setVisibility(View.VISIBLE);
                }
            }
        });
        animator.start();
    }

    private boolean checkInternet() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm != null) {
            Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities nc = cm.getNetworkCapabilities(network);
            return nc != null && (
                    nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                            nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            );
        }
        return false;
    }

    private boolean isUserLoggedIn() {
        return FirebaseAuth.getInstance().getCurrentUser() != null;
    }

    private void fadeInAnimation(final View view) {
        Animation fadeIn = new AlphaAnimation(0, 1);
        fadeIn.setInterpolator(new DecelerateInterpolator());
        fadeIn.setDuration(3000);
        view.startAnimation(fadeIn);
        view.setAlpha(1f);
    }
}
