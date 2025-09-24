package com.syos.domain.interfaces;

import com.syos.domain.entities.Category;
import java.util.List;
import java.util.Optional;

public interface ICategoryRepository {
    void save(Category category);
    Optional<Category> findByCode(String categoryCode);
    List<Category> findAll();
    List<Category> findByParent(String parentCategoryCode);
    List<Category> findRootCategories();
}