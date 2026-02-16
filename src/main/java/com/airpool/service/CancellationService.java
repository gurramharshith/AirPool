package com.airpool.service;

import com.airpool.exception.ResourceNotFoundException;
import com.airpool.model.*;
import com.airpool.pricing.PricingEngine;
import com.airpool.repository.PassengerRepository;
import com.airpool.repository.RideRepository;
import com.airpool.repository.CancellationRepository;
import com.airpool.repository.FareRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for handling cancellations.
 * Ensures data consistency and processes refunds.
 * 
 * Thread-Safe: Uses database transactions
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CancellationService {

    private final PassengerRepository passengerRepository;
    private final RideRepository rideRepository;
    private final CancellationRepository cancellationRepository;
    private final FareRepository fareRepository;
    private final PricingEngine pricingEngine;

    /**
     * Cancel a ride request.
     * Time Complexity: O(n) where n = passengers in ride
     */
    @Transactional
    public void cancelPassenger(Long passengerId, CancellationRequestDTO request) {
        Passenger passenger = passengerRepository.findById(passengerId)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found: " + passengerId));

        Ride ride = passenger.getAssignedRide();

        // Create cancellation record
        Cancellation cancellation = Cancellation.builder()
                .passengerId(passengerId)
                .rideId(ride != null ? ride.getId() : null)
                .type(request.getType() != null ? request.getType() : CancellationType.USER_REQUEST)
                .reason(request.getReason())
                .refundAmount(0.0) // Can be implemented based on policy
                .build();

        cancellationRepository.save(cancellation);

        // Update passenger status
        passenger.setStatus(PassengerStatus.CANCELLED);
        passenger.setCancelledAt(LocalDateTime.now());
        passengerRepository.save(passenger);

        // Remove from ride if assigned
        if (ride != null) {
            ride.removePassenger(passenger);
            passenger.setAssignedRide(null);

            // If ride is now empty, cancel it too
            if (ride.getPassengers().isEmpty()) {
                ride.setStatus(RideStatus.CANCELLED);
                ride.setCancelledAt(LocalDateTime.now());
                log.info("Ride {} cancelled - no passengers remaining", ride.getId());
            } else {
                // Recalculate fares for remaining passengers
                List<Fare> updatedFares = pricingEngine.recalculateRideFares(ride);
                fareRepository.saveAll(updatedFares);
                log.info("Recalculated fares for remaining passengers in ride {}", ride.getId());
            }

            rideRepository.save(ride);
        }

        log.info("Cancelled passenger {} from ride {}", passengerId, ride != null ? ride.getId() : "N/A");
    }

    /**
     * Cancel an entire ride.
     * Time Complexity: O(n) where n = passengers
     */
    @Transactional
    public void cancelRide(Long rideId, String reason) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride not found: " + rideId));

        // Cancel all passengers in the ride
        for (Passenger passenger : ride.getPassengers()) {
            passenger.setStatus(PassengerStatus.CANCELLED);
            passenger.setCancelledAt(LocalDateTime.now());

            Cancellation cancellation = Cancellation.builder()
                    .passengerId(passenger.getId())
                    .rideId(rideId)
                    .type(CancellationType.DRIVER_CANCELLED)
                    .reason(reason)
                    .refundAmount(0.0)
                    .build();

            cancellationRepository.save(cancellation);
        }

        passengerRepository.saveAll(ride.getPassengers());

        // Cancel ride
        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancelledAt(LocalDateTime.now());
        rideRepository.save(ride);

        log.info("Cancelled ride {} with {} passengers", rideId, ride.getPassengers().size());
    }

    /**
     * Get cancellation history for a passenger.
     */
    public List<Cancellation> getPassengerCancellationHistory(Long passengerId) {
        return cancellationRepository.findByPassengerId(passengerId);
    }

    /**
     * Get cancellation statistics.
     */
    public long getCancellationCount(Long passengerId) {
        return cancellationRepository.countByPassengerId(passengerId);
    }

    /**
     * Check if passenger has excessive cancellations.
     * Can be used for determining cancellation policy.
     */
    public boolean hasExcessiveCancellations(Long passengerId) {
        long cancellationCount = getCancellationCount(passengerId);
        return cancellationCount >= 3; // Threshold can be configured
    }
}
