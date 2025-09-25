package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Item Tests")
public class ItemTest {
    
    private ItemCode testItemCode;
    private String testItemName;
    private Money testPrice;
    private Quantity testReorderLevel;
    
    @BeforeEach
    void setUp() {
        testItemCode = new ItemCode("FOD", "RIC", "0001", "5KG");
        testItemName = "Premium Basmati Rice 5kg";
        testPrice = new Money(850.00);
        testReorderLevel = new Quantity(50);
    }
    
    @Test
    @DisplayName("Should create item with all properties")
    public void shouldCreateItemWithAllProperties() {
        // Act
        Item item = new Item(testItemCode, testItemName, testPrice, testReorderLevel, "BAG", "RIC");
        
        // Assert
        assertEquals(testItemCode, item.getItemCode());
        assertEquals(testItemName, item.getItemName());
        assertEquals(testPrice, item.getBasePrice());
        assertEquals(testReorderLevel, item.getReorderLevel());
        assertEquals("BAG", item.getUnitType());
        assertEquals("RIC", item.getCategory());
    }
    
    @Test
    @DisplayName("Should have equality based on item code")
    public void shouldHaveEqualityBasedOnItemCode() {
        // Arrange
        Item item1 = new Item(testItemCode, "Rice 1", new Money(100), new Quantity(50), "BAG", "RIC");
        Item item2 = new Item(testItemCode, "Rice 2", new Money(200), new Quantity(30), "BAG", "RIC");
        
        // Act & Assert
        assertEquals(item1, item2); // Should be equal because same item code
        assertEquals(item1.hashCode(), item2.hashCode());
    }
    
    @Test
    @DisplayName("Should not be equal for different item codes")
    public void shouldNotBeEqualForDifferentItemCodes() {
        // Arrange
        ItemCode differentCode = new ItemCode("FOD", "RIC", "0002", "5KG");
        Item item1 = new Item(testItemCode, testItemName, testPrice, testReorderLevel, "BAG", "RIC");
        Item item2 = new Item(differentCode, testItemName, testPrice, testReorderLevel, "BAG", "RIC");
        
        // Act & Assert
        assertNotEquals(item1, item2);
        assertNotEquals(item1.hashCode(), item2.hashCode());
    }
}