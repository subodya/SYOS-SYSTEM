package com.syos.application.commands;

import com.syos.application.usecases.StockManagementUseCase;
import com.syos.application.dto.InventoryBatchDto;

public class AddInventoryCommand implements Command {
    private final StockManagementUseCase stockManagementUseCase;
    private final InventoryBatchDto batchDto;
    
    public AddInventoryCommand(StockManagementUseCase stockManagementUseCase, 
                              InventoryBatchDto batchDto) {
        this.stockManagementUseCase = stockManagementUseCase;
        this.batchDto = batchDto;
    }
    
    @Override
    public void execute() {
        stockManagementUseCase.addInventoryBatch(batchDto);
    }
    
    @Override
    public void undo() {
    }
}