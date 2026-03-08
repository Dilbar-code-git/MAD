package com.expense.tracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.expense.tracker.R;
import com.expense.tracker.utils.FirebaseManager;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3000; // Increased to 3 seconds for better effect

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize Firebase in background
        FirebaseManager.initialize();

        // Load views for animation
        ImageView ivLogo = findViewById(R.id.ivLogo);
        TextView tvAppName = findViewById(R.id.tvAppName);
        TextView tvTagline = findViewById(R.id.tvTagline);

        // Load and start animation
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        ivLogo.startAnimation(fadeIn);
        tvAppName.startAnimation(fadeIn);
        tvTagline.startAnimation(fadeIn);

        // Navigate after delay
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                checkUserAndNavigate();
            }
        }, SPLASH_DURATION);
    }

    private void checkUserAndNavigate() {
        // Check if user already logged in
        if (FirebaseManager.isUserLoggedIn()) {
            // User logged in → Go to Home
            startActivity(new Intent(SplashActivity.this, HomeActivity.class));
        } else {
            // Not logged in → Go to Login
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
        }
        finish(); // Close splash
    }
}