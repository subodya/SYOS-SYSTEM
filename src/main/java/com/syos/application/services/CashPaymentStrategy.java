package com.syos.application.services;

import com.syos.domain.valueobjects.Money;

public class CashPaymentStrategy implements PaymentStrategy {
    @Override
    public boolean processPayment(Money amount, Money tendered) {
        return tendered.isGreaterThanOrEqual(amount);
    }
    
    @Override
    public Money calculateChange(Money amount, Money tendered) {
        if (!processPayment(amount, tendered)) {
            throw new IllegalArgumentException("Insufficient cash tendered");
        }
        return tendered.subtract(amount);
    }
}