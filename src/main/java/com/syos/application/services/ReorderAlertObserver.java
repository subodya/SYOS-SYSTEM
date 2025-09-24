package com.syos.application.services;

import com.syos.domain.entities.BatchItem;
import java.util.List;
import java.util.Observer;
import java.util.Observable;

@SuppressWarnings("deprecation")
public class ReorderAlertObserver implements Observer {
    @Override
    public void update(Observable o, Object arg) {
        if (arg instanceof List) {@SuppressWarnings("unchecked")
            List<BatchItem> lowStockItems = (List<BatchItem>) arg;
            System.out.println("REORDER ALERT: The following items need restocking:");
            for (BatchItem item : lowStockItems) {
                System.out.println("- " + item.getItemCode() + " (Current: " + 
                                 item.getQuantity() + ")");
            }
        }
    }
}