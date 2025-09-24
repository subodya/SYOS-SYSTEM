package com.syos.application.services;

import com.syos.domain.valueobjects.Money;

public class CardPaymentStrategy implements PaymentStrategy {
    @Override
    public boolean processPayment(Money amount, Money tendered) {
        // Card payment logic would go here
        return true;
    }
    
    @Override
    public Money calculateChange(Money amount, Money tendered) {
        return Money.zero(); // No change for card payments
    }
}