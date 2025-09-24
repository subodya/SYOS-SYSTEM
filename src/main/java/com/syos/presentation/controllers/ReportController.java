package com.syos.presentation.controllers;

import com.syos.application.usecases.ReportGenerationUseCase;
import com.syos.application.factories.ComponentFactory;
import com.syos.application.dto.ReportDto.*;
import com.syos.infrastructure.pdf.PdfGenerator;
import com.syos.infrastructure.config.AppConfig;
import com.syos.infrastructure.utils.StringUtils;
import com.syos.infrastructure.utils.DateUtils;
import com.syos.domain.entities.Bill;
import com.syos.domain.valueobjects.Money;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.sql.SQLException;

/**
 * Controller for handling report generation and management
 * Coordinates report generation, formatting, and output
 */
public class ReportController {
    private static final Logger LOGGER = Logger.getLogger(ReportController.class.getName());
    
    private final ReportGenerationUseCase reportGenerationUseCase;
    private final PdfGenerator pdfGenerator;
    @SuppressWarnings("unused")
    private final AppConfig appConfig;
    private final ComponentFactory componentFactory;
    
    public ReportController() throws SQLException {
        this.componentFactory = ComponentFactory.getInstance();
        this.reportGenerationUseCase = new ReportGenerationUseCase(
            componentFactory.createItemRepository(),
            componentFactory.createInventoryRepository(),
            componentFactory.createBillRepository()
        );
        this.pdfGenerator = new PdfGenerator();
        this.appConfig = AppConfig.getInstance();
        
        LOGGER.info("ReportController initialized successfully");
    }
    
    /**
     * Generate daily sales report
     */
    public DailySalesReportResult generateDailySalesReport(LocalDate date) {
        try {
            LOGGER.info("Generating daily sales report for: " + date);
            
            if (date == null) {
                date = LocalDate.now();
            }
            
            if (date.isAfter(LocalDate.now())) {
                return DailySalesReportResult.failure("Cannot generate report for future dates");
            }
            
            DailySalesReportDto reportData = reportGenerationUseCase.generateDailySalesReport(date);
            String formattedReport = formatDailySalesReport(reportData);
            
            LOGGER.info("Daily sales report generated successfully for: " + date);
            return DailySalesReportResult.success(reportData, formattedReport);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate daily sales report", e);
            return DailySalesReportResult.failure("Failed to generate daily sales report: " + e.getMessage());
        }
    }
    
    /**
     * Generate stock report
     */
    public StockReportResult generateStockReport() {
        try {
            LOGGER.info("Generating stock report");
            
            StockReportDto reportData = reportGenerationUseCase.generateStockReport();
            String formattedReport = formatStockReport(reportData);
            
            LOGGER.info("Stock report generated successfully");
            return StockReportResult.success(reportData, formattedReport);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate stock report", e);
            return StockReportResult.failure("Failed to generate stock report: " + e.getMessage());
        }
    }
    
    /**
     * Generate reorder report
     */
    public ReorderReportResult generateReorderReport() {
        try {
            LOGGER.info("Generating reorder report");
            
            ReorderReportDto reportData = reportGenerationUseCase.generateReorderReport();
            String formattedReport = formatReorderReport(reportData);
            
            LOGGER.info("Reorder report generated successfully");
            return ReorderReportResult.success(reportData, formattedReport);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate reorder report", e);
            return ReorderReportResult.failure("Failed to generate reorder report: " + e.getMessage());
        }
    }
    
