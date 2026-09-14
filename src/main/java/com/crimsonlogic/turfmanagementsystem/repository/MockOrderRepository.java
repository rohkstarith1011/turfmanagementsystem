package com.crimsonlogic.turfmanagementsystem.repository;

import com.crimsonlogic.turfmanagementsystem.entity.MockOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

@Repository
public interface MockOrderRepository extends JpaRepository<MockOrder, String> {
    Optional<MockOrder> findByOrderId(String orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MockOrder m WHERE m.orderId = :orderId")
    Optional<MockOrder> findByOrderIdForUpdate(@Param("orderId") String orderId);

    List<MockOrder> findByBookingId(String bookingId);

    List<MockOrder> findByBookingIdAndStatus(String bookingId, String status);
}
