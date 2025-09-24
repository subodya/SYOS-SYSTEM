package com.syos.domain.entities;

public class Category {
    private final String categoryCode;
    private final String categoryName;
    private final String parentCategory;
    private final String description;
    
    public Category(String categoryCode, String categoryName, String parentCategory, String description) {
        this.categoryCode = categoryCode;
        this.categoryName = categoryName;
        this.parentCategory = parentCategory;
        this.description = description;
    }
    
    public boolean isSubCategory() {
        return parentCategory != null;
    }
    
    // Getters
    public String getCategoryCode() { return categoryCode; }
    public String getCategoryName() { return categoryName; }
    public String getParentCategory() { return parentCategory; }
    public String getDescription() { return description; }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Category category = (Category) obj;
        return categoryCode.equals(category.categoryCode);
    }
    
    @Override
    public int hashCode() {
        return categoryCode.hashCode();
    }
}