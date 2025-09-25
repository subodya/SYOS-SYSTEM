sequenceDiagram
    participant C as Cashier
    participant CLI as CLI Interface
    participant UC as CheckoutUseCase
    participant BP as POSBillProcessor
    participant IR as ItemRepository
    participant InvR as InventoryRepository
    participant BR as BillRepository
    participant PS as PaymentStrategy
    participant DB as Database

    C->>CLI: Enter item codes and quantities
    CLI->>CLI: Validate input format
    CLI->>UC: processCheckout(items, discount, cash, false)
    
    UC->>BP: processBill(itemRequests)
    BP->>IR: findByCode(itemCode)
    IR->>DB: SELECT from items
    DB-->>IR: item data
    IR-->>BP: Item object
    
    BP->>InvR: getTotalQuantityOnShelf(itemCode, SHELF_POS)
    InvR->>DB: SELECT SUM(quantity) from inventory
    DB-->>InvR: available quantity
    InvR-->>BP: Quantity object
    
    BP->>BP: validateItems(itemRequests)
    
    alt Sufficient Stock
        BP->>InvR: updateBatch(reduce quantities)
        InvR->>DB: UPDATE inventory SET quantity
        DB-->>InvR: success
        
        BP->>BP: createBillItems(itemRequests)
        BP->>BP: createBill(billItems)
        BP->>BR: save(bill)
        BR->>DB: INSERT INTO bills, bill_items
        DB-->>BR: billId
        BR-->>BP: saved bill
        BP-->>UC: processed bill
        
        UC->>PS: processPayment(total, tendered)
        PS-->>UC: payment success
        UC-->>CLI: checkout result
        CLI->>CLI: displayBill(bill)
        CLI-->>C: Show bill and change
    else Insufficient Stock
        BP-->>UC: InsufficientStockException
        UC-->>CLI: error message
        CLI-->>C: Display stock error
    end