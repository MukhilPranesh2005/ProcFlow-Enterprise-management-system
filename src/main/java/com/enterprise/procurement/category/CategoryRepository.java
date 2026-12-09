package com.enterprise.procurement.category;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for Category entity.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByCategoryCode(String categoryCode);

    boolean existsByCategoryCode(String categoryCode);

    boolean existsByCategoryCodeAndIdNot(String categoryCode, Long id);

    List<Category> findByParentCategoryIsNullAndActiveTrue();

    List<Category> findByParentCategoryIdAndActiveTrue(Long parentId);

    @Query("SELECT c FROM Category c WHERE " +
           "(:active IS NULL OR c.active = :active) AND " +
           "(:search IS NULL OR " +
           " LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(c.categoryCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Category> searchCategories(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
