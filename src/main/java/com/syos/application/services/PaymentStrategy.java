package com.syos.application.services;

import com.syos.domain.valueobjects.Money;

public interface PaymentStrategy {
    boolean processPayment(Money amount, Money tendered);
    Money calculateChange(Money amount, Money tendered);
}