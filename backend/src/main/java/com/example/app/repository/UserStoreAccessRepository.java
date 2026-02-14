package com.example.app.repository;

import com.example.app.entity.UserStoreAccess;
import com.example.app.entity.UserStoreAccessId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserStoreAccessRepository extends JpaRepository<UserStoreAccess, UserStoreAccessId> {

    List<UserStoreAccess> findByUser_Id(Long userId);

    List<UserStoreAccess> findByStore_Id(Long storeId);

    @Query("SELECT u.store.id FROM UserStoreAccess u WHERE u.user.id = :userId")
    List<Long> findStoreIdsByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM UserStoreAccess u WHERE u.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    boolean existsByUser_IdAndStore_Id(Long userId, Long storeId);
}
