package com.syos.domain.entities;

import java.time.LocalDateTime;

public class Customer {
    private final int customerId;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final LocalDateTime registrationDate;
    
    public Customer(int customerId, String username, String email, String passwordHash) {
        this.customerId = customerId;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.registrationDate = LocalDateTime.now();
    }
    
    // Getters
    public int getCustomerId() { return customerId; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }
}