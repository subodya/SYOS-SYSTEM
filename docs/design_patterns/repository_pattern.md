classDiagram
    class IItemRepository {
        <<interface>>
        +save(Item item) void
        +findByCode(ItemCode itemCode) Optional~Item~
        +findAll() List~Item~
        +findByCategory(String category) List~Item~
        +update(Item item) void
        +delete(ItemCode itemCode) void
    }

    class IInventoryRepository {
        <<interface>>
        +saveBatch(BatchItem batch) void
        +findByItemCode(ItemCode itemCode) List~BatchItem~
        +findByStatus(BatchStatus status) List~BatchItem~
        +updateBatch(BatchItem batch) void
        +getTotalQuantityInStore(ItemCode itemCode) Quantity
        +getTotalQuantityOnShelf(ItemCode itemCode, BatchStatus shelfType) Quantity
        +findExpiredBatches() List~BatchItem~
        +findBatchesNeedingReorder() List~BatchItem~
    }

    class IBillRepository {
        <<interface>>
        +save(Bill bill) int
        +findByDate(LocalDate date) List~Bill~
        +findByTransactionType(TransactionType type) List~Bill~
        +findAll() List~Bill~
    }

    class ICustomerRepository {
        <<interface>>
        +save(Customer customer) int
        +findByUsername(String username) Optional~Customer~
        +findById(int customerId) Optional~Customer~
    }

    class ItemRepositoryImpl {
        -DatabaseConnection dbConnection
        +ItemRepositoryImpl()
        +save(Item item) void
        +findByCode(ItemCode itemCode) Optional~Item~
        +findAll() List~Item~
        +findByCategory(String category) List~Item~
        +update(Item item) void
        +delete(ItemCode itemCode) void
        -mapResultSetToItem(ResultSet rs) Item
    }

    class InventoryRepositoryImpl {
        -DatabaseConnection dbConnection
        +InventoryRepositoryImpl()
        +saveBatch(BatchItem batch) void
        +findByItemCode(ItemCode itemCode) List~BatchItem~
        +findByStatus(BatchStatus status) List~BatchItem~
        +updateBatch(BatchItem batch) void
        +getTotalQuantityInStore(ItemCode itemCode) Quantity
        +getTotalQuantityOnShelf(ItemCode itemCode, BatchStatus shelfType) Quantity
        +findExpiredBatches() List~BatchItem~
        +findBatchesNeedingReorder() List~BatchItem~
        -mapResultSetToBatchItem(ResultSet rs) BatchItem
    }

    IItemRepository <|.. ItemRepositoryImpl : implements
    IInventoryRepository <|.. InventoryRepositoryImpl : implements
    IBillRepository <|.. BillRepositoryImpl : implements
    ICustomerRepository <|.. CustomerRepositoryImpl : implements