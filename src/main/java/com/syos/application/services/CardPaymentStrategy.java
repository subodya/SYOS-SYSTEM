package com.syos.application.services;

import com.syos.domain.valueobjects.Money;

public class CardPaymentStrategy implements PaymentStrategy {
    @Override
    public boolean processPayment(Money amount, Money tendered) {
        return true;
    }
    
    @Override
    public Money calculateChange(Money amount, Money tendered) {
        return Money.zero();
    }
}