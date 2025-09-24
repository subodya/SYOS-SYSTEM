package com.syos.infrastructure.persistence.repositories;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.IBillRepository;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.persistence.DatabaseConnection;
import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

public class BillRepositoryImpl implements IBillRepository {
    private final DatabaseConnection dbConnection;
    
    public BillRepositoryImpl() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    @Override
    public int save(Bill bill) {
        String billSql = "INSERT INTO bills (bill_date, transaction_type, total_amount, discount_amount, cash_tendered, change_amount, customer_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String itemSql = "INSERT INTO bill_items (bill_id, item_code, item_name, quantity, unit_price, total_price) VALUES (?, ?, ?, ?, ?, ?)";
        
        Connection conn = null;
        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false); // Start transaction
            
            int billId;
            try (PreparedStatement billStmt = conn.prepareStatement(billSql, Statement.RETURN_GENERATED_KEYS)) {
                
                billStmt.setTimestamp(1, Timestamp.valueOf(bill.getBillDate()));
                billStmt.setString(2, bill.getTransactionType().name());
                billStmt.setBigDecimal(3, bill.getTotalAmount().getAmount());
                billStmt.setBigDecimal(4, bill.getDiscountAmount().getAmount());
                billStmt.setBigDecimal(5, bill.getCashTendered().getAmount());
                billStmt.setBigDecimal(6, bill.getChangeAmount().getAmount());
                if (bill.getCustomerId() != null) {
                    billStmt.setInt(7, bill.getCustomerId());
                } else {
                    billStmt.setNull(7, Types.INTEGER);
                }
                
                billStmt.executeUpdate();
                
                ResultSet generatedKeys = billStmt.getGeneratedKeys();
                if (!generatedKeys.next()) {
                    throw new SQLException("Creating bill failed, no ID obtained.");
                }
                billId = generatedKeys.getInt(1);
            }
            
            // Save bill items
            try (PreparedStatement itemStmt = conn.prepareStatement(itemSql)) {
                for (BillItem item : bill.getItems()) {
                    itemStmt.setInt(1, billId);
                    itemStmt.setString(2, item.getItemCode().getFullCode());
                    itemStmt.setString(3, item.getItemName());
                    itemStmt.setInt(4, item.getQuantity().getValue());
                    itemStmt.setBigDecimal(5, item.getUnitPrice().getAmount());
                    itemStmt.setBigDecimal(6, item.getTotalPrice().getAmount());
                    itemStmt.executeUpdate();
                }
            }
            
            conn.commit(); // Commit transaction
            return billId;
            
        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback(); // Rollback on error
                }
            } catch (SQLException rollbackEx) {
                e.addSuppressed(rollbackEx);
            }
            throw new RuntimeException("Error saving bill: " + e.getMessage(), e);
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true); // Reset auto-commit
                }
            } catch (SQLException e) {
                // Log but don't throw
                System.err.println("Warning: Could not reset auto-commit: " + e.getMessage());
            }
        }
    }
    
    @Override
    public List<Bill> findByDate(LocalDate date) {
        String sql = "SELECT * FROM bills WHERE DATE(bill_date) = ? AND is_voided = FALSE ORDER BY bill_date DESC";
        List<Bill> bills = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setDate(1, Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bills.add(mapResultSetToBill(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding bills by date: " + e.getMessage(), e);
        }
        
        return bills;
    }
    
    @Override
    public List<Bill> findByTransactionType(Bill.TransactionType type) {
        String sql = "SELECT * FROM bills WHERE transaction_type = ? AND is_voided = FALSE ORDER BY bill_date DESC";
        List<Bill> bills = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, type.name());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bills.add(mapResultSetToBill(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding bills by transaction type: " + e.getMessage(), e);
        }
        
        return bills;
    }
    
    @Override
    public List<Bill> findAll() {
        String sql = "SELECT * FROM bills WHERE is_voided = FALSE ORDER BY bill_date DESC LIMIT 1000";
        List<Bill> bills = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                bills.add(mapResultSetToBill(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all bills: " + e.getMessage(), e);
        }
        
        return bills;
    }
    
    private Bill mapResultSetToBill(ResultSet rs) throws SQLException {
        int billId = rs.getInt("bill_id");
        Bill.TransactionType transactionType = Bill.TransactionType.valueOf(rs.getString("transaction_type"));
        Money discountAmount = new Money(rs.getBigDecimal("discount_amount"));
        Money cashTendered = new Money(rs.getBigDecimal("cash_tendered"));
        Integer customerId = rs.getObject("customer_id") != null ? rs.getInt("customer_id") : null;
        
        List<BillItem> items = loadBillItems(billId);
        
        return new Bill(billId, transactionType, items, discountAmount, cashTendered, customerId);
    }
    
    private List<BillItem> loadBillItems(int billId) throws SQLException {
        String sql = "SELECT * FROM bill_items WHERE bill_id = ? ORDER BY bill_item_id";
        List<BillItem> items = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setInt(1, billId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                ItemCode itemCode = ItemCode.fromString(rs.getString("item_code"));
                String itemName = rs.getString("item_name");
                Quantity quantity = new Quantity(rs.getInt("quantity"));
                Money unitPrice = new Money(rs.getBigDecimal("unit_price"));
                
                items.add(new BillItem(itemCode, itemName, quantity, unitPrice));
            }
        }
        
        return items;
    }
}