package com.donxfood.api.repository;

import com.donxfood.api.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findByProductIdOrderByCreatedAtDesc(Long productId);
    List<StockMovement> findByProductIdAndCreatedAtBetweenOrderByCreatedAtDesc(Long productId, LocalDateTime start, LocalDateTime end);
}
