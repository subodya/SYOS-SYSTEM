package com.syos.presentation.cli;

import com.syos.infrastructure.utils.StringUtils;

public class MenuSystem {
    
    public void displayMainMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("SYOS MAIN MENU", 50));
        System.out.println("1. POS Checkout");
        System.out.println("2. Web Checkout");
        System.out.println("3. Manage Items");
        System.out.println("4. Manage Inventory");
        System.out.println("5. Generate Reports");
        System.out.println("6. Manage Customers");
        System.out.println("7. Check Stock Levels");
        System.out.println("8. Perform Manual Reshelving");
        System.out.println("9. Exit");
        System.out.println(StringUtils.repeat("=", 50));
    }
    
    public void displayItemManagementMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("ITEM MANAGEMENT", 40));
        System.out.println("1. Add New Item");
        System.out.println("2. View All Items");
        System.out.println("3. Search Item");
        System.out.println("4. View Items by Category");
        System.out.println("5. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 40));
    }
    
    public void displayInventoryManagementMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("INVENTORY MANAGEMENT", 45));
        System.out.println("1. Add Inventory Batch");
        System.out.println("2. View Inventory Summary");
        System.out.println("3. View Expired Items");
        System.out.println("4. View Items Expiring Soon");
        System.out.println("5. Perform Manual Reshelving");
        System.out.println("6. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 45));
    }
    
    public void displayReportsMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("REPORTS", 35));
        System.out.println("1. Daily Sales Report");
        System.out.println("2. Stock Report");
        System.out.println("3. Reorder Report");
        System.out.println("4. Bill Report (PDF)");
        System.out.println("5. Custom Report");
        System.out.println("6. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 35));
    }
    
    public void displayCustomerManagementMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("CUSTOMER MANAGEMENT", 45));
        System.out.println("1. Register New Customer");
        System.out.println("2. Search Customer");
        System.out.println("3. Authenticate Customer");
        System.out.println("4. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 45));
    }
    public void manualShelvingMenu() {
        System.out.println("\n" + StringUtils.generateReportHeader("MANUAL RESHELVING", 45));
        System.out.println("1. Move Stock to POS Shelf");
        System.out.println("2. Move Stock to Web Shelf");
        System.out.println("3. Check Stock Status");
        System.out.println("4. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 45));
    }
}