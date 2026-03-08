package com.expense.tracker.utils;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

public class CurrencyManager {

    private static final String PREF_NAME = "CurrencyPrefs";
    private static final String KEY_CURRENCY_CODE = "currency_code";
    private static final String KEY_CURRENCY_SYMBOL = "currency_symbol";
    private static final String KEY_BASE_CURRENCY = "base_currency";

    private SharedPreferences prefs;

    // Exchange rates (base: INR = 1)
    // Updated: Feb 2024
    private static final Map<String, Double> EXCHANGE_RATES = new HashMap<String, Double>() {{
        put("INR", 1.0);           // Indian Rupee (base)
        put("USD", 0.012);         // US Dollar
        put("EUR", 0.011);         // Euro
        put("GBP", 0.0095);        // British Pound
        put("JPY", 1.79);          // Japanese Yen
        put("AUD", 0.018);         // Australian Dollar
        put("CAD", 0.016);         // Canadian Dollar
        put("CNY", 0.086);         // Chinese Yuan
    }};

    public CurrencyManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // Save currency
    public void setCurrency(String code, String symbol) {
        // Get old currency to check if changed
        String oldCode = getCurrencyCode();

        prefs.edit()
                .putString(KEY_CURRENCY_CODE, code)
                .putString(KEY_CURRENCY_SYMBOL, symbol)
                .apply();

        // Set base currency on first time
        if (!prefs.contains(KEY_BASE_CURRENCY)) {
            prefs.edit().putString(KEY_BASE_CURRENCY, "INR").apply();
        }
    }

    // Get currency symbol
    public String getCurrencySymbol() {
        return prefs.getString(KEY_CURRENCY_SYMBOL, "₹");
    }

    // Get currency code
    public String getCurrencyCode() {
        return prefs.getString(KEY_CURRENCY_CODE, "INR");
    }

    // Get base currency (the currency user started with)
    public String getBaseCurrency() {
        return prefs.getString(KEY_BASE_CURRENCY, "INR");
    }

    // Convert amount from one currency to another
    public double convertAmount(double amount, String fromCurrency, String toCurrency) {
        if (fromCurrency.equals(toCurrency)) {
            return amount;
        }

        Double fromRate = EXCHANGE_RATES.get(fromCurrency);
        Double toRate = EXCHANGE_RATES.get(toCurrency);

        if (fromRate == null || toRate == null) {
            return amount; // Return original if currency not found
        }

        // Convert to INR first (base), then to target currency
        double inINR = amount / fromRate;
        return inINR * toRate;
    }

    // Format amount with current currency (with conversion)
    public String formatAmount(double amount) {
        return formatAmount(amount, getBaseCurrency());
    }

    // Format amount with conversion from specific currency
    public String formatAmount(double amount, String fromCurrency) {
        double converted = convertAmount(amount, fromCurrency, getCurrencyCode());
        return getCurrencySymbol() + String.format("%.2f", converted);
    }

    // Get conversion rate between two currencies
    public double getConversionRate(String fromCurrency, String toCurrency) {
        Double fromRate = EXCHANGE_RATES.get(fromCurrency);
        Double toRate = EXCHANGE_RATES.get(toCurrency);

        if (fromRate == null || toRate == null) {
            return 1.0;
        }

        return toRate / fromRate;
    }

    // Currency data class
    public static class Currency {
        public String code;
        public String symbol;
        public String name;

        public Currency(String code, String symbol, String name) {
            this.code = code;
            this.symbol = symbol;
            this.name = name;
        }
    }

    // Get all available currencies
    public static Currency[] getAvailableCurrencies() {
        return new Currency[]{
                new Currency("INR", "₹", "Indian Rupee"),
                new Currency("USD", "$", "US Dollar"),
                new Currency("EUR", "€", "Euro"),
                new Currency("GBP", "£", "British Pound"),
                new Currency("JPY", "¥", "Japanese Yen"),
                new Currency("AUD", "A$", "Australian Dollar"),
                new Currency("CAD", "C$", "Canadian Dollar"),
                new Currency("CNY", "¥", "Chinese Yuan")
        };
    }
}