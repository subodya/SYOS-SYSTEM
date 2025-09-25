package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.*;

@DisplayName("Bill Tests")
public class BillTest {
    
    private List<BillItem> testBillItems;
    
    @BeforeEach
    void setUp() {
        testBillItems = createSampleBillItems();
    }
    
    @Test
    @DisplayName("Should create bill with correct total calculation")
    public void shouldCreateBillWithCorrectTotalCalculation() {
        // Arrange
        Money discountAmount = new Money(50.00);
        Money cashTendered = new Money(1500.00);
        
        // Act
        Bill bill = new Bill(1, Bill.TransactionType.POS, testBillItems, discountAmount, cashTendered, null);
        
        // Assert
        assertEquals(1, bill.getBillId());
        assertEquals(Bill.TransactionType.POS, bill.getTransactionType());
        assertEquals(2, bill.getItems().size());
        
        // Total should be sum of items minus discount: (850.00 + 380.00) - 50.00 = 1180.00
        Money expectedTotal = new Money(1180.00);
        assertEquals(expectedTotal.getAmount(), bill.getTotalAmount().getAmount());
        
        // Change calculation: 1500.00 - 1180.00 = 320.00
        Money expectedChange = new Money(320.00);
        assertEquals(expectedChange.getAmount(), bill.getChangeAmount().getAmount());
    }
    
    @Test
    @DisplayName("Should have current date and time")
    public void shouldHaveCurrentDateAndTime() {
        // Arrange
        LocalDateTime beforeCreation = LocalDateTime.now().minusSeconds(1);
        
        // Act
        Bill bill = new Bill(1, Bill.TransactionType.WEB, testBillItems, Money.zero(), new Money(1500.00), 123);
        
        // Assert
        LocalDateTime afterCreation = LocalDateTime.now().plusSeconds(1);
        assertTrue(bill.getBillDate().isAfter(beforeCreation));
        assertTrue(bill.getBillDate().isBefore(afterCreation));
    }
    
    @Test
    @DisplayName("Should handle zero discount correctly")
    public void shouldHandleZeroDiscountCorrectly() {
        // Arrange
        Money cashTendered = new Money(1300.00);
        
        // Act
        Bill bill = new Bill(1, Bill.TransactionType.POS, testBillItems, Money.zero(), cashTendered, null);
        
        // Assert
        Money expectedTotal = new Money(1230.00); // 850.00 + 380.00
        assertEquals(expectedTotal.getAmount(), bill.getTotalAmount().getAmount());
        
        Money expectedChange = new Money(70.00); // 1300.00 - 1230.00
        assertEquals(expectedChange.getAmount(), bill.getChangeAmount().getAmount());
    }
    
    @Test
    @DisplayName("Should handle customer ID correctly")
    public void shouldHandleCustomerIdCorrectly() {
        // Arrange
        Integer customerId = 12345;
        
        // Act
        Bill bill = new Bill(1, Bill.TransactionType.WEB, testBillItems, Money.zero(), new Money(1500.00), customerId);
        
        // Assert
        assertEquals(customerId, bill.getCustomerId());
    }
    
    @Test
    @DisplayName("Should create immutable items list")
    public void shouldCreateImmutableItemsList() {
        // Arrange
        Bill bill = new Bill(1, Bill.TransactionType.POS, testBillItems, Money.zero(), new Money(1500.00), null);
        
        // Act
        List<BillItem> returnedItems = bill.getItems();
        
        // Assert
        assertNotSame(testBillItems, returnedItems);
        assertEquals(testBillItems.size(), returnedItems.size());
        
        // Verify we can't modify the original through the returned list
        assertDoesNotThrow(() -> {
            returnedItems.clear(); // This should not affect the original bill
            assertEquals(2, bill.getItems().size()); // Original should still have 2 items
        });
    }
    
    private List<BillItem> createSampleBillItems() {
        List<BillItem> items = new ArrayList<>();
        
        items.add(new BillItem(
                new ItemCode("FOD", "RIC", "0001", "5KG"),
                "Premium Basmati Rice 5kg",
                new Quantity(1),
                new Money(850.00)
        ));
        
        items.add(new BillItem(
                new ItemCode("CLN", "DET", "0001", "1L"),
                "Liquid Detergent 1L",
                new Quantity(1),
                new Money(380.00)
        ));
        
        return items;
    }
}
