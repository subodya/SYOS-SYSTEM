// src/test/java/com/syos/application/services/PaymentStrategyTest.java
package com.syos.application.services;

import com.syos.domain.valueobjects.Money;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Payment Strategy Tests")
public class PaymentStrategyTest {
    
    @Nested
    @DisplayName("Cash Payment Strategy Tests")
    class CashPaymentStrategyTest {
        
        private CashPaymentStrategy cashPaymentStrategy;
        
        @BeforeEach
        void setUp() {
            cashPaymentStrategy = new CashPaymentStrategy();
        }
        
        @Test
        @DisplayName("Should process payment with sufficient cash")
        public void shouldProcessPaymentWithSufficientCash() {
            // Arrange
            Money amount = new Money(100.00);
            Money tendered = new Money(150.00);
            
            // Act
            boolean result = cashPaymentStrategy.processPayment(amount, tendered);
            Money change = cashPaymentStrategy.calculateChange(amount, tendered);
            
            // Assert
            assertTrue(result);
            assertEquals(new Money(50.00).getAmount(), change.getAmount());
        }
        
        @Test
        @DisplayName("Should reject payment with insufficient cash")
        public void shouldRejectPaymentWithInsufficientCash() {
            // Arrange
            Money amount = new Money(100.00);
            Money tendered = new Money(50.00);
            
            // Act
            boolean result = cashPaymentStrategy.processPayment(amount, tendered);
            
            // Assert
            assertFalse(result);
        }
        
        @Test
        @DisplayName("Should throw exception when calculating change for insufficient payment")
        public void shouldThrowExceptionWhenCalculatingChangeForInsufficientPayment() {
            // Arrange
            Money amount = new Money(100.00);
            Money tendered = new Money(50.00);
            
            // Act & Assert
            assertThrows(IllegalArgumentException.class, () -> {
                cashPaymentStrategy.calculateChange(amount, tendered);
            });
        }
        
        @Test
        @DisplayName("Should handle exact payment amount")
        public void shouldHandleExactPaymentAmount() {
            // Arrange
            Money amount = new Money(100.00);
            Money tendered = new Money(100.00);
            
            // Act
            boolean result = cashPaymentStrategy.processPayment(amount, tendered);
            Money change = cashPaymentStrategy.calculateChange(amount, tendered);
            
            // Assert
            assertTrue(result);
            assertEquals(Money.zero().getAmount(), change.getAmount());
        }
    }
    
    @Nested
    @DisplayName("Card Payment Strategy Tests")
    class CardPaymentStrategyTest {
        
        private CardPaymentStrategy cardPaymentStrategy;
        
        @BeforeEach
        void setUp() {
            cardPaymentStrategy = new CardPaymentStrategy();
        }
        
        @Test
        @DisplayName("Should always process card payment successfully")
        public void shouldAlwaysProcessCardPaymentSuccessfully() {
            // Arrange
            Money amount = new Money(100.00);
            Money tendered = new Money(0.00); // Not relevant for card
            
            // Act
            boolean result = cardPaymentStrategy.processPayment(amount, tendered);
            Money change = cardPaymentStrategy.calculateChange(amount, tendered);
            
            // Assert
            assertTrue(result);
            assertEquals(Money.zero().getAmount(), change.getAmount());
        }
        
        @Test
        @DisplayName("Should never return change for card payments")
        public void shouldNeverReturnChangeForCardPayments() {
            // Arrange
            Money amount = new Money(150.75);
            Money tendered = new Money(200.00);
            
            // Act
            Money change = cardPaymentStrategy.calculateChange(amount, tendered);
            
            // Assert
            assertEquals(Money.zero().getAmount(), change.getAmount());
        }
    }
}