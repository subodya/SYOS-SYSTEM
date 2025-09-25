package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;

@DisplayName("BatchItem Tests")
public class BatchItemTest {
    
    private ItemCode testItemCode;
    private LocalDate purchaseDate;
    private LocalDate expiryDate;
    private Quantity testQuantity;
    private Money testCostPrice;
    
    @BeforeEach
    void setUp() {
        testItemCode = new ItemCode("FOD", "VEG", "0001", "1KG");
        purchaseDate = LocalDate.of(2025, 1, 15);
        expiryDate = LocalDate.of(2025, 2, 15);
        testQuantity = new Quantity(100);
        testCostPrice = new Money(50.00);
    }
    
    @Test
    @DisplayName("Should create batch item with all properties")
    public void shouldCreateBatchItemWithAllProperties() {
        // Act
        BatchItem batch = new BatchItem(1, testItemCode, purchaseDate, expiryDate, testQuantity, testCostPrice);
        
        // Assert
        assertEquals(1, batch.getBatchId());
        assertEquals(testItemCode, batch.getItemCode());
        assertEquals(purchaseDate, batch.getPurchaseDate());
        assertEquals(expiryDate, batch.getExpiryDate());
        assertEquals(testQuantity, batch.getQuantity());
        assertEquals(testCostPrice, batch.getCostPrice());
        assertEquals(BatchItem.BatchStatus.STORE, batch.getStatus());
    }
    
    @Test
    @DisplayName("Should identify expired batch correctly")
    public void shouldIdentifyExpiredBatchCorrectly() {
        // Arrange - Create batch that expired yesterday
        LocalDate yesterday = LocalDate.now().minusDays(1);
        BatchItem expiredBatch = new BatchItem(1, testItemCode, LocalDate.now().minusDays(10),
                yesterday, new Quantity(50), new Money(25.00));
        
        BatchItem validBatch = new BatchItem(2, testItemCode, LocalDate.now().minusDays(5),
                LocalDate.now().plusDays(30), new Quantity(50), new Money(25.00));
        
        // Act & Assert
        assertTrue(expiredBatch.isExpired());
        assertFalse(validBatch.isExpired());
    }
    
    @Test
    @DisplayName("Should identify batch expiring soon")
    public void shouldIdentifyBatchExpiringSoon() {
        // Arrange - Create batch expiring in 2 days
        LocalDate soonExpiry = LocalDate.now().plusDays(2);
        BatchItem batch = new BatchItem(1, testItemCode, LocalDate.now().minusDays(5),
                soonExpiry, new Quantity(20), new Money(80.00));
        
        // Act & Assert
        assertTrue(batch.isExpiringSoon(7)); // Within 7 days
        assertFalse(batch.isExpiringSoon(1)); // Not within 1 day
    }
    
    @Test
    @DisplayName("Should reduce quantity correctly")
    public void shouldReduceQuantityCorrectly() {
        // Arrange
        BatchItem batch = new BatchItem(1, testItemCode, purchaseDate, expiryDate, testQuantity, testCostPrice);
        Quantity reduction = new Quantity(30);
        
        // Act
        batch.reduceQuantity(reduction);
        
        // Assert
        assertEquals(70, batch.getQuantity().getValue());
    }
    
    @Test
    @DisplayName("Should update status correctly")
    public void shouldUpdateStatusCorrectly() {
        // Arrange
        BatchItem batch = new BatchItem(1, testItemCode, purchaseDate, null, testQuantity, testCostPrice);
        
        // Act
        batch.updateStatus(BatchItem.BatchStatus.SHELF_POS);
        
        // Assert
        assertEquals(BatchItem.BatchStatus.SHELF_POS, batch.getStatus());
    }
    
    @Test
    @DisplayName("Should handle non-perishable items")
    public void shouldHandleNonPerishableItems() {
        // Arrange - No expiry date
        BatchItem batch = new BatchItem(1, testItemCode, purchaseDate, null, testQuantity, testCostPrice);
        
        // Act & Assert
        assertFalse(batch.isExpired());
        assertFalse(batch.isExpiringSoon(7));
        assertNull(batch.getExpiryDate());
    }
}