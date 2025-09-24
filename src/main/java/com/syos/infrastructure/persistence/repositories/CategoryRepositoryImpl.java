package com.syos.infrastructure.persistence.repositories;

import com.syos.domain.entities.Category;
import com.syos.domain.interfaces.ICategoryRepository;
import com.syos.infrastructure.persistence.DatabaseConnection;
import java.sql.*;
import java.util.*;

public class CategoryRepositoryImpl implements ICategoryRepository {
    private final DatabaseConnection dbConnection;
    
    public CategoryRepositoryImpl() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    @Override
    public void save(Category category) {
        String sql = "INSERT INTO categories (category_code, category_name, parent_category, description) VALUES (?, ?, ?, ?)";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, category.getCategoryCode());
            stmt.setString(2, category.getCategoryName());
            stmt.setString(3, category.getParentCategory());
            stmt.setString(4, category.getDescription());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("Creating category failed, no rows affected.");
            }
            
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                throw new RuntimeException("Category already exists: " + category.getCategoryCode(), e);
            }
            throw new RuntimeException("Error saving category: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Optional<Category> findByCode(String categoryCode) {
        String sql = "SELECT * FROM categories WHERE category_code = ?";
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, categoryCode);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToCategory(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error finding category by code: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<Category> findAll() {
        String sql = "SELECT * FROM categories ORDER BY category_code";
        List<Category> categories = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                categories.add(mapResultSetToCategory(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all categories: " + e.getMessage(), e);
        }
        
        return categories;
    }
    
    @Override
    public List<Category> findByParent(String parentCategoryCode) {
        String sql = "SELECT * FROM categories WHERE parent_category = ? ORDER BY category_code";
        List<Category> categories = new ArrayList<>();
        
        try (PreparedStatement stmt = dbConnection.getConnection().prepareStatement(sql)) {
            stmt.setString(1, parentCategoryCode);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                categories.add(mapResultSetToCategory(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding categories by parent: " + e.getMessage(), e);
        }
        
        return categories;
    }
    
    @Override
    public List<Category> findRootCategories() {
        String sql = "SELECT * FROM categories WHERE parent_category IS NULL ORDER BY category_code";
        List<Category> categories = new ArrayList<>();
        
        try (Statement stmt = dbConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                categories.add(mapResultSetToCategory(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding root categories: " + e.getMessage(), e);
        }
        
        return categories;
    }
    
    private Category mapResultSetToCategory(ResultSet rs) throws SQLException {
        String categoryCode = rs.getString("category_code");
        String categoryName = rs.getString("category_name");
        String parentCategory = rs.getString("parent_category");
        String description = rs.getString("description");
        
        return new Category(categoryCode, categoryName, parentCategory, description);
    }
}