package com.syos.domain.valueobjects;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;

@DisplayName("Money Tests")
public class MoneyTest {
    
    @Test
    @DisplayName("Should create money with correct amount")
    public void shouldCreateMoneyWithCorrectAmount() {
        // Arrange & Act
        Money money = new Money(100.50);
        
        // Assert
        assertEquals(0, money.getAmount().compareTo(new BigDecimal("100.50")));
    }
    
    @Test
    @DisplayName("Should add money correctly")
    public void shouldAddMoneyCorrectly() {
        // Arrange
        Money money1 = new Money(100.50);
        Money money2 = new Money(50.25);
        
        // Act
        Money result = money1.add(money2);
        
        // Assert
        assertEquals(0, result.getAmount().compareTo(new BigDecimal("150.75")));
    }
    
    @Test
    @DisplayName("Should subtract money correctly")
    public void shouldSubtractMoneyCorrectly() {
        // Arrange
        Money money1 = new Money(100.50);
        Money money2 = new Money(50.25);
        
        // Act
        Money result = money1.subtract(money2);
        
        // Assert
        assertEquals(0, result.getAmount().compareTo(new BigDecimal("50.25")));
    }
    
    @Test
    @DisplayName("Should multiply money by quantity")
    public void shouldMultiplyMoneyByQuantity() {
        // Arrange
        Money unitPrice = new Money(25.50);
        int quantity = 3;
        
        // Act
        Money total = unitPrice.multiply(quantity);
        
        // Assert
        assertEquals(0, total.getAmount().compareTo(new BigDecimal("76.50")));
    }
    
    @Test
    @DisplayName("Should compare money amounts correctly")
    public void shouldCompareMoneyAmountsCorrectly() {
        // Arrange
        Money smaller = new Money(50.00);
        Money larger = new Money(100.00);
        Money equal = new Money(50.00);
        
        // Act & Assert
        assertTrue(larger.isGreaterThanOrEqual(smaller));
        assertTrue(smaller.isLessThan(larger));
        assertFalse(smaller.isGreaterThanOrEqual(larger));
        assertTrue(smaller.isGreaterThanOrEqual(equal));
    }
    
    @Test
    @DisplayName("Should throw exception for null amount")
    public void shouldThrowExceptionForNullAmount() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            new Money((BigDecimal) null);
        });
    }
    
    @Test
    @DisplayName("Should handle zero money correctly")
    public void shouldHandleZeroMoneyCorrectly() {
        // Arrange & Act
        Money zero = Money.zero();
        Money other = new Money(10.00);
        
        // Assert
        assertEquals(0, zero.getAmount().compareTo(BigDecimal.ZERO));
        assertTrue(other.isGreaterThanOrEqual(zero));
        assertFalse(zero.isGreaterThanOrEqual(other));
    }
}