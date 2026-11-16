package com.harrydev.ticket_management_backend.category.repository;

import com.harrydev.ticket_management_backend.category.entity.Category;
import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByStatusAndDeletedAtIsNullOrderByNameAsc(CategoryStatus status);
    List<Category> findAllByDeletedAtIsNullOrderByNameAsc();
    List<Category> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    Optional<Category> findByIdAndStatusAndDeletedAtIsNull(Long id, CategoryStatus status);
    Optional<Category> findByIdAndDeletedAtIsNotNull(Long id);
}
