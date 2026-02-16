package com.airpool.repository;

import com.airpool.model.Ride;
import com.airpool.model.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for Ride entity.
 */
@Repository
public interface RideRepository extends JpaRepository<Ride, Long> {

    List<Ride> findByStatus(RideStatus status);

    @Query("SELECT r FROM Ride r WHERE r.status = :status AND r.createdAt >= :fromTime")
    List<Ride> findRecentByStatus(@Param("status") RideStatus status, @Param("fromTime") LocalDateTime fromTime);

    @Query("SELECT r FROM Ride r WHERE r.status = 'WAITING' ORDER BY r.createdAt ASC")
    List<Ride> findWaitingRidesOrderedByCreation();

    @Query("SELECT COUNT(r) FROM Ride r WHERE r.status = :status")
    long countByStatus(@Param("status") RideStatus status);

    @Query("SELECT r FROM Ride r WHERE r.status = 'IN_PROGRESS' ORDER BY r.createdAt DESC")
    List<Ride> findActiveRides();
}