    /**
     * Generate bill report as PDF
     */
    public BillReportResult generateBillReportPDF(LocalDate startDate, LocalDate endDate) {
        try {
            LOGGER.info("Generating bill report PDF");
            
            LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now().minusDays(30);
            LocalDate effectiveEnd   = (endDate   != null) ? endDate   : LocalDate.now();

            if (effectiveStart.isAfter(effectiveEnd)) {
                return BillReportResult.failure("Start date cannot be after end date");
            }

            // Get bills for the date range
            List<Bill> bills = componentFactory.createBillRepository().findAll()
                .stream()
                .filter(bill -> {
                    LocalDate billDate = bill.getBillDate().toLocalDate();
                    return !billDate.isBefore(effectiveStart) && !billDate.isAfter(effectiveEnd);
                })
                .collect(Collectors.toList());
            
            String filename = String.format("bills_report_%s_to_%s.pdf",
                effectiveStart.toString().replace("-", ""),
                effectiveEnd.toString().replace("-", ""));
            
            pdfGenerator.generateBillReport(bills, filename);
            
            LOGGER.info("Bill report PDF generated: " + filename);
            return BillReportResult.success(filename, bills.size());
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate bill report PDF", e);
            return BillReportResult.failure("Failed to generate bill report PDF: " + e.getMessage());
        }
    }
    
    /**
     * Generate custom transaction summary report
     */
    public TransactionSummaryResult generateTransactionSummary(LocalDate startDate, LocalDate endDate) {
        try {
            LOGGER.info("Generating transaction summary");
            
            LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now().minusDays(7);
            LocalDate effectiveEnd   = (endDate   != null) ? endDate   : LocalDate.now();
        
        // Get bills for the period
        List<Bill> bills = componentFactory.createBillRepository().findAll()
            .stream()
            .filter(bill -> {
                LocalDate billDate = bill.getBillDate().toLocalDate();
                return !billDate.isBefore(effectiveStart) && !billDate.isAfter(effectiveEnd);
            })
                .collect(Collectors.toList());
            
            TransactionSummary summary = calculateTransactionSummary(bills, effectiveStart, effectiveEnd);
            String formattedSummary = formatTransactionSummary(summary);
            
            return TransactionSummaryResult.success(summary, formattedSummary);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate transaction summary", e);
            return TransactionSummaryResult.failure("Failed to generate transaction summary: " + e.getMessage());
        }
    }
    
    // ============================================================================
    // FORMATTING METHODS
    // ============================================================================
    
    private String formatDailySalesReport(DailySalesReportDto reportData) {
        StringBuilder report = new StringBuilder();
        
        report.append(StringUtils.generateReportHeader(
            "DAILY SALES REPORT - " + DateUtils.formatDateForDisplay(reportData.getReportDate()), 80));
        report.append("\n");
        
        // Summary
        report.append("SUMMARY\n");
        report.append(StringUtils.repeat("-", 40)).append("\n");
        report.append(String.format("Total Bills: %d\n", reportData.getTotalBills()));
        report.append(String.format("Total Revenue: %s\n", reportData.getTotalRevenue()));
        
        // Transaction type breakdown
        for (var entry : reportData.getTransactionSummaries().entrySet()) {
            TransactionSummaryDto summary = entry.getValue();
            report.append(String.format("%s Transactions: %d (Revenue: %s)\n", 
                entry.getKey(), summary.getCount(), summary.getRevenue()));
        }
        
        report.append("\n");
        
        // Items sold
        if (!reportData.getSalesItems().isEmpty()) {
            report.append("ITEMS SOLD\n");
            report.append(StringUtils.repeat("-", 80)).append("\n");
            report.append(String.format("%-20s %-30s %-10s %-15s\n", 
                "Item Code", "Item Name", "Quantity", "Revenue"));
            report.append(StringUtils.repeat("-", 80)).append("\n");
            
            for (SalesItemDto item : reportData.getSalesItems()) {
                report.append(String.format("%-20s %-30s %-10s %-15s\n",
                    item.getItemCode(),
                    StringUtils.truncate(item.getItemName(), 28),
                    item.getTotalQuantity(),
                    item.getTotalRevenue()));
            }
        }
        
        report.append("\n");
        report.append("Report generated on: ").append(DateUtils.formatDateTimeForDisplay(LocalDateTime.now()));
        
        return report.toString();
    }
    
