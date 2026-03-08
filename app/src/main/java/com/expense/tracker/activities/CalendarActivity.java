package com.expense.tracker.activities;

import android.os.Bundle;
import android.widget.CalendarView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.expense.tracker.R;
import com.expense.tracker.adapters.ExpenseAdapter;
import com.expense.tracker.models.Expense;
import com.expense.tracker.utils.CurrencyManager;
import com.expense.tracker.utils.FirebaseManager;
import com.google.firebase.firestore.DocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseClickListener {

    private CalendarView calendarView;
    private RecyclerView recyclerView;
    private TextView tvSelectedDate, tvDayTotal, tvNoExpenses;
    private ProgressBar progressBar;

    private ExpenseAdapter adapter;
    private ArrayList<Expense> allExpenses;
    private ArrayList<Expense> filteredExpenses;
    private CurrencyManager currencyManager;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        // Setup toolbar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Calendar View");
        }

        // Initialize views
        calendarView = findViewById(R.id.calendarView);
        recyclerView = findViewById(R.id.recyclerView);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvDayTotal = findViewById(R.id.tvDayTotal);
        tvNoExpenses = findViewById(R.id.tvNoExpenses);
        progressBar = findViewById(R.id.progressBar);

        currencyManager = new CurrencyManager(this);
        allExpenses = new ArrayList<>();
        filteredExpenses = new ArrayList<>();

        // Setup RecyclerView
        adapter = new ExpenseAdapter(this, filteredExpenses, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Set today's date
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        selectedDate = dateFormat.format(new Date());
        updateSelectedDateDisplay();

        // Load all expenses
        loadExpenses();

        // Calendar date selection
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDate = String.format(Locale.getDefault(), "%02d-%02d-%d",
                    dayOfMonth, month + 1, year);
            updateSelectedDateDisplay();
            filterExpensesByDate(selectedDate);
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

        progressBar.setVisibility(android.view.View.VISIBLE);

        FirebaseManager.getFirestore()
                .collection("expenses")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    progressBar.setVisibility(android.view.View.GONE);
                    allExpenses.clear();

                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Expense expense = doc.toObject(Expense.class);
                        if (expense != null) {
                            expense.setExpenseId(doc.getId());
                            allExpenses.add(expense);
                        }
                    }

                    filterExpensesByDate(selectedDate);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(android.view.View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void filterExpensesByDate(String date) {
        filteredExpenses.clear();
        double dayTotal = 0;

        for (Expense expense : allExpenses) {
            if (expense.getDate().equals(date)) {
                filteredExpenses.add(expense);
                dayTotal += expense.getAmount();
            }
        }

        // Sort by time (latest first)
        filteredExpenses.sort((e1, e2) -> e2.getTime().compareTo(e1.getTime()));

        adapter.updateList(filteredExpenses);
        tvDayTotal.setText("Total: " + currencyManager.formatAmount(dayTotal));

        if (filteredExpenses.isEmpty()) {
            tvNoExpenses.setVisibility(android.view.View.VISIBLE);
            recyclerView.setVisibility(android.view.View.GONE);
        } else {
            tvNoExpenses.setVisibility(android.view.View.GONE);
            recyclerView.setVisibility(android.view.View.VISIBLE);
        }
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Toast.makeText(this, expense.getDescription(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onExpenseLongClick(Expense expense) {
        // Can add delete functionality here
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}