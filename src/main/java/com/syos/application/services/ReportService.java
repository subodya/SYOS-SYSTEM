package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.pdf.PdfGenerator;
import java.time.LocalDate;
import java.util.*;

public class ReportService {
    private final IItemRepository itemRepository;
    private final IInventoryRepository inventoryRepository;
    private final IBillRepository billRepository;
    private final PdfGenerator pdfGenerator;
    
    public ReportService(IItemRepository itemRepository,
                        IInventoryRepository inventoryRepository,
                        IBillRepository billRepository) {
        this.itemRepository = itemRepository;
        this.inventoryRepository = inventoryRepository;
        this.billRepository = billRepository;
        this.pdfGenerator = new PdfGenerator();
    }
    
    public void generateDailySalesReport(LocalDate date) {
        System.out.println("\n=== Daily Sales Report for " + date + " ===");
        
        List<Bill> dailyBills = billRepository.findByDate(date);
        Map<ItemCode, DailySalesItem> salesMap = new HashMap<>();
        Money totalRevenue = Money.zero();
        
        for (Bill bill : dailyBills) {
            totalRevenue = totalRevenue.add(bill.getTotalAmount());
            
            for (BillItem billItem : bill.getItems()) {
                ItemCode itemCode = billItem.getItemCode();
                
                if (salesMap.containsKey(itemCode)) {
                    DailySalesItem existing = salesMap.get(itemCode);
                    existing.addQuantity(billItem.getQuantity());
                    existing.addRevenue(billItem.getTotalPrice());
                } else {
                    salesMap.put(itemCode, new DailySalesItem(
                        billItem.getItemCode(),
                        billItem.getItemName(),
                        billItem.getQuantity(),
                        billItem.getTotalPrice()
                    ));
                }
            }
        }
        
        System.out.printf("%-20s %-30s %-10s %-15s%n", "Item Code", "Item Name", "Quantity", "Revenue");
        System.out.println("=".repeat(80));
        
        for (DailySalesItem item : salesMap.values()) {
            System.out.printf("%-20s %-30s %-10s %-15s%n",
                item.getItemCode(),
                item.getItemName(),
                item.getTotalQuantity(),
                item.getTotalRevenue()
            );
        }
        
        System.out.println("=".repeat(80));
        System.out.println("Total Revenue: " + totalRevenue);
        System.out.println("Total Bills: " + dailyBills.size());
        
        generateTransactionTypeReport(dailyBills, Bill.TransactionType.POS);
        generateTransactionTypeReport(dailyBills, Bill.TransactionType.WEB);
    }
    
    private void generateTransactionTypeReport(List<Bill> bills, Bill.TransactionType type) {
        System.out.println("\n--- " + type + " Transactions ---");
        
        List<Bill> filteredBills = bills.stream()
            .filter(bill -> bill.getTransactionType() == type)
            .toList();
        
        Money typeRevenue = Money.zero();
        for (Bill bill : filteredBills) {
            typeRevenue = typeRevenue.add(bill.getTotalAmount());
        }
        
        System.out.println("Count: " + filteredBills.size());
        System.out.println("Revenue: " + typeRevenue);
    }
    
