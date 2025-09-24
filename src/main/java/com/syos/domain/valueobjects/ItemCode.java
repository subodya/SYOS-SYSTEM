package com.syos.domain.valueobjects;

public class ItemCode {
    private final String category;
    private final String subCategory;
    private final String itemId;
    private final String attributes;
    private final String fullCode;
    
    public ItemCode(String category, String subCategory, String itemId, String attributes) {
        if (category == null || subCategory == null || itemId == null) {
            throw new IllegalArgumentException("Category, subcategory, and itemId cannot be null");
        }
        this.category = category.toUpperCase();
        this.subCategory = subCategory.toUpperCase();
        this.itemId = itemId;
        this.attributes = attributes != null ? attributes.toUpperCase() : "";
        this.fullCode = buildFullCode();
    }
    
    private String buildFullCode() {
        StringBuilder code = new StringBuilder();
        code.append(category).append("-")
            .append(subCategory).append("-")
            .append(itemId);
        if (!attributes.isEmpty()) {
            code.append("-").append(attributes);
        }
        return code.toString();
    }
    
    public static ItemCode fromString(String codeString) {
        String[] parts = codeString.split("-");
        if (parts.length < 3) {
            throw new IllegalArgumentException("Invalid item code format");
        }
        String attributes = parts.length > 3 ? parts[3] : "";
        return new ItemCode(parts[0], parts[1], parts[2], attributes);
    }
    
    // Getters
    public String getFullCode() { return fullCode; }
    public String getCategory() { return category; }
    public String getSubCategory() { return subCategory; }
    public String getItemId() { return itemId; }
    public String getAttributes() { return attributes; }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ItemCode itemCode = (ItemCode) obj;
        return fullCode.equals(itemCode.fullCode);
    }
    
    @Override
    public int hashCode() {
        return fullCode.hashCode();
    }
    
    @Override
    public String toString() {
        return fullCode;
    }
}