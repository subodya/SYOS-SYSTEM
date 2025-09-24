package com.syos.application.dto;

import com.syos.domain.valueobjects.Money;
import com.syos.domain.valueobjects.Quantity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ReportDto {
    
    public static class DailySalesReportDto {
        private final LocalDate reportDate;
        private final List<SalesItemDto> salesItems;
        private final Money totalRevenue;
        private final int totalBills;
        private final Map<String, TransactionSummaryDto> transactionSummaries;
        
        public DailySalesReportDto(LocalDate reportDate, List<SalesItemDto> salesItems, 
                                  Money totalRevenue, int totalBills, 
                                  Map<String, TransactionSummaryDto> transactionSummaries) {
            this.reportDate = reportDate;
            this.salesItems = salesItems;
            this.totalRevenue = totalRevenue;
            this.totalBills = totalBills;
            this.transactionSummaries = transactionSummaries;
        }
        
        // Getters
        public LocalDate getReportDate() { return reportDate; }
        public List<SalesItemDto> getSalesItems() { return salesItems; }
        public Money getTotalRevenue() { return totalRevenue; }
        public int getTotalBills() { return totalBills; }
        public Map<String, TransactionSummaryDto> getTransactionSummaries() { return transactionSummaries; }
    }
    
    public static class SalesItemDto {
        private final String itemCode;
        private final String itemName;
        private final Quantity totalQuantity;
        private final Money totalRevenue;
        
        public SalesItemDto(String itemCode, String itemName, Quantity totalQuantity, Money totalRevenue) {
            this.itemCode = itemCode;
            this.itemName = itemName;
            this.totalQuantity = totalQuantity;
            this.totalRevenue = totalRevenue;
        }
        
        // Getters
        public String getItemCode() { return itemCode; }
        public String getItemName() { return itemName; }
        public Quantity getTotalQuantity() { return totalQuantity; }
        public Money getTotalRevenue() { return totalRevenue; }
    }
    
    public static class TransactionSummaryDto {
        private final String transactionType;
        private final int count;
        private final Money revenue;
        
        public TransactionSummaryDto(String transactionType, int count, Money revenue) {
            this.transactionType = transactionType;
            this.count = count;
            this.revenue = revenue;
        }
        
        // Getters
        public String getTransactionType() { return transactionType; }
        public int getCount() { return count; }
        public Money getRevenue() { return revenue; }
    }
    
    public static class StockReportDto {
        private final LocalDateTime reportDate;
        private final List<StockItemDto> stockItems;
        private final List<BatchStockDto> batchDetails;
        
        public StockReportDto(LocalDateTime reportDate, List<StockItemDto> stockItems, 
                             List<BatchStockDto> batchDetails) {
            this.reportDate = reportDate;
            this.stockItems = stockItems;
            this.batchDetails = batchDetails;
        }
        
        // Getters
        public LocalDateTime getReportDate() { return reportDate; }
        public List<StockItemDto> getStockItems() { return stockItems; }
        public List<BatchStockDto> getBatchDetails() { return batchDetails; }
    }
    
    public static class StockItemDto {
        private final String itemCode;
        private final String itemName;
        private final Quantity storeQuantity;
        private final Quantity posShelfQuantity;
        private final Quantity webShelfQuantity;
        private final Quantity totalQuantity;
        
        public StockItemDto(String itemCode, String itemName, Quantity storeQuantity, 
                           Quantity posShelfQuantity, Quantity webShelfQuantity) {
            this.itemCode = itemCode;
            this.itemName = itemName;
            this.storeQuantity = storeQuantity;
            this.posShelfQuantity = posShelfQuantity;
            this.webShelfQuantity = webShelfQuantity;
            this.totalQuantity = storeQuantity.add(posShelfQuantity).add(webShelfQuantity);
        }
        
        // Getters
        public String getItemCode() { return itemCode; }
        public String getItemName() { return itemName; }
        public Quantity getStoreQuantity() { return storeQuantity; }
        public Quantity getPosShelfQuantity() { return posShelfQuantity; }
        public Quantity getWebShelfQuantity() { return webShelfQuantity; }
        public Quantity getTotalQuantity() { return totalQuantity; }
    }
    
    public static class BatchStockDto {
        private final int batchId;
        private final String itemCode;
        private final LocalDate purchaseDate;
        private final LocalDate expiryDate;
        private final Quantity quantity;
        private final String status;
        private final boolean isExpiringSoon;
        
        public BatchStockDto(int batchId, String itemCode, LocalDate purchaseDate, 
                            LocalDate expiryDate, Quantity quantity, String status) {
            this.batchId = batchId;
            this.itemCode = itemCode;
            this.purchaseDate = purchaseDate;
            this.expiryDate = expiryDate;
            this.quantity = quantity;
            this.status = status;
            this.isExpiringSoon = expiryDate != null && 
                LocalDate.now().plusDays(7).isAfter(expiryDate);
        }
        
        // Getters
        public int getBatchId() { return batchId; }
        public String getItemCode() { return itemCode; }
        public LocalDate getPurchaseDate() { return purchaseDate; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public Quantity getQuantity() { return quantity; }
        public String getStatus() { return status; }
        public boolean isExpiringSoon() { return isExpiringSoon; }
    }
    
    public static class ReorderReportDto {
        private final LocalDateTime reportDate;
        private final List<ReorderItemDto> reorderItems;
        
        public ReorderReportDto(LocalDateTime reportDate, List<ReorderItemDto> reorderItems) {
            this.reportDate = reportDate;
            this.reorderItems = reorderItems;
        }
        
        // Getters
        public LocalDateTime getReportDate() { return reportDate; }
        public List<ReorderItemDto> getReorderItems() { return reorderItems; }
    }
    
    public static class ReorderItemDto {
        private final String itemCode;
        private final String itemName;
        private final String category;
        private final Quantity currentStock;
        private final Quantity reorderLevel;
        private final Quantity shortfall;
        private final String priority;
        
        public ReorderItemDto(String itemCode, String itemName, String category, 
                             Quantity currentStock, Quantity reorderLevel) {
            this.itemCode = itemCode;
            this.itemName = itemName;
            this.category = category;
            this.currentStock = currentStock;
            this.reorderLevel = reorderLevel;
            this.shortfall = reorderLevel.subtract(currentStock);
            this.priority = calculatePriority();
        }
        
        private String calculatePriority() {
            int shortfallPercent = (shortfall.getValue() * 100) / reorderLevel.getValue();
            if (shortfallPercent >= 80) return "CRITICAL";
            if (shortfallPercent >= 50) return "HIGH";
            if (shortfallPercent >= 20) return "MEDIUM";
            return "LOW";
        }
        
        // Getters
        public String getItemCode() { return itemCode; }
        public String getItemName() { return itemName; }
        public String getCategory() { return category; }
        public Quantity getCurrentStock() { return currentStock; }
        public Quantity getReorderLevel() { return reorderLevel; }
        public Quantity getShortfall() { return shortfall; }
        public String getPriority() { return priority; }
    }
}