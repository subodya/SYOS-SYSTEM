package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.application.dto.BillItemRequest;
import java.util.List;
import java.util.ArrayList;

public class BillingService {
    private final IItemRepository itemRepository;
    private final IBillRepository billRepository;
    private final PaymentStrategy paymentStrategy;
    
    public BillingService(IItemRepository itemRepository, 
                         IBillRepository billRepository,
                         PaymentStrategy paymentStrategy) {
        this.itemRepository = itemRepository;
        this.billRepository = billRepository;
        this.paymentStrategy = paymentStrategy;
    }
    
    public Money calculateBillTotal(List<BillItemRequest> itemRequests) {
        Money total = Money.zero();
        
        for (BillItemRequest request : itemRequests) {
            var itemOpt = itemRepository.findByCode(request.getItemCode());
            if (itemOpt.isPresent()) {
                Item item = itemOpt.get();
                Money itemTotal = item.getBasePrice().multiply(request.getQuantity().getValue());
                total = total.add(itemTotal);
            } else {
                throw new IllegalArgumentException("Item not found: " + request.getItemCode());
            }
        }
        
        return total;
    }
    
    public Money calculateFinalTotal(Money subtotal, Money discountAmount) {
        if (discountAmount.isGreaterThan(subtotal)) {
            throw new IllegalArgumentException("Discount cannot be greater than subtotal");
        }
        return subtotal.subtract(discountAmount);
    }
    
    public boolean validatePayment(Money totalAmount, Money cashTendered) {
        return paymentStrategy.processPayment(totalAmount, cashTendered);
    }
    
    public Money calculateChange(Money totalAmount, Money cashTendered) {
        return paymentStrategy.calculateChange(totalAmount, cashTendered);
    }
    
    public List<BillItem> createBillItems(List<BillItemRequest> itemRequests) {
        List<BillItem> billItems = new ArrayList<>();
        
        for (BillItemRequest request : itemRequests) {
            var itemOpt = itemRepository.findByCode(request.getItemCode());
            if (itemOpt.isPresent()) {
                Item item = itemOpt.get();
                BillItem billItem = new BillItem(
                    request.getItemCode(),
                    item.getItemName(),
                    request.getQuantity(),
                    item.getBasePrice()
                );
                billItems.add(billItem);
            } else {
                throw new IllegalArgumentException("Item not found: " + request.getItemCode());
            }
        }
        
        return billItems;
    }
    
    public Bill createBill(Bill.TransactionType transactionType, 
                          List<BillItem> billItems,
                          Money discountAmount, 
                          Money cashTendered,
                          Integer customerId) {
        return new Bill(0, transactionType, billItems, discountAmount, cashTendered, customerId);
    }
    
    public int saveBill(Bill bill) {
        return billRepository.save(bill);
    }
    
    // Validation methods
    public void validateBillItems(List<BillItemRequest> itemRequests) {
        if (itemRequests == null || itemRequests.isEmpty()) {
            throw new IllegalArgumentException("Bill must contain at least one item");
        }
        
        for (BillItemRequest request : itemRequests) {
            if (request.getQuantity().isZero()) {
                throw new IllegalArgumentException("Item quantity must be greater than zero: " + request.getItemCode());
            }
        }
    }
    
    public void validateDiscount(Money subtotal, Money discountAmount) {
        if (discountAmount.isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Discount amount cannot be negative");
        }
        
        if (discountAmount.isGreaterThan(subtotal)) {
            throw new IllegalArgumentException("Discount amount cannot exceed subtotal");
        }
    }
}