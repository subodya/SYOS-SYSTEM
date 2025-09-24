package com.syos.infrastructure.persistence.repositories;

import com.syos.domain.entities.Customer;
import com.syos.domain.interfaces.ICustomerRepository;
import com.syos.infrastructure.persistence.DatabaseConnection;
import java.sql.*;
import java.util.Optional;

public class CustomerRepositoryImpl implements ICustomerRepository {
    private final DatabaseConnection dbConnection;
    
    public CustomerRepositoryImpl() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    @Override
    public int save(Customer customer) {
        String sql = "INSERT INTO customers (username, email, password_hash, registration_date) VALUES (?, ?, ?, ?)";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, customer.getUsername());
            stmt.setString(2, customer.getEmail());
            stmt.setString(3, customer.getPasswordHash());
            stmt.setTimestamp(4, Timestamp.valueOf(customer.getRegistrationDate()));
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("Creating customer failed, no rows affected.");
            }
            
            ResultSet generatedKeys = stmt.getGeneratedKeys();
            if (generatedKeys.next()) {
                return generatedKeys.getInt(1);
            } else {
                throw new SQLException("Creating customer failed, no ID obtained.");
            }
            
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                throw new RuntimeException("Customer already exists with this username or email", e);
            }
            throw new RuntimeException("Error saving customer: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Optional<Customer> findByUsername(String username) {
        String sql = "SELECT * FROM customers WHERE username = ? AND is_active = TRUE";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToCustomer(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding customer by username: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Optional<Customer> findById(int customerId) {
        String sql = "SELECT * FROM customers WHERE customer_id = ? AND is_active = TRUE";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToCustomer(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding customer by ID: " + e.getMessage(), e);
        }
    }
    
    private Customer mapResultSetToCustomer(ResultSet rs) throws SQLException {
        int customerId = rs.getInt("customer_id");
        String username = rs.getString("username");
        String email = rs.getString("email");
        String passwordHash = rs.getString("password_hash");
        
        return new Customer(customerId, username, email, passwordHash);
    }
}