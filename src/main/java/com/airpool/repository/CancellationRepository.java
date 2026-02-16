package com.airpool.repository;

import com.airpool.model.Cancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for Cancellation entity.
 */
@Repository
public interface CancellationRepository extends JpaRepository<Cancellation, Long> {

    List<Cancellation> findByPassengerId(Long passengerId);

    List<Cancellation> findByRideId(Long rideId);

    @Query("SELECT COUNT(c) FROM Cancellation c WHERE c.passengerId = :passengerId")
    long countByPassengerId(@Param("passengerId") Long passengerId);

    @Query("SELECT c FROM Cancellation c WHERE c.cancelledAt >= :fromTime")
    List<Cancellation> findRecentCancellations(@Param("fromTime") LocalDateTime fromTime);
}
