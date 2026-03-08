package com.expense.tracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import com.expense.tracker.R;
import com.expense.tracker.utils.FirebaseManager;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize Firebase in background
        FirebaseManager.initialize();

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