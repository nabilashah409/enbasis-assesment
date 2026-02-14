package com.example.app.repository;

import com.example.app.entity.CategoryMarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryMarketPriceRepository extends JpaRepository<CategoryMarketPrice, String> {

    List<CategoryMarketPrice> findAllByOrderByCategoryName();
}
