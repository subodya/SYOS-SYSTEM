package com.syos.application.factories;

import com.syos.application.services.*;
import com.syos.application.usecases.*;
import com.syos.infrastructure.persistence.repositories.*;
import java.sql.SQLException;

public class ComponentFactory {
    private static ComponentFactory instance;
    
    private ComponentFactory() {}
    
    public static synchronized ComponentFactory getInstance() {
        if (instance == null) {
            instance = new ComponentFactory();
        }
        return instance;
    }
    
    public ItemRepositoryImpl createItemRepository() throws SQLException {
        return new ItemRepositoryImpl();
    }
    
    public InventoryRepositoryImpl createInventoryRepository() throws SQLException {
        return new InventoryRepositoryImpl();
    }
    
    public BillRepositoryImpl createBillRepository() throws SQLException {
        return new BillRepositoryImpl();
    }
    
    public CustomerRepositoryImpl createCustomerRepository() throws SQLException {
        return new CustomerRepositoryImpl();
    }
    
    public CategoryRepositoryImpl createCategoryRepository() throws SQLException {
        return new CategoryRepositoryImpl();
    }
    
    public POSBillProcessor createPOSBillProcessor() throws SQLException {
        return new POSBillProcessor(
            createItemRepository(),
            createInventoryRepository(),
            createBillRepository()
        );
    }
    
    public WebBillProcessor createWebBillProcessor() throws SQLException {
        return new WebBillProcessor(
            createItemRepository(),
            createInventoryRepository(),
            createBillRepository()
        );
    }
    
    public CheckoutUseCase createCheckoutUseCase() throws SQLException {
        return new CheckoutUseCase(
            createPOSBillProcessor(),
            createWebBillProcessor(),
            new CashPaymentStrategy()
        );
    }
    
    public StockManagementUseCase createStockManagementUseCase() throws SQLException {
        return new StockManagementUseCase(
            createInventoryRepository(),
            createItemRepository()
        );
    }
    
    public ItemManagementUseCase createItemManagementUseCase() throws SQLException {
        return new ItemManagementUseCase(
            createItemRepository(),
            createCategoryRepository()
        );
    }
    
    public ReportService createReportService() throws SQLException {
        return new ReportService(
            createItemRepository(),
            createInventoryRepository(),
            createBillRepository()
        );
    }
}