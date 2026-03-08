package com.expense.tracker;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.expense.tracker.utils.FirebaseManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase (silent - no toast)
        FirebaseManager.initialize();

        // App ready to use Firebase in background! 🔥
    }
}