package com.example.app.repository;

import com.example.app.entity.StoreProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StoreProductRepository extends JpaRepository<StoreProduct, Long> {

    @Query("SELECT DISTINCT sp.product.id FROM StoreProduct sp WHERE sp.archivedAt IS NULL")
    List<Long> findDistinctProductIdsWithActiveStock();

    List<StoreProduct> findByStoreIdOrderByUpdatedAtDesc(Long storeId);
    List<StoreProduct> findByStoreIdAndCategoryIdOrderByUpdatedAtDesc(Long storeId, Long categoryId);

    List<StoreProduct> findByStoreIdAndArchivedAtIsNullOrderByUpdatedAtDesc(Long storeId);
    List<StoreProduct> findByStoreIdAndCategoryIdAndArchivedAtIsNullOrderByUpdatedAtDesc(Long storeId, Long categoryId);

    List<StoreProduct> findByArchivedAtIsNullOrderByUpdatedAtDesc();
}
