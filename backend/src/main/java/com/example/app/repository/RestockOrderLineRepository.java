package com.example.app.repository;

import com.example.app.entity.RestockOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestockOrderLineRepository extends JpaRepository<RestockOrderLine, Long> {

    List<RestockOrderLine> findByRestockOrderIdOrderById(Long restockOrderId);
}
