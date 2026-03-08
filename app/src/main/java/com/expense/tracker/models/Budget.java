package com.expense.tracker.models;

import com.google.firebase.Timestamp;

public class Budget {
    private String budgetId;
    private String userId;
    private String category;
    private double monthlyLimit;
    private double currentSpent;
    private String month; // Format: "MM-YYYY"
    private Timestamp createdAt;

    // Empty constructor for Firestore
    public Budget() {}

    public Budget(String userId, String category, double monthlyLimit, String month) {
        this.userId = userId;
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.currentSpent = 0;
        this.month = month;
        this.createdAt = Timestamp.now();
    }

    // Getters and Setters
    public String getBudgetId() { return budgetId; }
    public void setBudgetId(String budgetId) { this.budgetId = budgetId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getMonthlyLimit() { return monthlyLimit; }
    public void setMonthlyLimit(double monthlyLimit) { this.monthlyLimit = monthlyLimit; }

    public double getCurrentSpent() { return currentSpent; }
    public void setCurrentSpent(double currentSpent) { this.currentSpent = currentSpent; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    // Helper methods
    public double getRemainingBudget() {
        return monthlyLimit - currentSpent;
    }

    public int getPercentageUsed() {
        if (monthlyLimit == 0) return 0;
        return (int) ((currentSpent / monthlyLimit) * 100);
    }

    public boolean isOverBudget() {
        return currentSpent > monthlyLimit;
    }

    public String getStatus() {
        int percentage = getPercentageUsed();
        if (percentage >= 100) return "OVER";
        if (percentage >= 80) return "WARNING";
        if (percentage >= 50) return "CAUTION";
        return "SAFE";
    }
}