package com.syos.application.factories;

import com.syos.application.services.PaymentStrategy;
import com.syos.application.services.CashPaymentStrategy;
import com.syos.application.services.CardPaymentStrategy;

public class PaymentStrategyFactory {
    
    public enum PaymentType {
        CASH, CARD, DIGITAL_WALLET, BANK_TRANSFER
    }
    
    public static PaymentStrategy createStrategy(PaymentType paymentType) {
        switch (paymentType) {
            case CASH:
                return new CashPaymentStrategy();
            case CARD:
                return new CardPaymentStrategy();
            case DIGITAL_WALLET:
                return new DigitalWalletPaymentStrategy();
            case BANK_TRANSFER:
                return new BankTransferPaymentStrategy();
            default:
                throw new IllegalArgumentException("Unsupported payment type: " + paymentType);
        }
    }
    
    public static PaymentStrategy createDefaultStrategy() {
        return new CashPaymentStrategy();
    }
    
    // Future payment strategies (for extensibility demonstration)
    private static class DigitalWalletPaymentStrategy implements PaymentStrategy {
        @Override
        public boolean processPayment(com.syos.domain.valueobjects.Money amount, 
                                     com.syos.domain.valueobjects.Money tendered) {
            // Digital wallet payment logic would go here
            // For now, assume successful processing
            return true;
        }
        
        @Override
        public com.syos.domain.valueobjects.Money calculateChange(
                com.syos.domain.valueobjects.Money amount, 
                com.syos.domain.valueobjects.Money tendered) {
            return com.syos.domain.valueobjects.Money.zero(); // No change for digital payments
        }
    }
    
    private static class BankTransferPaymentStrategy implements PaymentStrategy {
        @Override
        public boolean processPayment(com.syos.domain.valueobjects.Money amount, 
                                     com.syos.domain.valueobjects.Money tendered) {
            // Bank transfer payment logic would go here
            // For now, assume successful processing
            return true;
        }
        
        @Override
        public com.syos.domain.valueobjects.Money calculateChange(
                com.syos.domain.valueobjects.Money amount, 
                com.syos.domain.valueobjects.Money tendered) {
            return com.syos.domain.valueobjects.Money.zero(); // No change for bank transfers
        }
    }
    
    // Validation method
    public static void validatePaymentType(PaymentType paymentType) {
        if (paymentType == null) {
            throw new IllegalArgumentException("Payment type cannot be null");
        }
    }
    
    // Get available payment types
    public static PaymentType[] getAvailablePaymentTypes() {
        return PaymentType.values();
    }
}
