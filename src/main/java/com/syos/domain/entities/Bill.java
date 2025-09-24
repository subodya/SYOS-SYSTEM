package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

public class Bill {
    private final int billId;
    private final LocalDateTime billDate;
    private final TransactionType transactionType;
    private final List<BillItem> items;
    private final Money totalAmount;
    private final Money discountAmount;
    private final Money cashTendered;
    private final Money changeAmount;
    private final Integer customerId;
    
    public enum TransactionType {
        POS, WEB
    }
    
    public Bill(int billId, TransactionType transactionType, List<BillItem> items,
               Money discountAmount, Money cashTendered, Integer customerId) {
        this.billId = billId;
        this.billDate = LocalDateTime.now();
        this.transactionType = transactionType;
        this.items = new ArrayList<>(items);
        this.discountAmount = discountAmount;
        this.cashTendered = cashTendered;
        this.customerId = customerId;
        this.totalAmount = calculateTotal();
        this.changeAmount = cashTendered.subtract(totalAmount);
    }
    
    private Money calculateTotal() {
        Money total = Money.zero();
        for (BillItem item : items) {
            total = total.add(item.getTotalPrice());
        }
        return total.subtract(discountAmount);
    }
    
    // Getters
    public int getBillId() { return billId; }
    public LocalDateTime getBillDate() { return billDate; }
    public TransactionType getTransactionType() { return transactionType; }
    public List<BillItem> getItems() { return new ArrayList<>(items); }
    public Money getTotalAmount() { return totalAmount; }
    public Money getDiscountAmount() { return discountAmount; }
    public Money getCashTendered() { return cashTendered; }
    public Money getChangeAmount() { return changeAmount; }
    public Integer getCustomerId() { return customerId; }
}