    private String formatStockReport(StockReportDto reportData) {
        StringBuilder report = new StringBuilder();
        
        report.append(StringUtils.generateReportHeader("STOCK REPORT", 100));
        report.append("\n");
        
        // Stock summary
        report.append("INVENTORY SUMMARY\n");
        report.append(StringUtils.repeat("-", 100)).append("\n");
        report.append(String.format("%-20s %-30s %-12s %-12s %-12s %-12s\n", 
            "Item Code", "Item Name", "Store", "POS Shelf", "Web Shelf", "Total"));
        report.append(StringUtils.repeat("-", 100)).append("\n");
        
        for (StockItemDto item : reportData.getStockItems()) {
            report.append(String.format("%-20s %-30s %-12s %-12s %-12s %-12s\n",
                item.getItemCode(),
                StringUtils.truncate(item.getItemName(), 28),
                item.getStoreQuantity(),
                item.getPosShelfQuantity(),
                item.getWebShelfQuantity(),
                item.getTotalQuantity()));
        }
        
        report.append("\n");
        
        // Batch details
        if (!reportData.getBatchDetails().isEmpty()) {
            report.append("BATCH DETAILS\n");
            report.append(StringUtils.repeat("-", 90)).append("\n");
            report.append(String.format("%-10s %-20s %-12s %-12s %-10s %-15s\n",
                "Batch ID", "Item Code", "Purchase", "Expiry", "Quantity", "Status"));
            report.append(StringUtils.repeat("-", 90)).append("\n");
            
            for (BatchStockDto batch : reportData.getBatchDetails()) {
                String expiryDisplay = batch.getExpiryDate() != null ? 
                    DateUtils.formatDateForDisplay(batch.getExpiryDate()) : "N/A";
                
                report.append(String.format("%-10d %-20s %-12s %-12s %-10s %-15s%s\n",
                    batch.getBatchId(),
                    batch.getItemCode(),
                    DateUtils.formatDateForDisplay(batch.getPurchaseDate()),
                    expiryDisplay,
                    batch.getQuantity(),
                    batch.getStatus(),
                    batch.isExpiringSoon() ? " (EXPIRING SOON)" : ""));
            }
        }
        
        report.append("\n");
        report.append("Report generated on: ").append(DateUtils.formatDateTimeForDisplay(reportData.getReportDate()));
        
        return report.toString();
    }
    
    private String formatReorderReport(ReorderReportDto reportData) {
        StringBuilder report = new StringBuilder();
        
        report.append(StringUtils.generateReportHeader("REORDER REPORT", 90));
        report.append("\n");
        
        if (reportData.getReorderItems().isEmpty()) {
            report.append("All items are adequately stocked.\n");
        } else {
            report.append("ITEMS NEEDING REORDER\n");
            report.append(StringUtils.repeat("-", 90)).append("\n");
            report.append(String.format("%-20s %-30s %-12s %-12s %-10s %-10s\n",
                "Item Code", "Item Name", "Current", "Reorder Lvl", "Priority", "Category"));
            report.append(StringUtils.repeat("-", 90)).append("\n");
            
            for (ReorderItemDto item : reportData.getReorderItems()) {
                report.append(String.format("%-20s %-30s %-12s %-12s %-10s %-10s\n",
                    item.getItemCode(),
                    StringUtils.truncate(item.getItemName(), 28),
                    item.getCurrentStock(),
                    item.getReorderLevel(),
                    item.getPriority(),
                    item.getCategory()));
            }
            
            report.append("\n");
            report.append("RECOMMENDATION: Please reorder the above items immediately.\n");
            
            // Priority summary
            Map<String, Long> priorityCount = reportData.getReorderItems().stream()
                .collect(Collectors.groupingBy(ReorderItemDto::getPriority, Collectors.counting()));
            
            report.append("\nPRIORITY BREAKDOWN:\n");
            priorityCount.forEach((priority, count) -> 
                report.append(String.format("- %s: %d items\n", priority, count)));
        }
        
        report.append("\n");
        report.append("Report generated on: ").append(DateUtils.formatDateTimeForDisplay(reportData.getReportDate()));
        
        return report.toString();
    }
    
