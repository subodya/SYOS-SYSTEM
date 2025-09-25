
```
Project.SYOS
├─ backup
├─ docs
│  ├─ architecture
│  │  ├─ class_diagrams.md
│  │  ├─ component_diagram.md
│  │  └─ sequence_diagrams.md
│  ├─ business_requirements
│  │  ├─ item_coding_system.md
│  │  └─ stock_management_rules.md
│  └─ design_patterns
│     ├─ all_patterns_overview.md
│     ├─ repository_pattern.md
│     └─ strategy_pattern.md
├─ lib
├─ pom.xml
├─ src
│  ├─ main
│  │  ├─ java
│  │  │  └─ com
│  │  │     └─ syos
│  │  │        ├─ application
│  │  │        │  ├─ commands
│  │  │        │  │  ├─ AddInventoryCommand.java
│  │  │        │  │  ├─ CheckoutCommand.java
│  │  │        │  │  ├─ Command.java
│  │  │        │  │  └─ CommandInvoker.java
│  │  │        │  ├─ dto
│  │  │        │  │  ├─ BillItemRequest.java
│  │  │        │  │  ├─ CheckoutRequest.java
│  │  │        │  │  ├─ InventoryBatchDto.java
│  │  │        │  │  └─ ReportDto.java
│  │  │        │  ├─ factories
│  │  │        │  │  ├─ BillProcessorFactory.java
│  │  │        │  │  ├─ ComponentFactory.java
│  │  │        │  │  └─ PaymentStrategyFactory.java
│  │  │        │  ├─ services
│  │  │        │  │  ├─ BillingService.java
│  │  │        │  │  ├─ BillProcessor.java
│  │  │        │  │  ├─ CardPaymentStrategy.java
│  │  │        │  │  ├─ CashPaymentStrategy.java
│  │  │        │  │  ├─ InventoryService.java
│  │  │        │  │  ├─ PaymentStrategy.java
│  │  │        │  │  ├─ POSBillProcessor.java
│  │  │        │  │  ├─ ReorderAlertObserver.java
│  │  │        │  │  ├─ ReportService.java
│  │  │        │  │  ├─ StockLevelMonitor.java
│  │  │        │  │  └─ WebBillProcessor.java
│  │  │        │  └─ usecases
│  │  │        │     ├─ CheckoutUseCase.java
│  │  │        │     ├─ CustomerRegistrationUseCase.java
│  │  │        │     ├─ ItemManagementUseCase.java
│  │  │        │     ├─ ReportGenerationUseCase.java
│  │  │        │     └─ StockManagementUseCase.java
│  │  │        ├─ builders
│  │  │        │  ├─ BillBuilder.java
│  │  │        │  ├─ InventoryBatchBuilder.java
│  │  │        │  └─ ItemBuilder.java
│  │  │        ├─ domain
│  │  │        │  ├─ entities
│  │  │        │  │  ├─ BatchItem.java
│  │  │        │  │  ├─ Bill.java
│  │  │        │  │  ├─ BillItem.java
│  │  │        │  │  ├─ Category.java
│  │  │        │  │  ├─ Customer.java
│  │  │        │  │  └─ Item.java
│  │  │        │  ├─ exceptions
│  │  │        │  │  ├─ InsufficientStockException.java
│  │  │        │  │  ├─ InvalidItemCodeException.java
│  │  │        │  │  ├─ ItemNotFoundException.java
│  │  │        │  │  └─ PaymentProcessingException.java
│  │  │        │  ├─ interfaces
│  │  │        │  │  ├─ IBillRepository.java
│  │  │        │  │  ├─ ICategoryRepository.java
│  │  │        │  │  ├─ ICustomerRepository.java
│  │  │        │  │  ├─ IInventoryRepository.java
│  │  │        │  │  └─ IItemRepository.java
│  │  │        │  ├─ services
│  │  │        │  │  ├─ ItemValidationService.java
│  │  │        │  │  └─ StockRotationService.java
│  │  │        │  └─ valueobjects
│  │  │        │     ├─ ItemCode.java
│  │  │        │     ├─ Money.java
│  │  │        │     └─ Quantity.java
│  │  │        ├─ infrastructure
│  │  │        │  ├─ config
│  │  │        │  │  ├─ AppConfig.java
│  │  │        │  │  └─ DatabaseConfig.java
│  │  │        │  ├─ pdf
│  │  │        │  │  ├─ BillPdfTemplate.java
│  │  │        │  │  └─ PdfGenerator.java
│  │  │        │  ├─ persistence
│  │  │        │  │  ├─ DatabaseConnection.java
│  │  │        │  │  ├─ DatabaseInitializer.java
│  │  │        │  │  └─ repositories
│  │  │        │  │     ├─ BillRepositoryImpl.java
│  │  │        │  │     ├─ CategoryRepositoryImpl.java
│  │  │        │  │     ├─ CustomerRepositoryImpl.java
│  │  │        │  │     ├─ InventoryRepositoryImpl.java
│  │  │        │  │     └─ ItemRepositoryImpl.java
│  │  │        │  └─ utils
│  │  │        │     ├─ DateUtils.java
│  │  │        │     ├─ StringUtils.java
│  │  │        │     └─ ValidationUtils.java
│  │  │        ├─ presentation
│  │  │        │  ├─ cli
│  │  │        │  │  ├─ ConsoleUtils.java
│  │  │        │  │  ├─ InputValidator.java
│  │  │        │  │  ├─ MenuSystem.java
│  │  │        │  │  └─ POSInterface.java
│  │  │        │  ├─ controllers
│  │  │        │  │  ├─ CheckoutController.java
│  │  │        │  │  ├─ InventoryController.java
│  │  │        │  │  └─ ReportController.java
│  │  │        │  └─ validation
│  │  │        │     ├─ ItemExistsValidator.java
│  │  │        │     ├─ ItemValidationHandler.java
│  │  │        │     ├─ StockAvailabilityValidator.java
│  │  │        │     └─ ValidationChain.java
│  │  │        └─ SYOSApplication.java
│  │  └─ resources
│  │     ├─ config
│  │     ├─ database
│  │     │  ├─ sample_data.sql
│  │     │  ├─ schema.sql
│  │     │  └─ triggers.sql
│  │     └─ templates
│  │        └─ bill_template.html
│  └─ test
│     └─ java
│        └─ com
│           └─ syos
│              ├─ application
│              │  ├─ services
│              │  │  ├─ BillProcessorTest.java
│              │  │  └─ PaymentStrategyTest.java
│              │  └─ usecases
│              │     ├─ CheckoutUseCaseTest.java
│              │     └─ StockManagementUseCaseTest.java
│              ├─ domain
│              │  ├─ entities
│              │  │  ├─ BatchItemTest.java
│              │  │  ├─ BillTest.java
│              │  │  ├─ CustomerTest.java
│              │  │  └─ ItemTest.java
│              │  └─ valueobjects
│              │     ├─ ItemCodeTest.java
│              │     ├─ MoneyTest.java
│              │     └─ QuantityTest.java
│              ├─ infrastructure
│              │  └─ repositories
│              │     ├─ InventoryRepositoryImplTest.java
│              │     └─ ItemRepositoryImplTest.java
│              ├─ integration
│              │  ├─ CheckoutIntegrationTest.java
│              │  └─ InventoryManagementTest.java
│              └─ TestSuiteRunner.java
└─ temp

```