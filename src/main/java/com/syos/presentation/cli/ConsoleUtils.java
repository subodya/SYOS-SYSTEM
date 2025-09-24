package com.syos.presentation.cli;

import com.syos.infrastructure.utils.StringUtils;
import com.syos.infrastructure.config.AppConfig;

public class ConsoleUtils {
    private final AppConfig appConfig;
    
    public ConsoleUtils() {
        this.appConfig = AppConfig.getInstance();
    }
    
    public void clearScreen() {
        // ANSI escape code to clear screen (works on most modern terminals)
        System.out.print("\033[2J\033[H");
        System.out.flush();
    }
    
    public void printWelcomeBanner() {
        String appName = appConfig.getAppName();
        String version = appConfig.getAppVersion();
        
        System.out.println(StringUtils.repeat("=", 60));
        System.out.println(StringUtils.padLeft("", 60 - appName.length(), ' ') + appName);
        System.out.println(StringUtils.padLeft("", 60 - version.length() - 8, ' ') + "Version " + version);
        System.out.println(StringUtils.repeat("=", 60));
        System.out.println("Welcome to the SYOS Point of Sale System!");
        System.out.println("Manage your inventory and sales with ease.");
        System.out.println(StringUtils.repeat("-", 60));
    }
    
    public void printGoodbyeMessage() {
        System.out.println("\n" + StringUtils.repeat("=", 50));
        System.out.println("Thank you for using SYOS Point of Sale System!");
        System.out.println("Have a great day!");
        System.out.println(StringUtils.repeat("=", 50));
    }
    
    public void printSectionHeader(String title) {
        System.out.println("\n" + StringUtils.generateReportHeader(title, 60));
    }
    
    public void printSuccess(String message) {
        System.out.println("✓ SUCCESS: " + message);
    }
    
    public void printError(String message) {
        System.out.println("✗ ERROR: " + message);
    }
    
    public void printWarning(String message) {
        System.out.println("⚠ WARNING: " + message);
    }
    
    public void printInfo(String message) {
        System.out.println("ℹ INFO: " + message);
    }
    
    public void waitForEnter() {
        System.out.print("\nPress Enter to continue...");
        try {
            System.in.read();
        } catch (Exception e) {
            // Ignore
        }
    }
}
