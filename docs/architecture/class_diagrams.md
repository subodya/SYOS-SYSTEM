classDiagram
    class ItemCode {
        -String category
        -String subCategory  
        -String itemId
        -String attributes
        -String fullCode
        +ItemCode(category, subCategory, itemId, attributes)
        +fromString(codeString) ItemCode
        +getFullCode() String
        +equals(Object) boolean
        +hashCode() int
    }
    
    class Item {
        -ItemCode itemCode
        -String itemName
        -Money basePrice
        -Quantity reorderLevel
        -String unitType
        -String category
        +Item(itemCode, itemName, basePrice, reorderLevel, unitType, category)
        +getItemCode() ItemCode
        +getItemName() String
        +getBasePrice() Money
    }
    
    class BatchItem {
        -int batchId
        -ItemCode itemCode
        -LocalDate purchaseDate
        -LocalDate expiryDate
        -Quantity quantity
        -Money costPrice
        -BatchStatus status
        +isExpired() boolean
        +isExpiringSoon(int) boolean
        +reduceQuantity(Quantity) void
        +updateStatus(BatchStatus) void
    }
    
    class Bill {
        -int billId
        -LocalDateTime billDate
        -TransactionType transactionType
        -List~BillItem~ items
        -Money totalAmount
        -Money discountAmount
        -Money cashTendered
        -Money changeAmount
        -Integer customerId
        +Bill(billId, transactionType, items, discountAmount, cashTendered, customerId)
        +calculateTotal() Money
    }
    
    class Money {
        -BigDecimal amount
        +Money(BigDecimal)
        +Money(double)
        +add(Money) Money
        +subtract(Money) Money
        +multiply(int) Money
        +isGreaterThanOrEqual(Money) boolean
    }
    
    class Quantity {
        -int value
        +Quantity(int)
        +add(Quantity) Quantity
        +subtract(Quantity) Quantity
        +isGreaterThan(Quantity) boolean
        +isZero() boolean
    }
    
    ItemCode --* Item
    Money --* Item
    Quantity --* Item
    ItemCode --* BatchItem
    Money --* BatchItem  
    Quantity --* BatchItem
    Bill --* BillItem
    ItemCode --* BillItem
    Money --* BillItem
    Quantity --* BillItem