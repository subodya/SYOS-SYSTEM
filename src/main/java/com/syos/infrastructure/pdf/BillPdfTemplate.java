package com.syos.infrastructure.pdf;

import com.syos.domain.entities.*;
import java.time.format.DateTimeFormatter;

public class BillPdfTemplate {
    
    public String generateSingleBillContent(Bill bill) {
        StringBuilder content = new StringBuilder();
        
        // Bill header
        content.append("SYOS OUTLET STORE\n");
        content.append("Official Sales Receipt\n");
        content.append("=".repeat(50)).append("\n\n");
        
        // Bill information
        content.append("Bill No: ").append(String.format("%06d", bill.getBillId())).append("\n");
        content.append("Date: ").append(bill.getBillDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        content.append("Transaction Type: ").append(bill.getTransactionType()).append("\n");
        if (bill.getCustomerId() != null) {
            content.append("Customer ID: ").append(bill.getCustomerId()).append("\n");
        }
        content.append("\n");
        
        // Items table header
        content.append(String.format("%-30s %5s %10s %12s\n", "ITEM", "QTY", "PRICE", "TOTAL"));
        content.append("-".repeat(60)).append("\n");
        
        // Items
        for (BillItem item : bill.getItems()) {
            String itemName = item.getItemName().length() > 29 ? 
                item.getItemName().substring(0, 26) + "..." : item.getItemName();
            
            content.append(String.format("%-30s %5s %10s %12s\n",
                itemName,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice()));
        }
        
        content.append("-".repeat(60)).append("\n");
        
        // Bill totals
        com.syos.domain.valueobjects.Money subtotal = bill.getTotalAmount().add(bill.getDiscountAmount());
        
        content.append(String.format("%47s %12s\n", "Subtotal:", subtotal));
        
        if (bill.getDiscountAmount().getAmount().compareTo(java.math.BigDecimal.ZERO) > 0) {
            content.append(String.format("%47s %12s\n", "Discount:", "-" + bill.getDiscountAmount()));
        }
        
        content.append("=".repeat(60)).append("\n");
        content.append(String.format("%47s %12s\n", "TOTAL:", bill.getTotalAmount()));
        content.append(String.format("%47s %12s\n", "Cash Tendered:", bill.getCashTendered()));
        content.append(String.format("%47s %12s\n", "Change:", bill.getChangeAmount()));
        
        // Footer
        content.append("\n");
        content.append("Thank you for shopping with SYOS!\n");
        content.append("Visit us again soon.\n");
        content.append("\n");
        content.append("System Generated Receipt\n");
        content.append("=".repeat(50)).append("\n");
        
        return content.toString();
    }
    
    public String generateDailyReportTemplate(java.time.LocalDate date, 
                                            java.util.List<Bill> bills,
                                            com.syos.domain.valueobjects.Money totalRevenue) {
        StringBuilder content = new StringBuilder();
        
        content.append("SYOS OUTLET STORE\n");
        content.append("Daily Sales Report\n");
        content.append("Date: ").append(date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))).append("\n");
        content.append("=".repeat(60)).append("\n\n");
        
        // Summary
        content.append("DAILY SUMMARY\n");
        content.append("-".repeat(30)).append("\n");
        content.append("Total Transactions: ").append(bills.size()).append("\n");
        content.append("Total Revenue: ").append(totalRevenue).append("\n");
        
        // Breakdown by transaction type
        long posCount = bills.stream().filter(b -> b.getTransactionType() == Bill.TransactionType.POS).count();
        long webCount = bills.stream().filter(b -> b.getTransactionType() == Bill.TransactionType.WEB).count();
        
        content.append("POS Transactions: ").append(posCount).append("\n");
        content.append("Web Transactions: ").append(webCount).append("\n\n");
        
        return content.toString();
    }
}