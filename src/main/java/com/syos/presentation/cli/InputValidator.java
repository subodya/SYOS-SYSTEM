package com.syos.presentation.cli;

import com.syos.domain.valueobjects.Money;
import com.syos.infrastructure.utils.StringUtils;
import java.util.Scanner;

public class InputValidator {
    private final Scanner scanner;
    
    public InputValidator() {
        this.scanner = new Scanner(System.in);
    }
    
    public String getStringInput(String prompt) {
        String input;
        do {
            System.out.print(prompt);
            input = scanner.nextLine().trim();
            if (StringUtils.isEmpty(input)) {
                System.out.println("Input cannot be empty. Please try again.");
            }
        } while (StringUtils.isEmpty(input));
        
        return input;
    }
    
    public String getOptionalStringInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
    
    public int getIntInput(String prompt, int min, int max) {
        int input;
        while (true) {
            try {
                System.out.print(prompt);
                String inputStr = scanner.nextLine().trim();
                input = Integer.parseInt(inputStr);
                
                if (input < min || input > max) {
                    System.out.printf("Please enter a number between %d and %d.%n", min, max);
                    continue;
                }
                
                break;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number format. Please try again.");
            }
        }
        
        return input;
    }
    
    public Money getMoneyInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                String inputStr = scanner.nextLine().trim();
                
                if (StringUtils.isEmpty(inputStr) || "0".equals(inputStr)) {
                    return Money.zero();
                }
                
                double amount = Double.parseDouble(inputStr);
                if (amount < 0) {
                    System.out.println("Amount cannot be negative. Please try again.");
                    continue;
                }
                
                return new Money(amount);
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount format. Please try again.");
            }
        }
    }
    
    public boolean getBooleanInput(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String input = scanner.nextLine().trim().toLowerCase();
            
            if ("y".equals(input) || "yes".equals(input)) {
                return true;
            } else if ("n".equals(input) || "no".equals(input)) {
                return false;
            } else {
                System.out.println("Please enter 'y' for yes or 'n' for no.");
            }
        }
    }
    
    public void waitForEnter() {
        System.out.print("Press Enter to continue...");
        scanner.nextLine();
    }
}