    private TransactionSummary calculateTransactionSummary(List<Bill> bills, LocalDate startDate, LocalDate endDate) {
        int totalTransactions = bills.size();
        Money totalRevenue = bills.stream()
            .map(Bill::getTotalAmount)
            .reduce(Money.zero(), Money::add);
        
        long posTransactions = bills.stream()
            .filter(bill -> bill.getTransactionType() == Bill.TransactionType.POS)
            .count();
        
        Money posRevenue = bills.stream()
            .filter(bill -> bill.getTransactionType() == Bill.TransactionType.POS)
            .map(Bill::getTotalAmount)
            .reduce(Money.zero(), Money::add);
        
        long webTransactions = bills.stream()
            .filter(bill -> bill.getTransactionType() == Bill.TransactionType.WEB)
            .count();
        
        Money webRevenue = bills.stream()
            .filter(bill -> bill.getTransactionType() == Bill.TransactionType.WEB)
            .map(Bill::getTotalAmount)
            .reduce(Money.zero(), Money::add);
        
        double averageTransactionValue = totalTransactions > 0 ? 
            totalRevenue.getAmount().doubleValue() / totalTransactions : 0.0;
        
        return new TransactionSummary(startDate, endDate, totalTransactions, totalRevenue,
            (int)posTransactions, posRevenue, (int)webTransactions, webRevenue, averageTransactionValue);
    }
    
    private String formatTransactionSummary(TransactionSummary summary) {
        StringBuilder report = new StringBuilder();
        
        String dateRange = DateUtils.formatDateForDisplay(summary.getStartDate()) + 
            " to " + DateUtils.formatDateForDisplay(summary.getEndDate());
        
        report.append(StringUtils.generateReportHeader(
            "TRANSACTION SUMMARY - " + dateRange, 70));
        report.append("\n");
        
        report.append("OVERALL SUMMARY\n");
        report.append(StringUtils.repeat("-", 40)).append("\n");
        report.append(String.format("Total Transactions: %d\n", summary.getTotalTransactions()));
        report.append(String.format("Total Revenue: %s\n", summary.getTotalRevenue()));
        report.append(String.format("Average Transaction: Rs. %.2f\n", summary.getAverageTransactionValue()));
        report.append("\n");
        
        report.append("BY TRANSACTION TYPE\n");
        report.append(StringUtils.repeat("-", 40)).append("\n");
        report.append(String.format("POS Transactions: %d (Revenue: %s)\n", 
            summary.getPosTransactions(), summary.getPosRevenue()));
        report.append(String.format("Web Transactions: %d (Revenue: %s)\n", 
            summary.getWebTransactions(), summary.getWebRevenue()));
        
        if (summary.getTotalTransactions() > 0) {
            double posPercentage = (summary.getPosTransactions() * 100.0) / summary.getTotalTransactions();
            double webPercentage = (summary.getWebTransactions() * 100.0) / summary.getTotalTransactions();
            
            report.append("\n");
            report.append(String.format("POS: %.1f%% of transactions\n", posPercentage));
            report.append(String.format("Web: %.1f%% of transactions\n", webPercentage));
        }
        
        report.append("\n");
        report.append("Report generated on: ").append(DateUtils.formatDateTimeForDisplay(LocalDateTime.now()));
        
        return report.toString();
    }
    
    // ============================================================================
    // RESULT CLASSES
    // ============================================================================
    
    public static class DailySalesReportResult {
        private final boolean success;
        private final String message;
        private final DailySalesReportDto reportData;
        private final String formattedReport;
        
        private DailySalesReportResult(boolean success, String message, 
                                     DailySalesReportDto reportData, String formattedReport) {
            this.success = success;
            this.message = message;
            this.reportData = reportData;
            this.formattedReport = formattedReport;
        }
        
        public static DailySalesReportResult success(DailySalesReportDto reportData, String formattedReport) {
            return new DailySalesReportResult(true, "Report generated successfully", reportData, formattedReport);
        }
        