    public void generateStockReport() {
        System.out.println("\n=== Stock Report ===");
        
        List<Item> allItems = itemRepository.findAll();
        
        System.out.printf("%-20s %-30s %-15s %-15s %-15s%n", 
            "Item Code", "Item Name", "Store Qty", "POS Shelf", "Web Shelf");
        System.out.println("=".repeat(100));
        
        for (Item item : allItems) {
            Quantity storeQty = inventoryRepository.getTotalQuantityInStore(item.getItemCode());
            Quantity posQty = inventoryRepository.getTotalQuantityOnShelf(
                item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
            Quantity webQty = inventoryRepository.getTotalQuantityOnShelf(
                item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
            
            System.out.printf("%-20s %-30s %-15s %-15s %-15s%n",
                item.getItemCode(),
                item.getItemName(),
                storeQty,
                posQty,
                webQty
            );
        }
        
        // Show batch-wise details
        System.out.println("\n--- Batch-wise Stock Details ---");
        System.out.printf("%-10s %-20s %-12s %-12s %-10s %-15s%n",
            "Batch ID", "Item Code", "Purchase", "Expiry", "Quantity", "Status");
        System.out.println("=".repeat(90));
        
        for (Item item : allItems) {
            List<BatchItem> batches = inventoryRepository.findByItemCode(item.getItemCode());
            for (BatchItem batch : batches) {
                System.out.printf("%-10s %-20s %-12s %-12s %-10s %-15s%n",
                    batch.getBatchId(),
                    batch.getItemCode(),
                    batch.getPurchaseDate(),
                    batch.getExpiryDate() != null ? batch.getExpiryDate() : "N/A",
                    batch.getQuantity(),
                    batch.getStatus()
                );
            }
        }
    }
    
    public void generateReorderReport() {
        System.out.println("\n=== Reorder Level Report ===");
        
        List<BatchItem> lowStockBatches = inventoryRepository.findBatchesNeedingReorder();
        
        if (lowStockBatches.isEmpty()) {
            System.out.println("All items are adequately stocked.");
            return;
        }
        
        System.out.printf("%-20s %-30s %-15s %-15s %-15s%n",
            "Item Code", "Item Name", "Current Stock", "Reorder Level", "Category");
        System.out.println("=".repeat(100));
        
        Set<ItemCode> processedItems = new HashSet<>();
        
        for (BatchItem batch : lowStockBatches) {
            if (!processedItems.contains(batch.getItemCode())) {
                Optional<Item> itemOpt = itemRepository.findByCode(batch.getItemCode());
                if (itemOpt.isPresent()) {
                    Item item = itemOpt.get();
                    Quantity totalStock = inventoryRepository.getTotalQuantityOnShelf(
                        batch.getItemCode(), batch.getStatus());
                    
                    System.out.printf("%-20s %-30s %-15s %-15s %-15s%n",
                        item.getItemCode(),
                        item.getItemName(),
                        totalStock,
                        item.getReorderLevel(),
                        item.getCategory()
                    );
                    
                    processedItems.add(batch.getItemCode());
                }
            }
        }
        
        System.out.println("\nRECOMMENDATION: Please reorder the above items immediately.");
    }
    
    public void generateBillReportPDF() {
        System.out.println("\n=== Generating Bill Report PDF ===");
        
        try {
            List<Bill> allBills = billRepository.findAll();
            String filename = "bills_report_" + LocalDate.now().toString().replace("-", "") + ".pdf";
            
            pdfGenerator.generateBillReport(allBills, filename);
            System.out.println("PDF report generated: " + filename);
            
        } catch (Exception e) {
            System.out.println("Error generating PDF: " + e.getMessage());
        }
    }
    
    // Helper class for daily sales aggregation
    private static class DailySalesItem {
        private final ItemCode itemCode;
        private final String itemName;
        private Quantity totalQuantity;
        private Money totalRevenue;
        
        public DailySalesItem(ItemCode itemCode, String itemName, Quantity quantity, Money revenue) {
            this.itemCode = itemCode;
            this.itemName = itemName;
            this.totalQuantity = quantity;
            this.totalRevenue = revenue;
        }
        
        public void addQuantity(Quantity quantity) {
            this.totalQuantity = this.totalQuantity.add(quantity);
        }
        
        public void addRevenue(Money revenue) {
            this.totalRevenue = this.totalRevenue.add(revenue);
        }
        
        public ItemCode getItemCode() { return itemCode; }
        public String getItemName() { return itemName; }
        public Quantity getTotalQuantity() { return totalQuantity; }
        public Money getTotalRevenue() { return totalRevenue; }
    }
}