package com.airpool.repository;

import com.airpool.model.Fare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Fare entity.
 */
@Repository
public interface FareRepository extends JpaRepository<Fare, Long> {

    Optional<Fare> findByPassengerIdAndRideId(Long passengerId, Long rideId);

    List<Fare> findByRideId(Long rideId);

    List<Fare> findByPassengerId(Long passengerId);

    @Query("SELECT AVG(f.totalFare) FROM Fare f")
    Double getAverageFare();

    @Query("SELECT SUM(f.totalFare) FROM Fare f WHERE f.rideId = :rideId")
    Double getTotalRideFare(@Param("rideId") Long rideId);
}
