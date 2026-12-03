package org.telegram.messenger;

import android.content.SharedPreferences;
import android.text.Editable;
import android.widget.EditText;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Currency;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calculator and currency converter for the message input.
 * Type an expression and finish it with "=":
 *   "12*(3+4)="          ->  "12*(3+4) = 84"
 *   "100 usd="           ->  "100 usd = 47 512.3 KZT"   (default target: device currency)
 *   "100 usd to eur="    ->  "100 usd to eur = 92.1 EUR" ("в" / "in" also work)
 * Rates: open.er-api.com (ExchangeRate-API open access, no key), cached for 6 hours.
 */
public class KumoCalc {

    private static final Pattern CURRENCY = Pattern.compile(
        "^\\s*([0-9]+(?:[.,][0-9]+)?)\\s*([A-Za-z]{3}|[$€₽₸£¥])(?:\\s+(?:to|in|в)\\s+([A-Za-z]{3}|[$€₽₸£¥]))?\\s*$",
        Pattern.CASE_INSENSITIVE);
    private static final long RATES_TTL_MS = 6 * 60 * 60 * 1000L;

    private static JSONObject rates;
    private static long ratesTime;

    public static void handle(EditText editText, Editable editable) {
        if (editText == null || editable == null) {
            return;
        }
        final String text = editable.toString();
        if (text.length() < 3 || text.length() > 200 || !text.endsWith("=") || text.indexOf('\n') >= 0) {
            return;
        }
        final String input = text.substring(0, text.length() - 1).trim();
        if (input.isEmpty() || input.contains("=")) {
            return;
        }
        Matcher m = CURRENCY.matcher(input);
        if (m.matches()) {
            convertCurrency(editText, text, input, m);
            return;
        }
        if (!looksLikeMath(input)) {
            return;
        }
        Double result = evaluate(input);
        if (result == null || result.isNaN() || result.isInfinite()) {
            return;
        }
        replace(editText, text, input + " = " + formatNumber(result));
    }

    // ---------------- calculator ----------------

