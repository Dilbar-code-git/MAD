package com.expense.tracker.utils;

import android.text.TextUtils;
import android.util.Patterns;
import java.util.regex.Pattern;

public class ValidationUtils {

    // Email validation (enhanced)
    public static boolean isValidEmail(String email) {
        return !TextUtils.isEmpty(email) &&
                Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    // Password validation (strong password)
    public static boolean isValidPassword(String password) {
        if (TextUtils.isEmpty(password)) return false;
        if (password.length() < 6) return false;
        return true;
    }

    // Strong password check (optional - use if needed)
    public static boolean isStrongPassword(String password) {
        if (TextUtils.isEmpty(password)) return false;
        if (password.length() < 8) return false;

        // Check for at least one digit, one letter
        Pattern pattern = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).+$");
        return pattern.matcher(password).matches();
    }

    // Username validation (alphanumeric + underscore only)
    public static boolean isValidUsername(String username) {
        if (TextUtils.isEmpty(username)) return false;
        if (username.trim().length() < 3) return false;

        // Only letters, numbers, underscore allowed
        Pattern pattern = Pattern.compile("^[a-zA-Z0-9_]+$");
        return pattern.matcher(username).matches();
    }

    // Amount validation (positive number, max 2 decimals)
    public static boolean isValidAmount(String amountStr) {
        if (TextUtils.isEmpty(amountStr)) return false;
        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) return false;

            // Check decimal places (max 2)
            String[] parts = amountStr.split("\\.");
            if (parts.length > 1 && parts[1].length() > 2) {
                return false;
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Description validation (not empty, max 200 chars)
    public static boolean isValidDescription(String description) {
        if (TextUtils.isEmpty(description)) return false;
        if (description.trim().length() == 0) return false;
        if (description.length() > 200) return false;
        return true;
    }

    // Sanitize input (remove dangerous characters)
    public static String sanitizeInput(String input) {
        if (TextUtils.isEmpty(input)) return "";
        // Remove potential SQL injection characters
        return input.trim()
                .replaceAll("[<>'\";]", "")
                .replaceAll("\\s+", " ");
    }
}