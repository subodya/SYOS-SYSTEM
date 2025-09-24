package com.syos.application.dto;

import com.syos.domain.valueobjects.Money;
import java.util.List;

public class CheckoutRequest {
    private final List<BillItemRequest> items;
    private final Money discountAmount;
    private final Money cashTendered;
    private final Integer customerId;
    private final boolean isWebTransaction;
    
    public CheckoutRequest(List<BillItemRequest> items, Money discountAmount, 
                          Money cashTendered, Integer customerId, boolean isWebTransaction) {
        this.items = items;
        this.discountAmount = discountAmount;
        this.cashTendered = cashTendered;
        this.customerId = customerId;
        this.isWebTransaction = isWebTransaction;
    }
    
    // Getters
    public List<BillItemRequest> getItems() { return items; }
    public Money getDiscountAmount() { return discountAmount; }
    public Money getCashTendered() { return cashTendered; }
    public Integer getCustomerId() { return customerId; }
    public boolean isWebTransaction() { return isWebTransaction; }
}