    private static boolean looksLikeMath(String s) {
        boolean hasOperator = false;
        boolean hasDigit = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                hasDigit = true;
            } else if ("+-*/^%×÷:".indexOf(c) >= 0) {
                if (!(c == '-' && i == 0)) {
                    hasOperator = true;
                }
            } else if ("()., ".indexOf(c) < 0) {
                return false;
            }
        }
        return hasDigit && hasOperator;
    }

    public static Double evaluate(String expression) {
        try {
            Parser p = new Parser(expression.replace('×', '*').replace('÷', '/').replace(':', '/').replace(',', '.').replace(" ", ""));
            double v = p.parseExpression();
            if (p.pos != p.s.length()) {
                return null;
            }
            return v;
        } catch (Exception e) {
            return null;
        }
    }

    private static class Parser {
        final String s;
        int pos;

        Parser(String s) {
            this.s = s;
        }

        double parseExpression() {
            double v = parseTerm();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '+') { pos++; v += parseTerm(); }
                else if (c == '-') { pos++; v -= parseTerm(); }
                else break;
            }
            return v;
        }

        double parseTerm() {
            double v = parseFactor();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '*') { pos++; v *= parseFactor(); }
                else if (c == '/') { pos++; v /= parseFactor(); }
                else break;
            }
            return v;
        }

        double parseFactor() {
            double base = parseUnary();
            if (pos < s.length() && s.charAt(pos) == '^') {
                pos++;
                return Math.pow(base, parseFactor());
            }
            return base;
        }

        double parseUnary() {
            if (pos < s.length() && s.charAt(pos) == '-') { pos++; return -parseUnary(); }
            if (pos < s.length() && s.charAt(pos) == '+') { pos++; return parseUnary(); }
            double v = parsePrimary();
            if (pos < s.length() && s.charAt(pos) == '%') { pos++; v /= 100.0; }
            return v;
        }

        double parsePrimary() {
            if (pos < s.length() && s.charAt(pos) == '(') {
                pos++;
                double v = parseExpression();
                if (pos >= s.length() || s.charAt(pos) != ')') {
                    throw new IllegalArgumentException("no )");
                }
                pos++;
                return v;
            }
            int start = pos;
            while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
                pos++;
            }
            if (start == pos) {
                throw new IllegalArgumentException("number expected");
            }
            return Double.parseDouble(s.substring(start, pos));
        }
    }

    // ---------------- currency ----------------

    private static String normalizeCurrency(String c) {
        switch (c) {
            case "$": return "USD";
            case "€": return "EUR";
            case "₽": return "RUB";
            case "₸": return "KZT";
            case "£": return "GBP";
            case "¥": return "JPY";
            default: return c.toUpperCase(Locale.ROOT);
        }
    }

    private static String defaultCurrency() {
        try {
            Currency currency = Currency.getInstance(Locale.getDefault());
            if (currency != null) {
                return currency.getCurrencyCode();
            }
        } catch (Exception ignore) {
        }
        return "USD";
    }

    private static void convertCurrency(EditText editText, String original, String input, Matcher m) {
        final double amount;
        try {
            amount = Double.parseDouble(m.group(1).replace(',', '.'));
        } catch (NumberFormatException e) {
            return;
        }
        final String from = normalizeCurrency(m.group(2));
        final String to = m.group(3) != null ? normalizeCurrency(m.group(3)) : defaultCurrency();
        if (from.equals(to)) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            JSONObject r = loadRates();
            if (r == null || !r.has(from) || !r.has(to)) {
                return;
            }
            try {
                double value = amount / r.getDouble(from) * r.getDouble(to);
                String formatted = formatMoney(value) + " " + to;
                AndroidUtilities.runOnUIThread(() -> replace(editText, original, input + " = " + formatted));
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static synchronized JSONObject loadRates() {
        long now = System.currentTimeMillis();
        if (rates != null && now - ratesTime < RATES_TTL_MS) {
            return rates;
        }
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("kumo_rates", 0);
        try {
            if (rates == null) {
                String cached = prefs.getString("rates", null);
                long cachedTime = prefs.getLong("time", 0);
                if (cached != null) {
                    rates = new JSONObject(cached);
                    ratesTime = cachedTime;
                    if (now - ratesTime < RATES_TTL_MS) {
                        return rates;
                    }
                }
            }
            HttpURLConnection connection = (HttpURLConnection) new URL("https://open.er-api.com/v6/latest/USD").openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            } finally {
                connection.disconnect();
            }
            JSONObject json = new JSONObject(body.toString());
            if ("success".equals(json.optString("result"))) {
                rates = json.getJSONObject("rates");
                ratesTime = now;
                prefs.edit().putString("rates", rates.toString()).putLong("time", now).apply();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return rates;
    }

    // ---------------- output ----------------

    private static void replace(EditText editText, String expected, String result) {
        editText.post(() -> {
            if (!expected.equals(editText.getText().toString())) {
                return; // the user kept typing
            }
            editText.setText(result);
            editText.setSelection(editText.length());
        });
    }

    private static String formatNumber(double value) {
        BigDecimal bd = new BigDecimal(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
        return bd.scale() < 0 ? bd.setScale(0).toPlainString() : bd.toPlainString();
    }

    private static String formatMoney(double value) {
        BigDecimal bd = new BigDecimal(value).setScale(Math.abs(value) >= 1 ? 2 : 6, RoundingMode.HALF_UP).stripTrailingZeros();
        if (bd.scale() < 0) {
            bd = bd.setScale(0);
        }
        String plain = bd.toPlainString();
        int dot = plain.indexOf('.');
        String intPart = dot >= 0 ? plain.substring(0, dot) : plain;
        String frac = dot >= 0 ? plain.substring(dot) : "";
        StringBuilder grouped = new StringBuilder();
        int start = intPart.startsWith("-") ? 1 : 0;
        for (int i = start; i < intPart.length(); i++) {
            if (i > start && (intPart.length() - i) % 3 == 0) {
                grouped.append('\u202F');
            }
            grouped.append(intPart.charAt(i));
        }
        return (start == 1 ? "-" : "") + grouped + frac;
    }
}
