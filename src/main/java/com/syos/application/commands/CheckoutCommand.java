package com.syos.application.commands;

import com.syos.application.services.BillProcessor;
import com.syos.application.dto.BillItemRequest;
import com.syos.domain.entities.Bill;
import com.syos.domain.valueobjects.Money;
import java.util.List;

public class CheckoutCommand implements Command {
    private final BillProcessor billProcessor;
    private final List<BillItemRequest> itemRequests;
    private final Money discountAmount;
    private final Money cashTendered;
    private final Integer customerId;
    private Bill processedBill;
    
    public CheckoutCommand(BillProcessor billProcessor, 
                          List<BillItemRequest> itemRequests,
                          Money discountAmount, Money cashTendered, 
                          Integer customerId) {
        this.billProcessor = billProcessor;
        this.itemRequests = itemRequests;
        this.discountAmount = discountAmount;
        this.cashTendered = cashTendered;
        this.customerId = customerId;
    }
    
    @Override
    public void execute() {
        processedBill = billProcessor.processBill(itemRequests, discountAmount, 
                                                 cashTendered, customerId);
    }
    
    @Override
    public void undo() {
        // Implement rollback logic if needed
    }
    
    public Bill getProcessedBill() {
        return processedBill;
    }
}