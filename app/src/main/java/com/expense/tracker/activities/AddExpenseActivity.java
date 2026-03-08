package com.expense.tracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.expense.tracker.R;
import com.expense.tracker.utils.CurrencyManager;
import com.expense.tracker.utils.FirebaseManager;
import com.expense.tracker.utils.ValidationUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddExpenseActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private EditText etAmount, etDescription;
    private Spinner spinnerCategory;
    private Button btnSave;
    private ProgressBar progressBar;
    private BottomNavigationView bottomNavigation;
    private CurrencyManager currencyManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        currencyManager = new CurrencyManager(this);

        // Initialize views
        toolbar = findViewById(R.id.toolbar);
        etAmount = findViewById(R.id.etAmount);
        etDescription = findViewById(R.id.etDescription);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Setup toolbar
        setSupportActionBar(toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Set currency hint
        etAmount.setHint("Amount (" + currencyManager.getCurrencySymbol() + ")");

        // Setup category spinner
        String[] categories = {"Food", "Travel", "Shopping", "Bills", "Others"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        // Smart category detection
        etDescription.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String description = s.toString().toLowerCase();
                String detectedCategory = detectCategory(description);

                for (int i = 0; i < categories.length; i++) {
                    if (categories[i].equals(detectedCategory)) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Save button
        btnSave.setOnClickListener(v -> saveExpense());

        // Bottom navigation
        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_add);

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
                return true;
            } else if (itemId == R.id.nav_analysis) {
                startActivity(new Intent(this, AnalysisActivity.class));
                finish();
                return false;
            } else if (itemId == R.id.nav_account) {
                startActivity(new Intent(this, AccountActivity.class));
                finish();
                return false;
            }
            return false;
        });
    }

    private String detectCategory(String description) {
        description = description.toLowerCase();

        // Food keywords
        if (description.contains("food") || description.contains("lunch") ||
                description.contains("dinner") || description.contains("breakfast") ||
                description.contains("restaurant") || description.contains("cafe") ||
                description.contains("pizza") || description.contains("burger") ||
                description.contains("biryani") || description.contains("meal") ||
                description.contains("snack") || description.contains("coffee") ||
                description.contains("tea") || description.contains("drink")) {
            return "Food";
        }

        // Travel keywords
        if (description.contains("travel") || description.contains("bus") ||
                description.contains("taxi") || description.contains("uber") ||
                description.contains("ola") || description.contains("train") ||
                description.contains("flight") || description.contains("petrol") ||
                description.contains("fuel") || description.contains("auto") ||
                description.contains("metro") || description.contains("cab")) {
            return "Travel";
        }

        // Shopping keywords
        if (description.contains("shop") || description.contains("amazon") ||
                description.contains("flipkart") || description.contains("cloth") ||
                description.contains("buy") || description.contains("mall") ||
                description.contains("dress") || description.contains("shoes") ||
                description.contains("store") || description.contains("purchase")) {
            return "Shopping";
        }

        // Bills keywords
        if (description.contains("bill") || description.contains("electricity") ||
                description.contains("water") || description.contains("internet") ||
                description.contains("wifi") || description.contains("rent") ||
                description.contains("emi") || description.contains("mobile") ||
                description.contains("recharge") || description.contains("insurance")) {
            return "Bills";
        }

        return "Others";
    }

    private void saveExpense() {
        String amountStr = etAmount.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        if (!ValidationUtils.isValidAmount(amountStr)) {
            etAmount.setError("Enter valid amount");
            return;
        }

        if (!ValidationUtils.isValidDescription(description)) {
            etDescription.setError("Enter description");
            return;
        }

        double amount = Double.parseDouble(amountStr);
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        String date = dateFormat.format(new Date());
        String time = timeFormat.format(new Date());

        Map<String, Object> expense = new HashMap<>();
        expense.put("userId", userId);
        expense.put("amount", amount);
        expense.put("description", ValidationUtils.sanitizeInput(description));
        expense.put("category", category);
        expense.put("date", date);
        expense.put("time", time);
        expense.put("timestamp", com.google.firebase.Timestamp.now());

        FirebaseManager.getFirestore()
                .collection("expenses")
                .add(expense)
                .addOnSuccessListener(documentReference -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Expense saved! ✅", Toast.LENGTH_SHORT).show();

                    // Clear fields for next entry
                    etAmount.setText("");
                    etDescription.setText("");
                    spinnerCategory.setSelection(0);

                    // Or go back to home
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
}