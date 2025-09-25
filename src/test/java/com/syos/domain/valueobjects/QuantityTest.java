package com.syos.domain.valueobjects;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Quantity Tests")
public class QuantityTest {
    
    @Test
    @DisplayName("Should create quantity with positive value")
    public void shouldCreateQuantityWithPositiveValue() {
        // Arrange & Act
        Quantity quantity = new Quantity(10);
        
        // Assert
        assertEquals(10, quantity.getValue());
    }
    
    @Test
    @DisplayName("Should add quantities correctly")
    public void shouldAddQuantitiesCorrectly() {
        // Arrange
        Quantity qty1 = new Quantity(5);
        Quantity qty2 = new Quantity(3);
        
        // Act
        Quantity result = qty1.add(qty2);
        
        // Assert
        assertEquals(8, result.getValue());
    }
    
    @Test
    @DisplayName("Should subtract quantities correctly")
    public void shouldSubtractQuantitiesCorrectly() {
        // Arrange
        Quantity qty1 = new Quantity(10);
        Quantity qty2 = new Quantity(3);
        
        // Act
        Quantity result = qty1.subtract(qty2);
        
        // Assert
        assertEquals(7, result.getValue());
    }
    
    @Test
    @DisplayName("Should throw exception for negative quantity")
    public void shouldThrowExceptionForNegativeQuantity() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            new Quantity(-5);
        });
    }
    
    @Test
    @DisplayName("Should throw exception when subtracting larger quantity")
    public void shouldThrowExceptionWhenSubtractingLargerQuantity() {
        // Arrange
        Quantity smaller = new Quantity(3);
        Quantity larger = new Quantity(10);
        
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            smaller.subtract(larger);
        });
    }
    
    @Test
    @DisplayName("Should identify zero quantity correctly")
    public void shouldIdentifyZeroQuantityCorrectly() {
        // Arrange
        Quantity zero = new Quantity(0);
        Quantity nonZero = new Quantity(5);
        
        // Act & Assert
        assertTrue(zero.isZero());
        assertFalse(nonZero.isZero());
        assertEquals(Quantity.zero(), zero);
    }
    
    @Test
    @DisplayName("Should compare quantities correctly")
    public void shouldCompareQuantitiesCorrectly() {
        // Arrange
        Quantity qty1 = new Quantity(5);
        Quantity qty2 = new Quantity(10);
        Quantity qty3 = new Quantity(5);
        
        // Act & Assert
        assertTrue(qty2.isGreaterThan(qty1));
        assertFalse(qty1.isGreaterThan(qty2));
        assertTrue(qty1.isGreaterThanOrEqual(qty3));
        assertTrue(qty2.isGreaterThanOrEqual(qty1));
    }
}