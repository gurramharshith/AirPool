package com.airpool.pricing;

import com.airpool.model.Fare;
import com.airpool.model.Passenger;
import com.airpool.model.Ride;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Dynamic pricing engine for calculating fares.
 * 
 * Pricing Formula:
 * Final Fare = (Base Fare + Distance Charge + Duration Charge) * Surge Multiplier - Pooling Discount
 * 
 * Where:
 * - Base Fare: Fixed minimum charge ($3)
 * - Distance Charge: $1.50 per km
 * - Duration Charge: $0.50 per minute
 * - Surge Multiplier: 1.0 - 2.5x based on demand
 * - Pooling Discount: $2 - $5 based on group size
 * 
 * Time Complexity: O(n) for calculating surge pricing
 * Space Complexity: O(1)
 */
@Component
@Data
public class PricingEngine {

    @Value("${pricing.base.fare:3.0}")
    private Double baseFare;

    @Value("${pricing.distance.rate:1.5}")
    private Double distanceRate; // Per km

    @Value("${pricing.duration.rate:0.5}")
    private Double durationRate; // Per minute

    @Value("${pricing.surge.peak.multiplier:1.5}")
    private Double surgePeakMultiplier;

    @Value("${pricing.surge.off.peak.multiplier:1.0}")
    private Double surgeOffPeakMultiplier;

    @Value("${pricing.pooling.discount:2.0}")
    private Double poolingDiscount;

    /**
     * Calculate fare for a passenger.
     * Time Complexity: O(1)
     */
    public Fare calculateFare(Passenger passenger, Ride ride) {
        // Calculate base components
        double distanceKm = passenger.getPickupLocation()
                .distanceKm(passenger.getDropoffLocation());
        int durationMinutes = passenger.getDirectTravelTime();

        Double baseFareAmount = baseFare;
        Double distanceCharge = distanceKm * distanceRate;
        Double durationCharge = durationMinutes * durationRate;

        // Calculate surge pricing based on demand
        Double surgePriceMultiplier = calculateSurgeMultiplier(ride);

        // Calculate pooling discount
        Double discount = calculatePoolingDiscount(ride);

        // Final calculation
        Double beforeSurge = baseFareAmount + distanceCharge + durationCharge;
        Double withSurge = beforeSurge * surgePriceMultiplier;
        Double finalFare = Math.max(0, withSurge - discount);

        Fare fare = Fare.builder()
                .passengerId(passenger.getId())
                .rideId(ride.getId())
                .baseFare(baseFareAmount)
                .distanceChargeKm(distanceCharge)
                .durationChargeMinute(durationCharge)
                .surgePriceMultiplier(surgePriceMultiplier)
                .poolingDiscount(discount)
                .totalFare(finalFare)
                .build();

        return fare;
    }

    /**
     * Calculate surge multiplier based on demand and time.
     * Uses demand level and time of day.
     * Time Complexity: O(1)
     */
    private Double calculateSurgeMultiplier(Ride ride) {
        // Base multiplier from time of day
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();

        // Peak hours: 6-9 AM, 4-8 PM (higher surge probability)
        double timeMultiplier = (hour >= 6 && hour <= 9) || (hour >= 16 && hour <= 20)
                ? surgePeakMultiplier
                : surgeOffPeakMultiplier;

        // Demand-based adjustment (fewer available rides = higher surge)
        // Estimated based on occupancy rate (would be real-time in production)
        double occupancyRate = ride.getOccupancyRate();
        double demandMultiplier = 1.0 + (occupancyRate * 0.5); // Up to 1.5x for full rides

        return timeMultiplier * demandMultiplier;
    }

    /**
     * Calculate pooling discount based on group size.
     * More passengers = bigger discount.
     * Time Complexity: O(1)
     */
    private Double calculatePoolingDiscount(Ride ride) {
        int passengerCount = ride.getPassengerCount();

        // Pooling discount structure:
        // 1 passenger: $0
        // 2 passengers: $2
        // 3 passengers: $4
        // 4+ passengers: $5
        return switch (passengerCount) {
            case 1 -> 0.0;
            case 2 -> 2.0;
            case 3 -> 4.0;
            default -> 5.0;
        };
    }

    /**
     * Estimate fare for a potential ride (before actual assignment).
     * Useful for quoting to users.
     * Time Complexity: O(1)
     */
    public double estimateFare(Passenger passenger, Ride estimatedRide) {
        Fare fare = calculateFare(passenger, estimatedRide);
        return fare.getTotalFare();
    }

    /**
     * Batch update fares for all passengers in a ride.
     * Time Complexity: O(n) where n = passengers
     */
    public List<Fare> calculateRideFares(Ride ride) {
        List<Fare> fares = new ArrayList<>();
        for (Passenger passenger : ride.getPassengers()) {
            fares.add(calculateFare(passenger, ride));
        }
        return fares;
    }

    /**
     * Recalculate fares after passenger cancellation.
     * This allows remaining passengers to benefit from better pooling discounts.
     * Time Complexity: O(n) where n = remaining passengers
     */
    public List<Fare> recalculateRideFares(Ride ride) {
        return calculateRideFares(ride);
    }

    /**
     * Get minimum fare guarantee (should never be less than this).
     * Time Complexity: O(1)
     */
    public Double getMinimumFare() {
        return baseFare;
    }

    /**
     * Get fare range for a route (for pricing information).
     * Time Complexity: O(1)
     */
    public Map<String, Double> getFareRange(Passenger passenger) {
        // Minimum: base fare only
        double minFare = baseFare;

        // Maximum: base + distance + duration at peak surge with no pooling
        double distanceKm = passenger.getPickupLocation()
                .distanceKm(passenger.getDropoffLocation());
        int durationMinutes = passenger.getDirectTravelTime();

        double maxFare = (baseFare + (distanceKm * distanceRate) + (durationMinutes * durationRate))
                * surgePeakMultiplier;

        return Map.of(
                "minimum", minFare,
                "maximum", maxFare,
                "estimatedAverage", (minFare + maxFare) / 2
        );
    }
}
