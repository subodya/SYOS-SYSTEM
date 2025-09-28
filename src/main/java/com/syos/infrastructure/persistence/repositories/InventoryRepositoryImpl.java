package com.syos.infrastructure.persistence.repositories;

import com.syos.domain.entities.BatchItem;
import com.syos.domain.interfaces.IInventoryRepository;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.persistence.DatabaseConnection;
import com.syos.application.services.EnhancedManualShelvingService;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.sql.Date;

public class InventoryRepositoryImpl implements IInventoryRepository {
    private final DatabaseConnection dbConnection;
    private EnhancedManualShelvingService shelvingService;
    
    public InventoryRepositoryImpl() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    // Set the shelving service for automatic reshelving
    public void setShelvingService(EnhancedManualShelvingService shelvingService) {
        this.shelvingService = shelvingService;
    }
    
    @Override
    public void saveBatch(BatchItem batch) {
        String sql = "INSERT INTO store_inventory (item_code, purchase_date, expiry_date, quantity, cost_price, status) VALUES (?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, batch.getItemCode().getFullCode());
            stmt.setDate(2, Date.valueOf(batch.getPurchaseDate()));
            stmt.setDate(3, batch.getExpiryDate() != null ? Date.valueOf(batch.getExpiryDate()) : null);
            stmt.setInt(4, batch.getQuantity().getValue());
            stmt.setBigDecimal(5, batch.getCostPrice().getAmount());
            stmt.setString(6, "STORE"); // Always save as STORE initially
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("Inventory batch saved to store. Quantity: " + batch.getQuantity());
                
                // Trigger automatic reshelving if service is available
                if (shelvingService != null) {
                    shelvingService.performAutomaticReshelving(batch.getItemCode());
                } else {
                    System.out.println("Note: Automatic reshelving not available. Use manual reshelving menu.");
                }
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error saving batch: " + e.getMessage(), e);
        }
    }
    
   


    
    @Override
    public List<BatchItem> findByItemCode(ItemCode itemCode) {
        String sql = "SELECT * FROM store_inventory WHERE item_code = ? AND quantity > 0 ORDER BY " +
                    "CASE WHEN expiry_date IS NOT NULL AND expiry_date <= DATE_ADD(CURDATE(), INTERVAL 7 DAY) " +
                    "THEN expiry_date ELSE purchase_date END ASC";
        List<BatchItem> batches = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, itemCode.getFullCode());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                batches.add(mapResultSetToBatchItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding batches by item code: " + e.getMessage(), e);
        }
        
        return batches;
    }
    
    @Override
    public List<BatchItem> findByStatus(BatchItem.BatchStatus status) {
        String sql = "SELECT * FROM store_inventory WHERE status = ? AND quantity > 0 ORDER BY expiry_date ASC, purchase_date ASC";
        List<BatchItem> batches = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, status.name());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                batches.add(mapResultSetToBatchItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding batches by status: " + e.getMessage(), e);
        }
        
        return batches;
    }
    
    @Override
    public void updateBatch(BatchItem batch) {
        String sql = "UPDATE store_inventory SET quantity = ?, status = ?, updated_date = CURRENT_TIMESTAMP WHERE batch_id = ?";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setInt(1, batch.getQuantity().getValue());
            stmt.setString(2, batch.getStatus().name());
            stmt.setInt(3, batch.getBatchId());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new RuntimeException("No batch found with ID: " + batch.getBatchId());
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error updating batch: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Quantity getTotalQuantityInStore(ItemCode itemCode) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) as total FROM store_inventory " +
                    "WHERE item_code = ? AND status = 'STORE' AND quantity > 0";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, itemCode.getFullCode());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                int total = rs.getInt("total");
                return new Quantity(total);
            }
            return Quantity.zero();
        } catch (SQLException e) {
            throw new RuntimeException("Error getting total store quantity: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Quantity getTotalQuantityOnShelf(ItemCode itemCode, BatchItem.BatchStatus shelfType) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) as total FROM store_inventory " +
                    "WHERE item_code = ? AND status = ? AND quantity > 0";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, itemCode.getFullCode());
            stmt.setString(2, shelfType.name());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                int total = rs.getInt("total");
                return new Quantity(total);
            }
            return Quantity.zero();
        } catch (SQLException e) {
            throw new RuntimeException("Error getting total shelf quantity: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<BatchItem> findExpiredBatches() {
        String sql = "SELECT * FROM store_inventory WHERE expiry_date < CURDATE() " +
                    "AND status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') AND quantity > 0";
        List<BatchItem> expired = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                expired.add(mapResultSetToBatchItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding expired batches: " + e.getMessage(), e);
        }
        
        return expired;
    }
    
    @Override
    public List<BatchItem> findBatchesNeedingReorder() {
        String sql = """
            SELECT si.* FROM store_inventory si 
            JOIN items i ON si.item_code = i.item_code 
            WHERE si.status IN ('SHELF_POS', 'SHELF_WEB') 
            AND si.quantity > 0
            GROUP BY si.item_code 
            HAVING SUM(si.quantity) < MAX(i.reorder_level)
            ORDER BY si.item_code
            """;
        List<BatchItem> needReorder = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                needReorder.add(mapResultSetToBatchItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding batches needing reorder: " + e.getMessage(), e);
        }
        
        return needReorder;
    }
    
    private BatchItem mapResultSetToBatchItem(ResultSet rs) throws SQLException {
        int batchId = rs.getInt("batch_id");
        ItemCode itemCode = ItemCode.fromString(rs.getString("item_code"));
        LocalDate purchaseDate = rs.getDate("purchase_date").toLocalDate();
        Date expiryDateSql = rs.getDate("expiry_date");
        LocalDate expiryDate = expiryDateSql != null ? expiryDateSql.toLocalDate() : null;
        Quantity quantity = new Quantity(rs.getInt("quantity"));
        Money costPrice = new Money(rs.getBigDecimal("cost_price"));
        BatchItem.BatchStatus status = BatchItem.BatchStatus.valueOf(rs.getString("status"));
        
        BatchItem batch = new BatchItem(batchId, itemCode, purchaseDate, expiryDate, quantity, costPrice);
        batch.updateStatus(status);
        return batch;
    }
}