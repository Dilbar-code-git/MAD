package com.expense.tracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.expense.tracker.R;
import com.expense.tracker.utils.CurrencyManager;
import com.expense.tracker.utils.FirebaseManager;
import com.expense.tracker.utils.ValidationUtils;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseUser;

public class SettingsActivity extends AppCompatActivity {

    private TextView tvUsername, tvEmail, tvUserId, tvVersion;
    private LinearLayout layoutEditUsername, layoutChangePassword, layoutNotifications,
            layoutCurrency, layoutDarkMode, layoutAbout, layoutLogout;
    private Switch switchNotifications, switchDarkMode;
    private ProgressBar progressBar;

    private SharedPreferences prefs;
    private String currentUsername = "";
    private String currentEmail = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Setup toolbar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings");
        }

        // Initialize views
        tvUsername = findViewById(R.id.tvUsername);
        tvEmail = findViewById(R.id.tvEmail);
        tvUserId = findViewById(R.id.tvUserId);
        tvVersion = findViewById(R.id.tvVersion);
        layoutEditUsername = findViewById(R.id.layoutEditUsername);
        layoutChangePassword = findViewById(R.id.layoutChangePassword);
        layoutNotifications = findViewById(R.id.layoutNotifications);
        layoutCurrency = findViewById(R.id.layoutCurrency);
        layoutDarkMode = findViewById(R.id.layoutDarkMode);
        layoutAbout = findViewById(R.id.layoutAbout);
        layoutLogout = findViewById(R.id.layoutLogout);
        switchNotifications = findViewById(R.id.switchNotifications);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        progressBar = findViewById(R.id.progressBar);

        // SharedPreferences
        prefs = getSharedPreferences("AppSettings", MODE_PRIVATE);

        // Load user data
        loadUserData();

        // Load settings
        loadSettings();

        // Setup click listeners
        setupClickListeners();
    }

    private void loadUserData() {
        String userId = FirebaseManager.getCurrentUserId();
        currentEmail = FirebaseManager.getCurrentUserEmail();

        if (userId != null) {
            // Short user ID display
            tvUserId.setText("ID: " + userId.substring(0, 8) + "...");
            tvEmail.setText(currentEmail != null ? currentEmail : "No email found");

            // Fetch username from Firestore
            FirebaseManager.getFirestore()
                    .collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            currentUsername = documentSnapshot.getString("username");
                            tvUsername.setText(currentUsername);
                        } else {
                            currentUsername = "User"; // Default username
                            tvUsername.setText(currentUsername);
                        }
                    });
        }

        // App version
        try {
            String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
            tvVersion.setText("Version " + version);
        } catch (Exception e) {
            tvVersion.setText("Version 1.0");
        }
    }

    private void loadSettings() {
        // Notifications
        boolean notificationsEnabled = prefs.getBoolean("notifications_enabled", true);
        switchNotifications.setChecked(notificationsEnabled);

        // Dark Mode
        boolean darkModeEnabled = prefs.getBoolean("dark_mode_enabled", false);
        switchDarkMode.setChecked(darkModeEnabled);
    }

    private void setupClickListeners() {
        // Edit Username
        layoutEditUsername.setOnClickListener(v -> showEditUsernameDialog());

        // Change Password
        layoutChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        // Notifications Toggle
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("notifications_enabled", isChecked).apply();
            Toast.makeText(this,
                    isChecked ? "Notifications enabled ✅" : "Notifications disabled ❌",
                    Toast.LENGTH_SHORT).show();
        });

        layoutNotifications.setOnClickListener(v -> switchNotifications.toggle());

        // Currency Selection
        layoutCurrency.setOnClickListener(v -> showCurrencyDialog());

        // Dark Mode Toggle
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_mode_enabled", isChecked).apply();

            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                Toast.makeText(this, "Dark mode enabled 🌙", Toast.LENGTH_SHORT).show();
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                Toast.makeText(this, "Dark mode disabled ☀️", Toast.LENGTH_SHORT).show();
            }
        });

        layoutDarkMode.setOnClickListener(v -> switchDarkMode.toggle());

        // About
        layoutAbout.setOnClickListener(v -> showAboutDialog());

        // Logout
        layoutLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showEditUsernameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_username, null);
        builder.setView(dialogView);

        EditText etUsername = dialogView.findViewById(R.id.etUsername);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        etUsername.setText(currentUsername);

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String newUsername = etUsername.getText().toString().trim();

            if (!ValidationUtils.isValidUsername(newUsername)) {
                etUsername.setError("Username must be at least 3 characters");
                return;
            }

            updateUsername(newUsername);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void updateUsername(String newUsername) {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("users")
                .document(userId)
                .update("username", newUsername)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    currentUsername = newUsername;
                    tvUsername.setText(newUsername);
                    Toast.makeText(this, "Username updated! ✅", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        builder.setView(dialogView);

        EditText etCurrentPassword = dialogView.findViewById(R.id.etCurrentPassword);
        EditText etNewPassword = dialogView.findViewById(R.id.etNewPassword);
        EditText etConfirmPassword = dialogView.findViewById(R.id.etConfirmPassword);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String currentPassword = etCurrentPassword.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (!ValidationUtils.isValidPassword(currentPassword)) {
                etCurrentPassword.setError("Enter current password");
                return;
            }

            if (!ValidationUtils.isValidPassword(newPassword)) {
                etNewPassword.setError("Password must be at least 6 characters");
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                etConfirmPassword.setError("Passwords do not match");
                return;
            }

            changePassword(currentPassword, newPassword);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void changePassword(String currentPassword, String newPassword) {
        FirebaseUser user = FirebaseManager.getCurrentUser();
        if (user == null || currentEmail == null) return;

        progressBar.setVisibility(View.VISIBLE);

        // Re-authenticate user
        AuthCredential credential = EmailAuthProvider
                .getCredential(currentEmail, currentPassword);

        user.reauthenticate(credential)
                .addOnSuccessListener(aVoid -> {
                    // Update password
                    user.updatePassword(newPassword)
                            .addOnSuccessListener(aVoid1 -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(this, "Password changed! ✅",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(this, "Error: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Current password is incorrect!",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showCurrencyDialog() {
        // Get currency manager
        CurrencyManager currencyManager = new CurrencyManager(this);

        // Get available currencies
        CurrencyManager.Currency[] currencies = CurrencyManager.getAvailableCurrencies();

        // Build display names
        String[] currencyNames = new String[currencies.length];
        for (int i = 0; i < currencies.length; i++) {
            currencyNames[i] = currencies[i].symbol + " " + currencies[i].name;
        }

        // Get current selection
        String currentCode = currencyManager.getCurrencyCode();
        int currentSelection = 0;

        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].code.equals(currentCode)) {
                currentSelection = i;
                break;
            }
        }

        // Show dialog
        new AlertDialog.Builder(this)
                .setTitle("Select Currency")
                .setSingleChoiceItems(currencyNames, currentSelection, (dialog, which) -> {
                    CurrencyManager.Currency selected = currencies[which];
                    currencyManager.setCurrency(selected.code, selected.symbol);

                    Toast.makeText(this,
                            "Currency changed to " + selected.symbol + " " + selected.name + " ✅\n" +
                                    "Restart app to see changes.",
                            Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAboutDialog() {
        String aboutText = "Smart Expense Tracker\n\n" +
                "Version: 1.0\n\n" +
                "A powerful expense tracking app with:\n" +
                "• Multi-device sync\n" +
                "• Budget management\n" +
                "• Category tracking\n" +
                "• Real-time analytics\n" +
                "• Calendar view\n" +
                "• Multiple currencies\n\n" +
                "Built with Firebase & Android\n\n" +
                "© 2024 Smart Expense Tracker";

        new AlertDialog.Builder(this)
                .setTitle("About")
                .setMessage(aboutText)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    FirebaseManager.signOut();

                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}