package com.syos.domain.entities;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;

@DisplayName("Customer Tests")
public class CustomerTest {
    
    @Test
    @DisplayName("Should create customer with all properties")
    public void shouldCreateCustomerWithAllProperties() {
        // Arrange
        int customerId = 1;
        String username = "john_doe";
        String email = "john@example.com";
        String passwordHash = "hashed_password_123";
        
        LocalDateTime beforeCreation = LocalDateTime.now().minusSeconds(1);
        
        // Act
        Customer customer = new Customer(customerId, username, email, passwordHash);
        
        // Assert
        assertEquals(customerId, customer.getCustomerId());
        assertEquals(username, customer.getUsername());
        assertEquals(email, customer.getEmail());
        assertEquals(passwordHash, customer.getPasswordHash());
        
        LocalDateTime afterCreation = LocalDateTime.now().plusSeconds(1);
        assertTrue(customer.getRegistrationDate().isAfter(beforeCreation));
        assertTrue(customer.getRegistrationDate().isBefore(afterCreation));
    }
    
    @Test
    @DisplayName("Should handle various username formats")
    public void shouldHandleVariousUsernameFormats() {
        // Arrange & Act
        Customer customer1 = new Customer(1, "user123", "user1@test.com", "hash1");
        Customer customer2 = new Customer(2, "user_with_underscore", "user2@test.com", "hash2");
        Customer customer3 = new Customer(3, "UserWithMixedCase", "user3@test.com", "hash3");
        
        // Assert
        assertEquals("user123", customer1.getUsername());
        assertEquals("user_with_underscore", customer2.getUsername());
        assertEquals("UserWithMixedCase", customer3.getUsername());
    }
    
    @Test
    @DisplayName("Should handle email formats correctly")
    public void shouldHandleEmailFormatsCorrectly() {
        // Arrange & Act
        Customer customer = new Customer(1, "testuser", "test.email+tag@domain.co.uk", "hash");
        
        // Assert
        assertEquals("test.email+tag@domain.co.uk", customer.getEmail());
    }
}
