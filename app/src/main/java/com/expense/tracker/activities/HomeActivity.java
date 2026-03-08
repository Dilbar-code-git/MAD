package com.expense.tracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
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
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private Toolbar toolbar;
    private TextView tvWelcome, tvTotalAmount;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private BottomNavigationView bottomNavigation;
    private Button btnCalendar;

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
        btnCalendar = findViewById(R.id.btnCalendar);

        setSupportActionBar(toolbar);
        toolbar.setTitle("Smart Expense Tracker");

        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(this, expenseList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Calendar button click
        if (btnCalendar != null) {
            btnCalendar.setOnClickListener(v ->
                    startActivity(new Intent(this, CalendarActivity.class)));
        }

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
                        tvTotalAmount.setText(currencyManager.formatAmount(total, "INR"));
                    } else {
                        expenseList.clear();
                        adapter.updateList(expenseList);
                        tvTotalAmount.setText(currencyManager.formatAmount(0, "INR"));
                    }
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
                        currencyManager.formatAmount(expense.getAmount(), "INR"))
                .setPositiveButton("Delete", (dialog, which) -> deleteExpense(expense))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteExpense(Expense expense) {
        progressBar.setVisibility(View.VISIBLE);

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