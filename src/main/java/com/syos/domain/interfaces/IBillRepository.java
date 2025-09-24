package com.syos.domain.interfaces;

import com.syos.domain.entities.Bill;
import java.time.LocalDate;
import java.util.List;

public interface IBillRepository {
    int save(Bill bill);
    List<Bill> findByDate(LocalDate date);
    List<Bill> findByTransactionType(Bill.TransactionType type);
    List<Bill> findAll();
}