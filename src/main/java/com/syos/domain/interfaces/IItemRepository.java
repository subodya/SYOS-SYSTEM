package com.syos.domain.interfaces;

import com.syos.domain.entities.Item;
import com.syos.domain.valueobjects.ItemCode;
import java.util.List;
import java.util.Optional;

public interface IItemRepository {
    void save(Item item);
    Optional<Item> findByCode(ItemCode itemCode);
    List<Item> findAll();
    List<Item> findByCategory(String category);
    void update(Item item);
    void delete(ItemCode itemCode);
}