package com.syos.application.usecases;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.application.dto.ReportDto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class ReportGenerationUseCase {
    private final IItemRepository itemRepository;
    private final IInventoryRepository inventoryRepository;
    private final IBillRepository billRepository;
    
    public ReportGenerationUseCase(IItemRepository itemRepository,
                                  IInventoryRepository inventoryRepository,
                                  IBillRepository billRepository) {
        this.itemRepository = itemRepository;
        this.inventoryRepository = inventoryRepository;
        this.billRepository = billRepository;
    }
    
    public DailySalesReportDto generateDailySalesReport(LocalDate date) {
        List<Bill> dailyBills = billRepository.findByDate(date);
        
        // Calculate sales by item
        Map<ItemCode, SalesItemDto> salesMap = new HashMap<>();
        Money totalRevenue = Money.zero();
        
        for (Bill bill : dailyBills) {
            totalRevenue = totalRevenue.add(bill.getTotalAmount());
            
            for (BillItem billItem : bill.getItems()) {
                ItemCode itemCode = billItem.getItemCode();
                
                if (salesMap.containsKey(itemCode)) {
                    SalesItemDto existing = salesMap.get(itemCode);
                    SalesItemDto updated = new SalesItemDto(
                        existing.getItemCode(),
                        existing.getItemName(),
                        existing.getTotalQuantity().add(billItem.getQuantity()),
                        existing.getTotalRevenue().add(billItem.getTotalPrice())
                    );
                    salesMap.put(itemCode, updated);
                } else {
                    salesMap.put(itemCode, new SalesItemDto(
                        billItem.getItemCode().getFullCode(),
                        billItem.getItemName(),
                        billItem.getQuantity(),
                        billItem.getTotalPrice()
                    ));
                }
            }
        }
        
        // Calculate transaction summaries
        Map<String, TransactionSummaryDto> transactionSummaries = calculateTransactionSummaries(dailyBills);
        
        return new DailySalesReportDto(
            date,
            new ArrayList<>(salesMap.values()),
            totalRevenue,
            dailyBills.size(),
            transactionSummaries
        );
    }
    
    public StockReportDto generateStockReport() {
        List<Item> allItems = itemRepository.findAll();
        List<StockItemDto> stockItems = new ArrayList<>();
        List<BatchStockDto> batchDetails = new ArrayList<>();
        
        for (Item item : allItems) {
            Quantity storeQty = inventoryRepository.getTotalQuantityInStore(item.getItemCode());
            Quantity posQty = inventoryRepository.getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
            Quantity webQty = inventoryRepository.getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
            
            stockItems.add(new StockItemDto(
                item.getItemCode().getFullCode(),
                item.getItemName(),
                storeQty,
                posQty,
                webQty
            ));
            
            // Get batch details
            List<BatchItem> batches = inventoryRepository.findByItemCode(item.getItemCode());
            for (BatchItem batch : batches) {
                if (batch.getQuantity().getValue() > 0) {
                    batchDetails.add(new BatchStockDto(
                        batch.getBatchId(),
                        batch.getItemCode().getFullCode(),
                        batch.getPurchaseDate(),
                        batch.getExpiryDate(),
                        batch.getQuantity(),
                        batch.getStatus().name()
                    ));
                }
            }
        }
        
        return new StockReportDto(LocalDateTime.now(), stockItems, batchDetails);
    }
    
    public ReorderReportDto generateReorderReport() {
        List<BatchItem> lowStockBatches = inventoryRepository.findBatchesNeedingReorder();
        List<ReorderItemDto> reorderItems = new ArrayList<>();
        Set<ItemCode> processedItems = new HashSet<>();
        
        for (BatchItem batch : lowStockBatches) {
            if (!processedItems.contains(batch.getItemCode())) {
                Optional<Item> itemOpt = itemRepository.findByCode(batch.getItemCode());
                if (itemOpt.isPresent()) {
                    Item item = itemOpt.get();
                    Quantity currentStock = inventoryRepository.getTotalQuantityOnShelf(
                        batch.getItemCode(), batch.getStatus());
                    
                    if (currentStock.isLessThan(item.getReorderLevel())) {
                        reorderItems.add(new ReorderItemDto(
                            item.getItemCode().getFullCode(),
                            item.getItemName(),
                            item.getCategory(),
                            currentStock,
                            item.getReorderLevel()
                        ));
                    }
                    
                    processedItems.add(batch.getItemCode());
                }
            }
        }
        
        // Sort by priority
        reorderItems.sort((a, b) -> {
            int priorityCompare = getPriorityValue(a.getPriority()) - getPriorityValue(b.getPriority());
            if (priorityCompare != 0) return priorityCompare;
            return a.getItemCode().compareTo(b.getItemCode());
        });
        
        return new ReorderReportDto(LocalDateTime.now(), reorderItems);
    }
    
    private Map<String, TransactionSummaryDto> calculateTransactionSummaries(List<Bill> bills) {
        Map<String, TransactionSummaryDto> summaries = new HashMap<>();
        
        Map<Bill.TransactionType, List<Bill>> billsByType = bills.stream()
            .collect(Collectors.groupingBy(Bill::getTransactionType));
        
        for (Map.Entry<Bill.TransactionType, List<Bill>> entry : billsByType.entrySet()) {
            String transactionType = entry.getKey().name();
            List<Bill> typeBills = entry.getValue();
            
            Money typeRevenue = Money.zero();
            for (Bill bill : typeBills) {
                typeRevenue = typeRevenue.add(bill.getTotalAmount());
            }
            
            summaries.put(transactionType, new TransactionSummaryDto(
                transactionType,
                typeBills.size(),
                typeRevenue
            ));
        }
        
        return summaries;
    }
    
    private int getPriorityValue(String priority) {
        switch (priority) {
            case "CRITICAL": return 1;
            case "HIGH": return 2;
            case "MEDIUM": return 3;
            case "LOW": return 4;
            default: return 5;
        }
    }
}