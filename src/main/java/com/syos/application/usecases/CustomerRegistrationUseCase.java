package com.syos.application.usecases;

import com.syos.domain.entities.Customer;
import com.syos.domain.interfaces.ICustomerRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class CustomerRegistrationUseCase {
    private final ICustomerRepository customerRepository;
    
    public CustomerRegistrationUseCase(ICustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }
    
    public int registerCustomer(String username, String email, String password) {
        // Validate input
        validateRegistrationData(username, email, password);
        
        // Check if username already exists
        if (customerRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        
        // Hash password
        String passwordHash = hashPassword(password);
        
        // Create and save customer
        Customer customer = new Customer(0, username, email, passwordHash);
        return customerRepository.save(customer);
    }
    
    public boolean authenticateCustomer(String username, String password) {
        Optional<Customer> customerOpt = customerRepository.findByUsername(username);
        
        if (customerOpt.isEmpty()) {
            return false;
        }
        
        Customer customer = customerOpt.get();
        String passwordHash = hashPassword(password);
        
        return customer.getPasswordHash().equals(passwordHash);
    }
    
    public Optional<Customer> findCustomerByUsername(String username) {
        return customerRepository.findByUsername(username);
    }
    
    public Optional<Customer> findCustomerById(int customerId) {
        return customerRepository.findById(customerId);
    }
    
    private void validateRegistrationData(String username, String email, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        
        if (username.length() < 3 || username.length() > 50) {
            throw new IllegalArgumentException("Username must be between 3 and 50 characters");
        }
        
        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            throw new IllegalArgumentException("Username can only contain letters, numbers, and underscores");
        }
        
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }
        
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long");
        }
    }
    
    private boolean isValidEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }
    
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}