        public static DailySalesReportResult failure(String message) {
            return new DailySalesReportResult(false, message, null, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public DailySalesReportDto getReportData() { return reportData; }
        public String getFormattedReport() { return formattedReport; }
    }
    
    public static class StockReportResult {
        private final boolean success;
        private final String message;
        private final StockReportDto reportData;
        private final String formattedReport;
        
        private StockReportResult(boolean success, String message, 
                                StockReportDto reportData, String formattedReport) {
            this.success = success;
            this.message = message;
            this.reportData = reportData;
            this.formattedReport = formattedReport;
        }
        
        public static StockReportResult success(StockReportDto reportData, String formattedReport) {
            return new StockReportResult(true, "Report generated successfully", reportData, formattedReport);
        }
        
        public static StockReportResult failure(String message) {
            return new StockReportResult(false, message, null, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public StockReportDto getReportData() { return reportData; }
        public String getFormattedReport() { return formattedReport; }
    }
    
    public static class ReorderReportResult {
        private final boolean success;
        private final String message;
        private final ReorderReportDto reportData;
        private final String formattedReport;
        
        private ReorderReportResult(boolean success, String message, 
                                  ReorderReportDto reportData, String formattedReport) {
            this.success = success;
            this.message = message;
            this.reportData = reportData;
            this.formattedReport = formattedReport;
        }
        
        public static ReorderReportResult success(ReorderReportDto reportData, String formattedReport) {
            return new ReorderReportResult(true, "Report generated successfully", reportData, formattedReport);
        }
        
        public static ReorderReportResult failure(String message) {
            return new ReorderReportResult(false, message, null, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public ReorderReportDto getReportData() { return reportData; }
        public String getFormattedReport() { return formattedReport; }
    }
    
    public static class BillReportResult {
        private final boolean success;
        private final String message;
        private final String filename;
        private final int billCount;
        
        private BillReportResult(boolean success, String message, String filename, int billCount) {
            this.success = success;
            this.message = message;
            this.filename = filename;
            this.billCount = billCount;
        }
        
        public static BillReportResult success(String filename, int billCount) {
            return new BillReportResult(true, "PDF report generated successfully", filename, billCount);
        }
        
        public static BillReportResult failure(String message) {
            return new BillReportResult(false, message, null, 0);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getFilename() { return filename; }
        public int getBillCount() { return billCount; }
    }
    
    public static class TransactionSummaryResult {
        private final boolean success;
        private final String message;
        private final TransactionSummary summary;
        private final String formattedSummary;
        
        private TransactionSummaryResult(boolean success, String message, 
                                       TransactionSummary summary, String formattedSummary) {
            this.success = success;
            this.message = message;
            this.summary = summary;
            this.formattedSummary = formattedSummary;
        }
        
        public static TransactionSummaryResult success(TransactionSummary summary, String formattedSummary) {
            return new TransactionSummaryResult(true, "Summary generated successfully", summary, formattedSummary);
        }
        
        public static TransactionSummaryResult failure(String message) {
            return new TransactionSummaryResult(false, message, null, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public TransactionSummary getSummary() { return summary; }
        public String getFormattedSummary() { return formattedSummary; }
    }
    
    public static class TransactionSummary {
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final int totalTransactions;
        private final Money totalRevenue;
        private final int posTransactions;
        private final Money posRevenue;
        private final int webTransactions;
        private final Money webRevenue;
        private final double averageTransactionValue;
        
        public TransactionSummary(LocalDate startDate, LocalDate endDate, int totalTransactions, 
                                Money totalRevenue, int posTransactions, Money posRevenue,
                                int webTransactions, Money webRevenue, double averageTransactionValue) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.totalTransactions = totalTransactions;
            this.totalRevenue = totalRevenue;
            this.posTransactions = posTransactions;
            this.posRevenue = posRevenue;
            this.webTransactions = webTransactions;
            this.webRevenue = webRevenue;
            this.averageTransactionValue = averageTransactionValue;
        }
        
        // Getters
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public int getTotalTransactions() { return totalTransactions; }
        public Money getTotalRevenue() { return totalRevenue; }
        public int getPosTransactions() { return posTransactions; }
        public Money getPosRevenue() { return posRevenue; }
        public int getWebTransactions() { return webTransactions; }
        public Money getWebRevenue() { return webRevenue; }
        public double getAverageTransactionValue() { return averageTransactionValue; }
    }
}