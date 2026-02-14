package com.example.app.repository;

import com.example.app.entity.ProductMarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductMarketPriceRepository extends JpaRepository<ProductMarketPrice, Long> {

    List<ProductMarketPrice> findAllByOrderByProductId();
}
