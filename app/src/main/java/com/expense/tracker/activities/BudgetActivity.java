package com.expense.tracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.expense.tracker.R;
import com.expense.tracker.models.Budget;
import com.expense.tracker.models.Expense;
import com.expense.tracker.utils.CurrencyManager;
import com.expense.tracker.utils.FirebaseManager;
import com.expense.tracker.utils.ValidationUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class BudgetActivity extends AppCompatActivity {

    private LinearLayout budgetContainer;
    private FloatingActionButton fabAddBudget;
    private ProgressBar progressBar;
    private TextView tvNoBudgets;
    private BottomNavigationView bottomNavigation;

    private ArrayList<Budget> budgetList;
    private Map<String, Double> categorySpending;
    private String currentMonth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        // Initialize views
        budgetContainer = findViewById(R.id.budgetContainer);
        fabAddBudget = findViewById(R.id.fabAddBudget);
        progressBar = findViewById(R.id.progressBar);
        tvNoBudgets = findViewById(R.id.tvNoBudgets);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Setup toolbar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Budget Manager");
        }

        budgetList = new ArrayList<>();
        categorySpending = new HashMap<>();

        // Get current month
        SimpleDateFormat monthFormat = new SimpleDateFormat("MM-yyyy", Locale.getDefault());
        currentMonth = monthFormat.format(new Date());

        // Setup bottom navigation
        setupBottomNavigation();

        // Load data
        loadCategorySpending();
        loadBudgets();

        // FAB click
        fabAddBudget.setOnClickListener(v -> showAddBudgetDialog());
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_budget);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                finish();
                return false;
            } else if (itemId == R.id.nav_budget) {
                return true;
            } else if (itemId == R.id.nav_add) {
                startActivity(new Intent(this, AddExpenseActivity.class));
                return false;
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

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_budget);
        }
    }

    private void loadCategorySpending() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        SimpleDateFormat monthFormat = new SimpleDateFormat("MM-yyyy", Locale.getDefault());
        String currentMonthStr = monthFormat.format(new Date());

        FirebaseManager.getFirestore()
                .collection("expenses")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    categorySpending.clear();

                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = doc.toObject(Expense.class);
                        if (expense != null) {
                            String expenseMonth = getMonthFromDate(expense.getDate());
                            if (expenseMonth.equals(currentMonthStr)) {
                                String category = expense.getCategory();
                                double amount = expense.getAmount();
                                categorySpending.put(category,
                                        categorySpending.getOrDefault(category, 0.0) + amount);
                            }
                        }
                    }
                    displayBudgets();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading expenses: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private String getMonthFromDate(String date) {
        if (date != null && date.length() >= 10) {
            String[] parts = date.split("-");
            if (parts.length == 3) {
                return parts[1] + "-" + parts[2];
            }
        }
        return "";
    }

    private void loadBudgets() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("budgets")
                .whereEqualTo("userId", userId)
                .whereEqualTo("month", currentMonth)
                .addSnapshotListener((value, error) -> {
                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        Toast.makeText(this, "Error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    budgetList.clear();

                    if (value != null && !value.isEmpty()) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Budget budget = doc.toObject(Budget.class);
                            if (budget != null) {
                                budget.setBudgetId(doc.getId());
                                String category = budget.getCategory();
                                double spent = categorySpending.getOrDefault(category, 0.0);
                                budget.setCurrentSpent(spent);
                                budgetList.add(budget);
                            }
                        }
                        tvNoBudgets.setVisibility(View.GONE);
                    } else {
                        tvNoBudgets.setVisibility(View.VISIBLE);
                    }

                    displayBudgets();
                });
    }

    private void displayBudgets() {
        budgetContainer.removeAllViews();

        // Initialize currency manager for this display
        CurrencyManager currencyManager = new CurrencyManager(this);

        for (Budget budget : budgetList) {
            View budgetCard = getLayoutInflater().inflate(R.layout.item_budget, null);

            TextView tvIcon = budgetCard.findViewById(R.id.tvIcon);
            TextView tvCategory = budgetCard.findViewById(R.id.tvCategory);
            TextView tvAmount = budgetCard.findViewById(R.id.tvAmount);
            TextView tvLimit = budgetCard.findViewById(R.id.tvLimit);
            TextView tvStatus = budgetCard.findViewById(R.id.tvStatus);
            ProgressBar progressBudget = budgetCard.findViewById(R.id.progressBudget);
            TextView tvPercentage = budgetCard.findViewById(R.id.tvPercentage);
            Button btnEdit = budgetCard.findViewById(R.id.btnEdit);
            Button btnDelete = budgetCard.findViewById(R.id.btnDelete);

            // Set icon
            String icon = getCategoryIcon(budget.getCategory());
            tvIcon.setText(icon);

            // Set data WITH CURRENCY CONVERSION
            tvCategory.setText(budget.getCategory() + " Budget");
            tvAmount.setText("Spent: " + currencyManager.formatAmount(budget.getCurrentSpent(), "INR"));
            tvLimit.setText("Limit: " + currencyManager.formatAmount(budget.getMonthlyLimit(), "INR"));

            int percentage = budget.getPercentageUsed();
            tvPercentage.setText(percentage + "%");
            progressBudget.setProgress(percentage);

            // Status
            String status = budget.getStatus();
            tvStatus.setText(status);

            // Color based on status
            int statusColor;
            int bgColor;
            int progressColor;

            switch (status) {
                case "OVER":
                    statusColor = getResources().getColor(android.R.color.white);
                    bgColor = getResources().getColor(android.R.color.holo_red_dark);
                    progressColor = getResources().getColor(android.R.color.holo_red_light);
                    break;
                case "WARNING":
                    statusColor = getResources().getColor(android.R.color.white);
                    bgColor = getResources().getColor(android.R.color.holo_orange_dark);
                    progressColor = getResources().getColor(android.R.color.holo_orange_light);
                    break;
                case "CAUTION":
                    statusColor = getResources().getColor(android.R.color.white);
                    bgColor = getResources().getColor(android.R.color.holo_orange_light);
                    progressColor = getResources().getColor(android.R.color.holo_orange_light);
                    break;
                default:
                    statusColor = getResources().getColor(android.R.color.white);
                    bgColor = getResources().getColor(android.R.color.holo_green_dark);
                    progressColor = getResources().getColor(android.R.color.holo_green_light);
            }

            tvStatus.setTextColor(statusColor);

            android.graphics.drawable.GradientDrawable drawable =
                    (android.graphics.drawable.GradientDrawable) tvStatus.getBackground().mutate();
            drawable.setColor(bgColor);

            progressBudget.getProgressDrawable().setColorFilter(
                    progressColor, android.graphics.PorterDuff.Mode.SRC_IN);

            btnEdit.setOnClickListener(v -> showEditBudgetDialog(budget));
            btnDelete.setOnClickListener(v -> showDeleteDialog(budget));

            budgetContainer.addView(budgetCard);
        }
    }

    private String getCategoryIcon(String category) {
        switch (category) {
            case "Food": return "🍔";
            case "Travel": return "🚗";
            case "Shopping": return "🛍️";
            case "Bills": return "📄";
            case "Others": return "💰";
            default: return "💰";
        }
    }

    private void showAddBudgetDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_budget, null);
        builder.setView(dialogView);

        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        EditText etLimit = dialogView.findViewById(R.id.etLimit);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        String[] categories = {"Food", "Travel", "Shopping", "Bills", "Others"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String category = spinnerCategory.getSelectedItem().toString();
            String limitStr = etLimit.getText().toString().trim();

            if (!ValidationUtils.isValidAmount(limitStr)) {
                etLimit.setError("Enter valid amount");
                return;
            }

            double limit = Double.parseDouble(limitStr);

            boolean exists = false;
            for (Budget b : budgetList) {
                if (b.getCategory().equals(category)) {
                    exists = true;
                    break;
                }
            }

            if (exists) {
                Toast.makeText(this, "Budget already exists for " + category,
                        Toast.LENGTH_SHORT).show();
                return;
            }

            saveBudget(category, limit);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showEditBudgetDialog(Budget budget) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_budget, null);
        builder.setView(dialogView);

        TextView tvCategory = dialogView.findViewById(R.id.tvCategory);
        EditText etLimit = dialogView.findViewById(R.id.etLimit);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        tvCategory.setText(budget.getCategory() + " Budget");
        etLimit.setText(String.valueOf((int) budget.getMonthlyLimit()));

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String limitStr = etLimit.getText().toString().trim();

            if (!ValidationUtils.isValidAmount(limitStr)) {
                etLimit.setError("Enter valid amount");
                return;
            }

            double newLimit = Double.parseDouble(limitStr);
            updateBudget(budget, newLimit);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void saveBudget(String category, double limit) {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        Map<String, Object> budget = new HashMap<>();
        budget.put("userId", userId);
        budget.put("category", category);
        budget.put("monthlyLimit", limit);
        budget.put("currentSpent", 0.0);
        budget.put("month", currentMonth);
        budget.put("createdAt", com.google.firebase.Timestamp.now());

        FirebaseManager.getFirestore()
                .collection("budgets")
                .add(budget)
                .addOnSuccessListener(documentReference -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Budget set! ✅", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void updateBudget(Budget budget, double newLimit) {
        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("budgets")
                .document(budget.getBudgetId())
                .update("monthlyLimit", newLimit)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Budget updated! ✅", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showDeleteDialog(Budget budget) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Budget")
                .setMessage("Delete budget for " + budget.getCategory() + "?")
                .setPositiveButton("Delete", (dialog, which) -> deleteBudget(budget))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteBudget(Budget budget) {
        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("budgets")
                .document(budget.getBudgetId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Budget deleted! 🗑️", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
