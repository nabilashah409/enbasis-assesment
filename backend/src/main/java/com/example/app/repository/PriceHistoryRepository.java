package com.example.app.repository;

import com.example.app.entity.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    List<PriceHistory> findByStoreProductIdOrderByRecordedAtDesc(Long storeProductId, org.springframework.data.domain.Pageable pageable);

    java.util.Optional<PriceHistory> findFirstByStoreProductIdOrderByRecordedAtDesc(Long storeProductId);
}
