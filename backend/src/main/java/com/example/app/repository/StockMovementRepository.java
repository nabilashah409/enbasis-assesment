package com.example.app.repository;

import com.example.app.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByStoreProductIdOrderByCreatedAtDesc(Long storeProductId, org.springframework.data.domain.Pageable pageable);

    List<StockMovement> findByStoreProductIdOrderByCreatedAtDesc(Long storeProductId);
}
