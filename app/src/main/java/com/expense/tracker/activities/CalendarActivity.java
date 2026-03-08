package com.expense.tracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private Toolbar toolbar;
    private CalendarView calendarView;
    private RecyclerView recyclerView;
    private TextView tvSelectedDate, tvDayTotal, tvTransactionCount, tvNoExpenses;
    private ProgressBar progressBar;
    private BottomNavigationView bottomNavigation;

    private ExpenseAdapter adapter;
    private ArrayList<Expense> allExpenses;
    private ArrayList<Expense> filteredExpenses;
    private CurrencyManager currencyManager;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        currencyManager = new CurrencyManager(this);
        allExpenses = new ArrayList<>();
        filteredExpenses = new ArrayList<>();

        // Initialize views
        toolbar = findViewById(R.id.toolbar);
        calendarView = findViewById(R.id.calendarView);
        recyclerView = findViewById(R.id.recyclerView);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvDayTotal = findViewById(R.id.tvDayTotal);
        tvTransactionCount = findViewById(R.id.tvTransactionCount);
        tvNoExpenses = findViewById(R.id.tvNoExpenses);
        progressBar = findViewById(R.id.progressBar);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Setup toolbar
        setSupportActionBar(toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Set today's date
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        selectedDate = dateFormat.format(new Date());
        updateSelectedDateDisplay();

        // Setup RecyclerView
        adapter = new ExpenseAdapter(this, filteredExpenses, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Load all expenses
        loadExpenses();

        // Calendar date selection
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDate = String.format(Locale.getDefault(), "%02d-%02d-%d",
                    dayOfMonth, month + 1, year);
            updateSelectedDateDisplay();
            filterExpensesByDate();
        });

        // Bottom navigation
        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_home);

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
                startActivity(new Intent(this, AccountActivity.class));
                finish();
                return false;
            }
            return false;
        });
    }

    private void updateSelectedDateDisplay() {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
            Date date = inputFormat.parse(selectedDate);
            if (date != null) {
                SimpleDateFormat outputFormat = new SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault());
                tvSelectedDate.setText(outputFormat.format(date));
            }
        } catch (Exception e) {
            tvSelectedDate.setText(selectedDate);
        }
    }

    private void loadExpenses() {
        String userId = FirebaseManager.getCurrentUserId();
        if (userId == null) return;

        progressBar.setVisibility(View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("expenses")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    progressBar.setVisibility(View.GONE);
                    allExpenses.clear();

                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = doc.toObject(Expense.class);
                        if (expense != null) {
                            expense.setExpenseId(doc.getId());
                            allExpenses.add(expense);
                        }
                    }

                    filterExpensesByDate();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void filterExpensesByDate() {
        filteredExpenses.clear();
        double dayTotal = 0;

        for (Expense expense : allExpenses) {
            if (expense.getDate().equals(selectedDate)) {
                filteredExpenses.add(expense);
                dayTotal += expense.getAmount();
            }
        }

        // Sort by time (latest first)
        filteredExpenses.sort((e1, e2) -> e2.getTime().compareTo(e1.getTime()));

        adapter.updateList(filteredExpenses);

        tvDayTotal.setText(currencyManager.formatAmount(dayTotal, "INR"));
        tvTransactionCount.setText(filteredExpenses.size() + " transaction" +
                (filteredExpenses.size() != 1 ? "s" : ""));

        if (filteredExpenses.isEmpty()) {
            tvNoExpenses.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvNoExpenses.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Toast.makeText(this, expense.getDescription(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        // Can add delete functionality
    }
}