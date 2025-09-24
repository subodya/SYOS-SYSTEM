package com.syos.infrastructure.persistence.repositories;

import com.syos.domain.entities.Item;
import com.syos.domain.interfaces.IItemRepository;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.persistence.DatabaseConnection;
import java.sql.*;
import java.util.*;

public class ItemRepositoryImpl implements IItemRepository {
    private final DatabaseConnection dbConnection;
    
    public ItemRepositoryImpl() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    @Override
    public void save(Item item) {
        String sql = "INSERT INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, item.getItemCode().getFullCode());
            stmt.setString(2, item.getItemName());
            stmt.setString(3, item.getCategory());
            stmt.setBigDecimal(4, item.getBasePrice().getAmount());
            stmt.setInt(5, item.getReorderLevel().getValue());
            stmt.setString(6, item.getUnitType());
            stmt.setString(7, buildAttributesJson(item.getItemCode()));
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("Creating item failed, no rows affected.");
            }
            
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                throw new RuntimeException("Item already exists: " + item.getItemCode(), e);
            }
            throw new RuntimeException("Error saving item: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Optional<Item> findByCode(ItemCode itemCode) {
        String sql = "SELECT * FROM items WHERE item_code = ? AND is_active = TRUE";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, itemCode.getFullCode());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToItem(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding item by code: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<Item> findAll() {
        String sql = "SELECT * FROM items WHERE is_active = TRUE ORDER BY item_code";
        List<Item> items = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                items.add(mapResultSetToItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all items: " + e.getMessage(), e);
        }
        
        return items;
    }
    
    @Override
    public List<Item> findByCategory(String category) {
        String sql = "SELECT * FROM items WHERE category_code = ? AND is_active = TRUE ORDER BY item_code";
        List<Item> items = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, category);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                items.add(mapResultSetToItem(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding items by category: " + e.getMessage(), e);
        }
        
        return items;
    }
    
    @Override
    public void update(Item item) {
        String sql = "UPDATE items SET item_name = ?, category_code = ?, base_price = ?, reorder_level = ?, unit_type = ?, updated_date = CURRENT_TIMESTAMP WHERE item_code = ?";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, item.getItemName());
            stmt.setString(2, item.getCategory());
            stmt.setBigDecimal(3, item.getBasePrice().getAmount());
            stmt.setInt(4, item.getReorderLevel().getValue());
            stmt.setString(5, item.getUnitType());
            stmt.setString(6, item.getItemCode().getFullCode());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new RuntimeException("No item found with code: " + item.getItemCode());
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error updating item: " + e.getMessage(), e);
        }
    }
    
    @Override
    public void delete(ItemCode itemCode) {
        String sql = "UPDATE items SET is_active = FALSE, updated_date = CURRENT_TIMESTAMP WHERE item_code = ?";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, itemCode.getFullCode());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new RuntimeException("No item found with code: " + itemCode);
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting item: " + e.getMessage(), e);
        }
    }
    
    private Item mapResultSetToItem(ResultSet rs) throws SQLException {
        ItemCode itemCode = ItemCode.fromString(rs.getString("item_code"));
        String itemName = rs.getString("item_name");
        Money basePrice = new Money(rs.getBigDecimal("base_price"));
        Quantity reorderLevel = new Quantity(rs.getInt("reorder_level"));
        String unitType = rs.getString("unit_type");
        String category = rs.getString("category_code");
        
        return new Item(itemCode, itemName, basePrice, reorderLevel, unitType, category);
    }
    
    private String buildAttributesJson(ItemCode itemCode) {
        // Simple JSON construction for attributes
        return String.format("{\"category\":\"%s\",\"subcategory\":\"%s\",\"attributes\":\"%s\"}", 
                           itemCode.getCategory(), 
                           itemCode.getSubCategory(), 
                           itemCode.getAttributes());
    }
}