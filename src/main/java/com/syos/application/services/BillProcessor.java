package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.application.dto.BillItemRequest;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;

public abstract class BillProcessor {
    protected final IItemRepository itemRepository;
    protected final IInventoryRepository inventoryRepository;
    protected final IBillRepository billRepository;
    
    public BillProcessor(IItemRepository itemRepository, 
                        IInventoryRepository inventoryRepository,
                        IBillRepository billRepository) {
        this.itemRepository = itemRepository;
        this.inventoryRepository = inventoryRepository;
        this.billRepository = billRepository;
    }
    
    // Template method
    public final Bill processBill(List<BillItemRequest> itemRequests, 
                                 Money discountAmount, Money cashTendered, 
                                 Integer customerId) {
        validateItems(itemRequests);
        List<BillItem> billItems = createBillItems(itemRequests);
        Bill bill = createBill(billItems, discountAmount, cashTendered, customerId);
        updateInventory(itemRequests);
        return saveBill(bill);
    }
    
    protected abstract void validateItems(List<BillItemRequest> itemRequests);
    protected abstract void updateInventory(List<BillItemRequest> itemRequests);
    protected abstract Bill.TransactionType getTransactionType();
    
    protected List<BillItem> createBillItems(List<BillItemRequest> itemRequests) {
        List<BillItem> billItems = new ArrayList<>();
        for (BillItemRequest request : itemRequests) {
            Optional<Item> item = itemRepository.findByCode(request.getItemCode());
            if (item.isPresent()) {
                billItems.add(new BillItem(
                    request.getItemCode(),
                    item.get().getItemName(),
                    request.getQuantity(),
                    item.get().getBasePrice()
                ));
            }
        }
        return billItems;
    }
    
    protected Bill createBill(List<BillItem> billItems, Money discountAmount, 
                            Money cashTendered, Integer customerId) {
        return new Bill(0, getTransactionType(), billItems, 
                       discountAmount, cashTendered, customerId);
    }
    
    protected Bill saveBill(Bill bill) {
        int billId = billRepository.save(bill);
        return new Bill(billId, bill.getTransactionType(), bill.getItems(),
                       bill.getDiscountAmount(), bill.getCashTendered(), 
                       bill.getCustomerId());
    }
}