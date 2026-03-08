package com.expense.tracker.models;

import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Expense {
    private String expenseId;
    private String userId;
    private double amount;
    private String description;
    private String category;
    private Timestamp timestamp;
    private String date;
    private String time;

    public Expense() {}

    public Expense(String userId, double amount, String description,
                   String category, String date, String time) {
        this.userId = userId;
        this.amount = amount;
        this.description = description;
        this.category = category;
        this.date = date;
        this.time = time;
        this.timestamp = Timestamp.now();
    }

    // Getters & Setters
    public String getExpenseId() { return expenseId; }
    public void setExpenseId(String expenseId) { this.expenseId = expenseId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    // Helper method: Get day of week
    public String getDayOfWeek() {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
            Date dateObj = inputFormat.parse(date);
            if (dateObj != null) {
                SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
                return dayFormat.format(dateObj);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    // Helper method: Get formatted date with day
    public String getFormattedDate() {
        String day = getDayOfWeek();
        if (!day.isEmpty()) {
            return day + ", " + date;
        }
        return date;
    }
}