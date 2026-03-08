package com.expense.tracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import com.expense.tracker.R;
import com.expense.tracker.utils.CurrencyManager;
import com.expense.tracker.utils.FirebaseManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentSnapshot;

public class AccountActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private TextView tvUsername, tvEmail, tvTotalExpenses, tvExpenseCount;
    private Button btnSettings, btnLogout;
    private CardView btnAnalysis, btnCurrency, btnExport;
    private ProgressBar progressBar;
    private BottomNavigationView bottomNavigation;
    private CurrencyManager currencyManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);

        currencyManager = new CurrencyManager(this);

        // Initialize views
        toolbar = findViewById(R.id.toolbar);
        tvUsername = findViewById(R.id.tvUsername);
        tvEmail = findViewById(R.id.tvEmail);
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses);
        tvExpenseCount = findViewById(R.id.tvExpenseCount);
        btnSettings = findViewById(R.id.btnSettings);
        btnLogout = findViewById(R.id.btnLogout);
        btnAnalysis = findViewById(R.id.btnAnalysis);
        btnCurrency = findViewById(R.id.btnCurrency);
        btnExport = findViewById(R.id.btnExport);
        progressBar = findViewById(R.id.progressBar);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Setup toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_arrow_back);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // Load user data
        loadUserData();
        loadExpenseStats();

        // Button clicks
        btnSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
        });

        btnLogout.setOnClickListener(v -> showLogoutDialog());

        btnAnalysis.setOnClickListener(v -> {
            startActivity(new Intent(this, AnalysisActivity.class));
        });

        btnCurrency.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
            Toast.makeText(this, "Select your preferred currency in settings", Toast.LENGTH_SHORT).show();
        });

        btnExport.setOnClickListener(v -> {
            Toast.makeText(this, "Export feature coming soon! 🚀", Toast.LENGTH_SHORT).show();
        });

        // Bottom navigation
        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_account);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                finish();
                return false;
            } else if (itemId == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                finish();
                return false;
            } else if (itemId == R.id.nav_add) {
                startActivity(new Intent(this, AddExpenseActivity.class));
                return false;
            } else if (itemId == R.id.nav_analysis) {
                startActivity(new Intent(this, AnalysisActivity.class));
                finish();
                return false;
            } else if (itemId == R.id.nav_account) {
                return true;
            }
            return false;
        });
    }

    private void loadUserData() {
        String userId = FirebaseManager.getCurrentUserId();
        String email = FirebaseManager.getCurrentUserEmail();

        tvEmail.setText(email);

        if (userId != null) {
            FirebaseManager.getFirestore()
                    .collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            tvUsername.setText(username);
                        }
                    });
        }
    }

    private void loadExpenseStats() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("expenses")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    progressBar.setVisibility(View.GONE);

                    double total = 0;
                    int count = 0;

                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Double amount = doc.getDouble("amount");
                        if (amount != null) {
                            total += amount;
                            count++;
                        }
                    }

                    tvTotalExpenses.setText(currencyManager.formatAmount(total, "INR"));
                    tvExpenseCount.setText(String.valueOf(count));
                })
                .addOnFailureListener(e -> progressBar.setVisibility(View.GONE));
    }

    private void showLogoutDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    FirebaseManager.signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}