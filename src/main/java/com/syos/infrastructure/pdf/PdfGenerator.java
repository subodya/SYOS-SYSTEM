package com.syos.infrastructure.pdf;

import com.syos.domain.entities.*;
import com.syos.infrastructure.config.AppConfig;
import java.io.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PdfGenerator {
    private final AppConfig appConfig;
    private final BillPdfTemplate billTemplate;
    
    public PdfGenerator() {
        this.appConfig = AppConfig.getInstance();
        this.billTemplate = new BillPdfTemplate();
    }
    
    public void generateBillReport(List<Bill> bills, String filename) throws IOException {
        String outputPath = appConfig.getReportsDirectory() + "/" + filename;
        
        // Create reports directory if it doesn't exist
        File reportsDir = new File(appConfig.getReportsDirectory());
        if (!reportsDir.exists()) {
            reportsDir.mkdirs();
        }
        
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath))) {
            writer.write(generateBillReportContent(bills));
        }
        
        System.out.println("Bill report generated: " + outputPath);
    }
    
    public void generateSingleBillPdf(Bill bill, String filename) throws IOException {
        String outputPath = appConfig.getReportsDirectory() + "/" + filename;
        
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath))) {
            writer.write(billTemplate.generateSingleBillContent(bill));
        }
    }
    
    private String generateBillReportContent(List<Bill> bills) {
        StringBuilder content = new StringBuilder();
        
        // Header
        content.append("SYOS OUTLET STORE - COMPREHENSIVE BILL REPORT\n");
        content.append("Generated on: ")
               .append(java.time.LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
               .append("\n");
        content.append("=".repeat(80)).append("\n\n");
        
        // Summary
        content.append("REPORT SUMMARY\n");
        content.append("-".repeat(40)).append("\n");
        content.append("Total Bills: ").append(bills.size()).append("\n");
        
        // Calculate totals by transaction type
        long posBills = bills.stream().filter(b -> b.getTransactionType() == Bill.TransactionType.POS).count();
        long webBills = bills.stream().filter(b -> b.getTransactionType() == Bill.TransactionType.WEB).count();
        
        content.append("POS Bills: ").append(posBills).append("\n");
        content.append("Web Bills: ").append(webBills).append("\n");
        
        // Total revenue
        com.syos.domain.valueobjects.Money totalRevenue = bills.stream()
            .map(Bill::getTotalAmount)
            .reduce(com.syos.domain.valueobjects.Money.zero(), 
                   com.syos.domain.valueobjects.Money::add);
        
        content.append("Total Revenue: ").append(totalRevenue).append("\n\n");
        
        // Individual bills
        content.append("DETAILED BILL INFORMATION\n");
        content.append("=".repeat(80)).append("\n");
        
        for (Bill bill : bills) {
            content.append(formatBillDetails(bill));
            content.append("-".repeat(50)).append("\n");
        }
        
        content.append("\nEND OF REPORT\n");
        return content.toString();
    }
    
    private String formatBillDetails(Bill bill) {
        StringBuilder details = new StringBuilder();
        
        details.append("BILL ID: ").append(bill.getBillId()).append("\n");
        details.append("DATE: ").append(bill.getBillDate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n");
        details.append("TYPE: ").append(bill.getTransactionType()).append("\n");
        details.append("CUSTOMER ID: ").append(bill.getCustomerId() != null ? bill.getCustomerId() : "N/A").append("\n");
        details.append("\nITEMS:\n");
        
        for (BillItem item : bill.getItems()) {
            details.append(String.format("  - %s x %s @ %s = %s\n",
                item.getItemName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice()));
        }
        
        details.append(String.format("\nTOTAL: %s\n", bill.getTotalAmount()));
        details.append(String.format("DISCOUNT: %s\n", bill.getDiscountAmount()));
        details.append(String.format("CASH TENDERED: %s\n", bill.getCashTendered()));
        details.append(String.format("CHANGE: %s\n", bill.getChangeAmount()));
        details.append("\n");
        
        return details.toString();
    }
}