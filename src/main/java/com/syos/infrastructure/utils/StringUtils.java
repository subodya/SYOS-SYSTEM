package com.syos.infrastructure.utils;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.Collection;
import java.util.regex.Pattern;

/**
 * String utility class with comprehensive string manipulation methods
 * Thread-safe static utility methods for common string operations
 */
public final class StringUtils {
    
    // Common patterns for validation
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
    private static final Pattern NUMERIC_PATTERN = Pattern.compile("^-?\\d+(\\.\\d+)?$");
    private static final Pattern ALPHANUMERIC_PATTERN = Pattern.compile("^[a-zA-Z0-9]+$");
    
    // Private constructor to prevent instantiation
    private StringUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
    
    // ============================================================================
    // NULL AND EMPTY HANDLING
    // ============================================================================
    
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }
    
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }
    
    public static boolean isBlank(String str) {
        return str == null || str.trim().length() == 0;
    }
    
    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }
    
    public static String nullToEmpty(String str) {
        return str == null ? "" : str;
    }
    
    public static String emptyToNull(String str) {
        return isEmpty(str) ? null : str;
    }
    
    // ============================================================================
    // STRING FORMATTING
    // ============================================================================
    
    public static String capitalize(String str) {
        if (isEmpty(str)) return str;
        if (str.length() == 1) return str.toUpperCase();
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
    
    public static String capitalizeWords(String str) {
        if (isEmpty(str)) return str;
        
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        
        for (char c : str.toCharArray()) {
            if (Character.isWhitespace(c)) {
                result.append(c);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(Character.toLowerCase(c));
            }
        }
        return result.toString();
    }
    
    public static String truncate(String str, int maxLength) {
        if (str == null) return null;
        if (maxLength < 0) return str;
        if (str.length() <= maxLength) return str;
        if (maxLength <= 3) return str.substring(0, maxLength);
        return str.substring(0, maxLength - 3) + "...";
    }
    
    public static String padLeft(String str, int length, char padChar) {
        if (str == null) str = "";
        if (str.length() >= length) return str;
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length - str.length(); i++) {
            sb.append(padChar);
        }
        sb.append(str);
        return sb.toString();
    }
    
    public static String padRight(String str, int length, char padChar) {
        if (str == null) str = "";
        if (str.length() >= length) return str;
        
        StringBuilder sb = new StringBuilder(str);
        while (sb.length() < length) {
            sb.append(padChar);
        }
        return sb.toString();
    }
    
    public static String repeat(String str, int times) {
        if (str == null || times <= 0) return "";
        if (times == 1) return str;
        
        StringBuilder sb = new StringBuilder(str.length() * times);
        for (int i = 0; i < times; i++) {
            sb.append(str);
        }
        return sb.toString();
    }
    
    // ============================================================================
    // WHITESPACE HANDLING
    // ============================================================================
    
    public static String removeWhitespace(String str) {
        if (str == null) return null;
        return str.replaceAll("\\s+", "");
    }
    
    public static String normalizeWhitespace(String str) {
        if (str == null) return null;
        return str.replaceAll("\\s+", " ").trim();
    }
    
    public static String trimToEmpty(String str) {
        return str == null ? "" : str.trim();
    }
    
    public static String trimToNull(String str) {
        String trimmed = trimToEmpty(str);
        return trimmed.isEmpty() ? null : trimmed;
    }
    
    // ============================================================================
    // VALIDATION METHODS
    // ============================================================================
    
    public static boolean isNumeric(String str) {
        if (isEmpty(str)) return false;
        return NUMERIC_PATTERN.matcher(str).matches();
    }
    
    public static boolean isAlphanumeric(String str) {
        if (isEmpty(str)) return false;
        return ALPHANUMERIC_PATTERN.matcher(str).matches();
    }
    
    public static boolean isValidEmail(String email) {
        if (isEmpty(email)) return false;
        return EMAIL_PATTERN.matcher(email).matches();
    }
    
    public static boolean isInteger(String str) {
        if (isEmpty(str)) return false;
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    public static boolean isDecimal(String str) {
        if (isEmpty(str)) return false;
        try {
            new BigDecimal(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    // ============================================================================
    // BUSINESS SPECIFIC FORMATTING
    // ============================================================================
    
    public static String formatMoney(BigDecimal amount) {
        if (amount == null) return "Rs. 0.00";
        DecimalFormat df = new DecimalFormat("#,##0.00");
        return "Rs. " + df.format(amount);
    }
    
    public static String formatMoney(double amount) {
        return formatMoney(new BigDecimal(amount));
    }
    
    public static String formatItemCode(String category, String subCategory, String itemId, String attributes) {
        StringBuilder code = new StringBuilder();
        code.append(nullToEmpty(category).toUpperCase()).append("-")
            .append(nullToEmpty(subCategory).toUpperCase()).append("-")
            .append(nullToEmpty(itemId));
        
        if (isNotEmpty(attributes)) {
            code.append("-").append(attributes.toUpperCase());
        }
        return code.toString();
    }
    
    public static String[] splitItemCode(String itemCode) {
        if (isEmpty(itemCode)) return new String[0];
        return itemCode.split("-");
    }
    
    public static String formatQuantity(int quantity) {
        if (quantity < 1000) return String.valueOf(quantity);
        return String.format("%,d", quantity);
    }
    
    // ============================================================================
    // REPORT AND TABLE FORMATTING
    // ============================================================================
    
    public static String generateReportHeader(String title, int width) {
        if (width < title.length() + 4) {
            width = title.length() + 4;
        }
        
        StringBuilder header = new StringBuilder();
        header.append(repeat("=", width)).append("\n");
        
        int padding = (width - title.length()) / 2;
        header.append(repeat(" ", padding)).append(title);
        if ((width - title.length()) % 2 == 1) {
            header.append(" ");
        }
        header.append(repeat(" ", padding)).append("\n");
        header.append(repeat("=", width)).append("\n");
        
        return header.toString();
    }
    
    public static String generateTableSeparator(int width) {
        return repeat("-", width);
    }
    
    public static String generateTableRow(String... columns) {
        return String.join(" | ", columns);
    }
    
    public static String formatTableCell(String content, int width, boolean rightAlign) {
        if (content == null) content = "";
        
        if (content.length() > width) {
            content = truncate(content, width);
        }
        
        if (rightAlign) {
            return padLeft(content, width, ' ');
        } else {
            return padRight(content, width, ' ');
        }
    }
    
    // ============================================================================
    // ARRAY AND COLLECTION UTILITIES
    // ============================================================================
    
    public static String join(Collection<?> collection, String separator) {
        if (collection == null || collection.isEmpty()) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        
        for (Object item : collection) {
            if (!first) {
                sb.append(separator);
            }
            sb.append(item);
            first = false;
        }
        
        return sb.toString();
    }
    
    public static String join(Object[] array, String separator) {
        if (array == null || array.length == 0) {
            return "";
        }
        return join(Arrays.asList(array), separator);
    }
    
    // ============================================================================
    // SAFE OPERATIONS
    // ============================================================================
    
    public static String safeToString(Object obj) {
        return obj == null ? "" : obj.toString();
    }
    
    public static String safeSubstring(String str, int start, int end) {
        if (str == null) return null;
        if (start < 0) start = 0;
        if (end > str.length()) end = str.length();
        if (start >= end) return "";
        return str.substring(start, end);
    }
    
    public static String safeSubstring(String str, int start) {
        if (str == null) return null;
        if (start < 0) start = 0;
        if (start >= str.length()) return "";
        return str.substring(start);
    }
    
    // ============================================================================
    // CONVERSION UTILITIES
    // ============================================================================
    
    public static Integer safeParseInt(String str) {
        if (isEmpty(str)) return null;
        try {
            return Integer.parseInt(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    public static Double safeParseDouble(String str) {
        if (isEmpty(str)) return null;
        try {
            return Double.parseDouble(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    public static BigDecimal safeParseBigDecimal(String str) {
        if (isEmpty(str)) return null;
        try {
            return new BigDecimal(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}