package com.syos.infrastructure.utils;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.regex.Pattern;

public class ValidationUtils {
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$"
    );
    
    private static final Pattern ITEM_CODE_PATTERN = Pattern.compile(
        "^[A-Z]{3}-[A-Z]{3}-[0-9]{4}(-[A-Z0-9]{1,10})?$"
    );
    
    private static final Pattern USERNAME_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_]{3,50}$"
    );
    
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }
    
    public static boolean isValidItemCode(String itemCode) {
        return itemCode != null && ITEM_CODE_PATTERN.matcher(itemCode).matches();
    }
    
    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }
    
    public static boolean isPositiveNumber(BigDecimal number) {
        return number != null && number.compareTo(BigDecimal.ZERO) > 0;
    }
    
    public static boolean isNonNegativeNumber(BigDecimal number) {
        return number != null && number.compareTo(BigDecimal.ZERO) >= 0;
    }
    
    public static boolean isPositiveInteger(Integer number) {
        return number != null && number > 0;
    }
    
    public static boolean isNonNegativeInteger(Integer number) {
        return number != null && number >= 0;
    }
    
    public static boolean isValidDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) return false;
        return !startDate.isAfter(endDate);
    }
    
    public static boolean isFutureDate(LocalDate date) {
        return date != null && date.isAfter(LocalDate.now());
    }
    
    public static boolean isPastDate(LocalDate date) {
        return date != null && date.isBefore(LocalDate.now());
    }
    
    public static boolean isValidQuantity(Integer quantity) {
        return quantity != null && quantity > 0 && quantity <= 10000; // Reasonable upper limit
    }
    
    public static boolean isValidPrice(BigDecimal price) {
        return price != null && 
               price.compareTo(BigDecimal.ZERO) > 0 && 
               price.compareTo(new BigDecimal("1000000")) <= 0; // Reasonable upper limit
    }
    
    public static boolean isValidDiscountAmount(BigDecimal discount, BigDecimal total) {
        return discount != null && 
               total != null &&
               discount.compareTo(BigDecimal.ZERO) >= 0 && 
               discount.compareTo(total) <= 0;
    }
    
    public static String validateAndNormalizeItemCode(String itemCode) {
        if (StringUtils.isEmpty(itemCode)) {
            throw new IllegalArgumentException("Item code cannot be empty");
        }
        
        String normalized = itemCode.toUpperCase().trim();
        if (!isValidItemCode(normalized)) {
            throw new IllegalArgumentException("Invalid item code format: " + itemCode);
        }
        
        return normalized;
    }
    
    public static String validateAndNormalizeEmail(String email) {
        if (StringUtils.isEmpty(email)) {
            throw new IllegalArgumentException("Email cannot be empty");
        }
        
        String normalized = email.toLowerCase().trim();
        if (!isValidEmail(normalized)) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
        
        return normalized;
    }
    
    public static String validateAndNormalizeUsername(String username) {
        if (StringUtils.isEmpty(username)) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        
        String normalized = username.toLowerCase().trim();
        if (!isValidUsername(normalized)) {
            throw new IllegalArgumentException("Invalid username format: " + username);
        }
        
        return normalized;
    }
    
    public static BigDecimal validateAndNormalizePrice(String priceStr) {
        if (StringUtils.isEmpty(priceStr)) {
            throw new IllegalArgumentException("Price cannot be empty");
        }
        
        try {
            BigDecimal price = new BigDecimal(priceStr.trim());
            if (!isValidPrice(price)) {
                throw new IllegalArgumentException("Invalid price value: " + priceStr);
            }
            return price.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid price format: " + priceStr, e);
        }
    }
    
    public static Integer validateAndNormalizeQuantity(String quantityStr) {
        if (StringUtils.isEmpty(quantityStr)) {
            throw new IllegalArgumentException("Quantity cannot be empty");
        }
        
        try {
            Integer quantity = Integer.parseInt(quantityStr.trim());
            if (!isValidQuantity(quantity)) {
                throw new IllegalArgumentException("Invalid quantity value: " + quantityStr);
            }
            return quantity;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid quantity format: " + quantityStr, e);
        }
    }
    
    public static LocalDate validateAndNormalizeDate(String dateStr) {
        if (StringUtils.isEmpty(dateStr)) {
            return null;
        }
        
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid date format: " + dateStr + ". Expected: yyyy-MM-dd", e);
        }
    }
}