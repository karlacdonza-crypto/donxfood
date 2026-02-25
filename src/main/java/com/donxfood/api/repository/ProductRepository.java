package com.donxfood.api.repository;

import com.donxfood.api.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByRestaurantIdAndActiveTrue(Long restaurantId);
    Optional<Product> findByIdAndActiveTrue(Long id);
    List<Product> findByRestaurantIdAndCategoryAndActiveTrue(Long restaurantId, String category);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdWithLock(@Param("id") Long id);

    List<Product> findByStockQuantityLessThanAndActiveTrue(Integer threshold);
}
