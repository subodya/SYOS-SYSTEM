package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.application.dto.BillItemRequest;
import java.util.List;

public class POSBillProcessor extends BillProcessor {
    public POSBillProcessor(IItemRepository itemRepository, 
                           IInventoryRepository inventoryRepository,
                           IBillRepository billRepository) {
        super(itemRepository, inventoryRepository, billRepository);
    }
    
    @Override
    protected void validateItems(List<BillItemRequest> itemRequests) {
        for (BillItemRequest request : itemRequests) {
            Quantity available = inventoryRepository.getTotalQuantityOnShelf(
                request.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
            if (available.isLessThan(request.getQuantity())) {
                throw new IllegalArgumentException("Insufficient stock for POS: " + 
                                                 request.getItemCode());
            }
        }
    }
    
    @Override
    protected void updateInventory(List<BillItemRequest> itemRequests) {
        for (BillItemRequest request : itemRequests) {
            List<BatchItem> batches = inventoryRepository.findByItemCode(request.getItemCode());
            Quantity remaining = request.getQuantity();
            
            for (BatchItem batch : batches) {
                if (batch.getStatus() == BatchItem.BatchStatus.SHELF_POS && 
                    remaining.getValue() > 0) {
                    if (batch.getQuantity().isGreaterThanOrEqual(remaining)) {
                        batch.reduceQuantity(remaining);
                        remaining = Quantity.zero();
                    } else {
                        remaining = remaining.subtract(batch.getQuantity());
                        batch.reduceQuantity(batch.getQuantity());
                    }
                    inventoryRepository.updateBatch(batch);
                }
            }
        }
    }
    
    @Override
    protected Bill.TransactionType getTransactionType() {
        return Bill.TransactionType.POS;
    }
}