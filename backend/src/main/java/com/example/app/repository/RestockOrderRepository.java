package com.example.app.repository;

import com.example.app.entity.RestockOrder;
import com.example.app.entity.RestockOrder.RestockOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface RestockOrderRepository extends JpaRepository<RestockOrder, Long> {

    List<RestockOrder> findByStoreIdOrderByCreatedAtDesc(Long storeId);

    List<RestockOrder> findByStoreIdAndStatusInOrderByCreatedAtDesc(Long storeId, List<RestockOrderStatus> statuses);

    List<RestockOrder> findByStatusInAndExpectedDeliveryAtBefore(List<RestockOrderStatus> statuses, Instant before);
}
