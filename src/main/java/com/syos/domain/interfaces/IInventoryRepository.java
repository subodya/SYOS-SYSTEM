package com.syos.domain.interfaces;

import com.syos.domain.entities.BatchItem;
import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;
import java.util.List;

public interface IInventoryRepository {
    void saveBatch(BatchItem batch);
    List<BatchItem> findByItemCode(ItemCode itemCode);
    List<BatchItem> findByStatus(BatchItem.BatchStatus status);
    void updateBatch(BatchItem batch);
    Quantity getTotalQuantityInStore(ItemCode itemCode);
    Quantity getTotalQuantityOnShelf(ItemCode itemCode, BatchItem.BatchStatus shelfType);
    List<BatchItem> findExpiredBatches();
    List<BatchItem> findBatchesNeedingReorder();
}