package com.airpool.repository;

import com.airpool.model.Passenger;
import com.airpool.model.PassengerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Passenger entity.
 * Handles database access with caching for performance.
 */
@Repository
public interface PassengerRepository extends JpaRepository<Passenger, Long> {

    Optional<Passenger> findByPhoneNumber(String phoneNumber);

    List<Passenger> findByStatus(PassengerStatus status);

    @Query("SELECT p FROM Passenger p WHERE p.status = :status AND p.createdAt >= :fromTime")
    List<Passenger> findRecentByStatus(@Param("status") PassengerStatus status, @Param("fromTime") LocalDateTime fromTime);

    @Query("SELECT COUNT(p) FROM Passenger p WHERE p.status = :status")
    long countByStatus(@Param("status") PassengerStatus status);

    @Query("SELECT p FROM Passenger p WHERE p.status = 'WAITING' ORDER BY p.createdAt ASC")
    List<Passenger> findWaitingPassengersOrderedByCreation();

    List<Passenger> findByAssignedRideId(Long rideId);
}
