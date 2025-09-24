package com.syos.application.factories;

import com.syos.application.services.BillProcessor;
import com.syos.application.services.POSBillProcessor;
import com.syos.application.services.WebBillProcessor;
import com.syos.domain.entities.Bill;
import com.syos.domain.interfaces.*;

public class BillProcessorFactory {
    private final IItemRepository itemRepository;
    private final IInventoryRepository inventoryRepository;
    private final IBillRepository billRepository;
    
    public BillProcessorFactory(IItemRepository itemRepository,
                               IInventoryRepository inventoryRepository,
                               IBillRepository billRepository) {
        this.itemRepository = itemRepository;
        this.inventoryRepository = inventoryRepository;
        this.billRepository = billRepository;
    }
    
    public BillProcessor createProcessor(Bill.TransactionType transactionType) {
        switch (transactionType) {
            case POS:
                return new POSBillProcessor(itemRepository, inventoryRepository, billRepository);
            case WEB:
                return new WebBillProcessor(itemRepository, inventoryRepository, billRepository);
            default:
                throw new IllegalArgumentException("Unsupported transaction type: " + transactionType);
        }
    }
    
    public POSBillProcessor createPOSProcessor() {
        return new POSBillProcessor(itemRepository, inventoryRepository, billRepository);
    }
    
    public WebBillProcessor createWebProcessor() {
        return new WebBillProcessor(itemRepository, inventoryRepository, billRepository);
    }
    
    // Factory method with validation
    public BillProcessor createProcessorWithValidation(Bill.TransactionType transactionType) {
        if (transactionType == null) {
            throw new IllegalArgumentException("Transaction type cannot be null");
        }
        
        validateRepositories();
        return createProcessor(transactionType);
    }
    
    private void validateRepositories() {
        if (itemRepository == null) {
            throw new IllegalStateException("Item repository is not configured");
        }
        if (inventoryRepository == null) {
            throw new IllegalStateException("Inventory repository is not configured");
        }
        if (billRepository == null) {
            throw new IllegalStateException("Bill repository is not configured");
        }
    }
}