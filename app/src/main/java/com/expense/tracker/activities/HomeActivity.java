package com.expense.tracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.expense.tracker.R;
import com.expense.tracker.adapters.ExpenseAdapter;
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

public class HomeActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private Toolbar toolbar;
    private TextView tvWelcome, tvTotalAmount;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAddExpense;
    private ProgressBar progressBar;
    private BottomNavigationView bottomNavigation;

    private ExpenseAdapter adapter;
    private ArrayList<Expense> expenseList;
    private CurrencyManager currencyManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        currencyManager = new CurrencyManager(this);

        toolbar = findViewById(R.id.toolbar);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        setSupportActionBar(toolbar);
        toolbar.setTitle("Smart Expense Tracker");

        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(this, expenseList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fetchUserData();
        loadExpenses();
        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_home);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                return true;
            } else if (itemId == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                return false;
            } else if (itemId == R.id.nav_add) {
                startActivity(new Intent(this, AddExpenseActivity.class));
                return false;
            } else if (itemId == R.id.nav_analysis) {
                startActivity(new Intent(this, AnalysisActivity.class));
                return false;
            } else if (itemId == R.id.nav_account) {
                startActivity(new Intent(this, AccountActivity.class));
                return false;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }
        loadExpenses();
    }

    private void fetchUserData() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId != null) {
            FirebaseManager.getFirestore()
                    .collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            tvWelcome.setText("Welcome, " + username + "! 👋");
                        }
                    });
        }
    }

    private void loadExpenses() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("expenses")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((value, error) -> {
                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        Toast.makeText(this, "Error loading expenses", Toast.LENGTH_SHORT).show();
                        android.util.Log.e("FIRESTORE", "Error: ", error);
                        return;
                    }

                    if (value != null && !value.isEmpty()) {
                        expenseList.clear();
                        double total = 0;

                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Expense expense = doc.toObject(Expense.class);
                            if (expense != null) {
                                expense.setExpenseId(doc.getId());
                                expenseList.add(expense);
                                total += expense.getAmount();
                            }
                        }

                        expenseList.sort((e1, e2) -> {
                            if (e1.getTimestamp() == null || e2.getTimestamp() == null)
                                return 0;
                            return e2.getTimestamp().compareTo(e1.getTimestamp());
                        });

                        adapter.updateList(expenseList);
                        tvTotalAmount.setText(currencyManager.formatAmount(total));
                    } else {
                        expenseList.clear();
                        adapter.updateList(expenseList);
                        tvTotalAmount.setText(currencyManager.formatAmount(0));
                    }
                });
    }

    private void showAddExpenseDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_expense, null);
        builder.setView(dialogView);

        EditText etAmount = dialogView.findViewById(R.id.etAmount);
        EditText etDescription = dialogView.findViewById(R.id.etDescription);
        Spinner spinnerCategory = dialogView.findViewById(R.id.spinnerCategory);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        etAmount.setHint("Amount (" + currencyManager.getCurrencySymbol() + ")");

        String[] categories = {"Food", "Travel", "Shopping", "Bills", "Others"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        AlertDialog dialog = builder.create();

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

        btnSave.setOnClickListener(v -> {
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
            saveExpense(amount, description, category);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private String detectCategory(String description) {
        description = description.toLowerCase();

        if (description.contains("food") || description.contains("lunch") ||
                description.contains("dinner") || description.contains("breakfast") ||
                description.contains("restaurant") || description.contains("cafe") ||
                description.contains("pizza") || description.contains("burger") ||
                description.contains("biryani") || description.contains("meal") ||
                description.contains("snack") || description.contains("coffee") ||
                description.contains("tea") || description.contains("drink")) {
            return "Food";
        }

        if (description.contains("travel") || description.contains("bus") ||
                description.contains("taxi") || description.contains("uber") ||
                description.contains("ola") || description.contains("train") ||
                description.contains("flight") || description.contains("petrol") ||
                description.contains("fuel") || description.contains("auto") ||
                description.contains("metro") || description.contains("cab")) {
            return "Travel";
        }

        if (description.contains("shop") || description.contains("amazon") ||
                description.contains("flipkart") || description.contains("cloth") ||
                description.contains("buy") || description.contains("mall") ||
                description.contains("dress") || description.contains("shoes") ||
                description.contains("store") || description.contains("purchase")) {
            return "Shopping";
        }

        if (description.contains("bill") || description.contains("electricity") ||
                description.contains("water") || description.contains("internet") ||
                description.contains("wifi") || description.contains("rent") ||
                description.contains("emi") || description.contains("mobile") ||
                description.contains("recharge") || description.contains("insurance")) {
            return "Bills";
        }

        return "Others";
    }

    private void saveExpense(double amount, String description, String category) {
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
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Toast.makeText(this, expense.getDescription(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        showDeleteDialog(expense);
    }

    private void showDeleteDialog(Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Expense")
                .setMessage("Delete this expense?\n\n" +
                        expense.getDescription() + " - " +
                        currencyManager.formatAmount(expense.getAmount()))
                .setPositiveButton("Delete", (dialog, which) -> deleteExpense(expense))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteExpense(Expense expense) {
        progressBar.setVisibility(View.GONE);

        FirebaseManager.getFirestore()
                .collection("expenses")
                .document(expense.getExpenseId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Deleted! 🗑️", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
}