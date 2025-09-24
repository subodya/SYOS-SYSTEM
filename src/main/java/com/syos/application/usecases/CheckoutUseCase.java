package com.syos.application.usecases;

import com.syos.application.services.*;
import com.syos.application.dto.BillItemRequest;
import com.syos.domain.entities.*;
import com.syos.domain.valueobjects.*;
import java.util.List;

public class CheckoutUseCase {
    private final BillProcessor posBillProcessor;
    private final BillProcessor webBillProcessor;
    private final PaymentStrategy paymentStrategy;
    
    public CheckoutUseCase(BillProcessor posBillProcessor, 
                          BillProcessor webBillProcessor,
                          PaymentStrategy paymentStrategy) {
        this.posBillProcessor = posBillProcessor;
        this.webBillProcessor = webBillProcessor;
        this.paymentStrategy = paymentStrategy;
    }
    
    public Bill processCheckout(List<BillItemRequest> itemRequests, 
                               Money discountAmount, Money cashTendered,
                               Integer customerId, boolean isWebTransaction) {
        
        // Calculate total first
        Money total = calculateTotal(itemRequests).subtract(discountAmount);
        
        // Validate payment
        if (!paymentStrategy.processPayment(total, cashTendered)) {
            throw new IllegalArgumentException("Insufficient payment");
        }
        
        // Choose appropriate processor
        BillProcessor processor = isWebTransaction ? webBillProcessor : posBillProcessor;
        
        // Process the bill
        return processor.processBill(itemRequests, discountAmount, cashTendered, customerId);
    }
    
    private Money calculateTotal(List<BillItemRequest> itemRequests) {
        // This would typically involve looking up item prices
        // Simplified for this example
        return Money.zero();
    }
}