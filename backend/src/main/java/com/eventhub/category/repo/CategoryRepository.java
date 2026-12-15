package com.eventhub.category.repo;

import com.eventhub.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByIsVisibleTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Optional<Category> findByIdAndIsVisibleTrue(Long id);

    @Query(value = "SELECT COUNT(*) FROM events WHERE category_id = :categoryId", nativeQuery = true)
    long countEventsByCategoryId(@Param("categoryId") Long categoryId);
}
