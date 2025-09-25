package com.syos.domain.valueobjects;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ItemCode Tests")
public class ItemCodeTest {
    
    @Test
    @DisplayName("Should create valid item code with all components")
    public void shouldCreateValidItemCodeWithAllComponents() {
        // Arrange
        String category = "FOD";
        String subCategory = "RIC";
        String itemId = "0001";
        String attributes = "5KG";
        
        // Act
        ItemCode itemCode = new ItemCode(category, subCategory, itemId, attributes);
        
        // Assert
        assertEquals("FOD-RIC-0001-5KG", itemCode.getFullCode());
        assertEquals("FOD", itemCode.getCategory());
        assertEquals("RIC", itemCode.getSubCategory());
        assertEquals("0001", itemCode.getItemId());
        assertEquals("5KG", itemCode.getAttributes());
    }
    
    @Test
    @DisplayName("Should create item code without attributes")
    public void shouldCreateItemCodeWithoutAttributes() {
        // Arrange & Act
        ItemCode itemCode = new ItemCode("PAP", "STA", "0001", null);
        
        // Assert
        assertEquals("PAP-STA-0001", itemCode.getFullCode());
        assertEquals("", itemCode.getAttributes());
    }
    
    @Test
    @DisplayName("Should parse item code from string correctly")
    public void shouldParseItemCodeFromString() {
        // Arrange
        String codeString = "CLN-DET-0002-1L";
        
        // Act
        ItemCode itemCode = ItemCode.fromString(codeString);
        
        // Assert
        assertEquals("CLN", itemCode.getCategory());
        assertEquals("DET", itemCode.getSubCategory());
        assertEquals("0002", itemCode.getItemId());
        assertEquals("1L", itemCode.getAttributes());
    }
    
    @Test
    @DisplayName("Should throw exception for invalid item code format")
    public void shouldThrowExceptionForInvalidFormat() {
        // Arrange
        String invalidCode = "FOD-RIC"; // Missing item ID
        
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            ItemCode.fromString(invalidCode);
        });
    }
    
    @Test
    @DisplayName("Should throw exception for null category")
    public void shouldThrowExceptionForNullCategory() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            new ItemCode(null, "RIC", "0001", "5KG");
        });
    }
    
    @Test
    @DisplayName("Should have proper equals and hashCode implementation")
    public void shouldHaveProperEqualsAndHashCode() {
        // Arrange
        ItemCode code1 = new ItemCode("FOD", "RIC", "0001", "5KG");
        ItemCode code2 = new ItemCode("FOD", "RIC", "0001", "5KG");
        ItemCode code3 = new ItemCode("FOD", "RIC", "0002", "5KG");
        
        // Assert
        assertEquals(code1, code2);
        assertEquals(code1.hashCode(), code2.hashCode());
        assertNotEquals(code1, code3);
        assertNotEquals(code1.hashCode(), code3.hashCode());
    }
}
