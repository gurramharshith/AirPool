package com.airpool;

import com.airpool.model.*;
import com.airpool.pricing.PricingEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PricingEngine and Location utilities.
 *
 * Pricing Formula:
 *   Final Fare = (Base + Distance*Rate + Duration*Rate) × Surge − Discount
 *
 * Complexity: O(1) per fare calculation
 */
class PricingEngineTest {

    private PricingEngine pricingEngine;

    @BeforeEach
    void setUp() {
        pricingEngine = new PricingEngine();
        // Set default values (normally injected via @Value)
        pricingEngine.setBaseFare(3.0);
        pricingEngine.setDistanceRate(1.5);
        pricingEngine.setDurationRate(0.5);
        pricingEngine.setSurgePeakMultiplier(1.5);
        pricingEngine.setSurgeOffPeakMultiplier(1.0);
        pricingEngine.setPoolingDiscount(2.0);
    }

    private Passenger buildPassenger(double pickLat, double pickLon, double dropLat, double dropLon) {
        return Passenger.builder()
                .phoneNumber("TEST-" + System.nanoTime())
                .name("Test Passenger")
                .luggageCount(1)
                .detourToleranceMinutes(15)
                .pickupLocation(new Location(pickLat, pickLon))
                .dropoffLocation(new Location(dropLat, dropLon))
                .status(PassengerStatus.WAITING)
                .build();
    }

    private Ride buildRideWithPassengers(int count) {
        List<Passenger> passengers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            passengers.add(buildPassenger(37.77 + i * 0.001, -122.41, 37.78 + i * 0.001, -122.42));
        }
        return Ride.builder()
                .cabCapacity(4)
                .totalLuggageCapacity(8)
                .currentLuggageCount(count)
                .status(RideStatus.WAITING)
                .passengers(passengers)
                .build();
    }

    // ──────────────────────────────────────────────────────────
    // Fare calculation tests
    // ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Fare is not null and positive for valid passenger")
    void calculateFare_validPassenger_returnsPositiveFare() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        Ride ride = buildRideWithPassengers(1);
        Fare fare = pricingEngine.calculateFare(p, ride);

        assertNotNull(fare);
        assertTrue(fare.getTotalFare() >= 0.0, "Fare must be non-negative");
        assertNotNull(fare.getBaseFare());
        assertNotNull(fare.getDistanceChargeKm());
        assertNotNull(fare.getDurationChargeMinute());
    }

    @Test
    @DisplayName("Fare with 4 passengers has maximum pooling discount")
    void calculateFare_fourPassengers_maximumDiscount() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        Ride ride4 = buildRideWithPassengers(4);
        Ride ride1 = buildRideWithPassengers(1);

        Fare fare4 = pricingEngine.calculateFare(p, ride4);
        Fare fare1 = pricingEngine.calculateFare(p, ride1);

        // Fare with 4 passengers (max discount) should be <= fare with 1 passenger (no discount)
        assertTrue(fare4.getTotalFare() <= fare1.getTotalFare(),
                "Pooled fare should be cheaper than solo fare");
    }

    @Test
    @DisplayName("Batch calculateRideFares returns one fare per passenger")
    void calculateRideFares_twoPassengers_returnsTwoFares() {
        Ride ride = buildRideWithPassengers(2);
        List<Fare> fares = pricingEngine.calculateRideFares(ride);
        assertEquals(2, fares.size());
        fares.forEach(f -> assertNotNull(f.getTotalFare()));
    }

    @Test
    @DisplayName("Minimum fare equals base fare")
    void getMinimumFare_returnsBaseFare() {
        assertEquals(3.0, pricingEngine.getMinimumFare());
    }

    @Test
    @DisplayName("Fare range has minimum < maximum")
    void getFareRange_validPassenger_minLessThanMax() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        var range = pricingEngine.getFareRange(p);
        assertTrue(range.get("minimum") <= range.get("maximum"),
                "Minimum fare must not exceed maximum fare");
        assertTrue(range.containsKey("estimatedAverage"));
    }

    // ──────────────────────────────────────────────────────────
    // Location (Haversine) calculation tests
    // ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Distance from point to itself is zero")
    void location_samePoint_distanceIsZero() {
        Location loc = new Location(37.7749, -122.4194);
        assertEquals(0.0, loc.distanceKm(loc), 0.0001);
    }

    @Test
    @DisplayName("Distance between two known cities is approximately correct")
    void location_sfToNy_distanceApproximatelyCorrect() {
        // San Francisco to New York ~4130 km
        Location sf = new Location(37.7749, -122.4194);
        Location ny = new Location(40.7128, -74.0060);
        double distance = sf.distanceKm(ny);
        assertTrue(distance > 4000 && distance < 4300,
                "SF to NY should be approx 4130 km, got: " + distance);
    }

    @Test
    @DisplayName("Distance is symmetric (A→B == B→A)")
    void location_distanceIsSymmetric() {
        Location a = new Location(37.7749, -122.4194);
        Location b = new Location(37.7849, -122.4294);
        assertEquals(a.distanceKm(b), b.distanceKm(a), 0.0001);
    }

    @Test
    @DisplayName("Travel time estimate is positive for different locations")
    void location_travelTime_isPositive() {
        Location pickup = new Location(37.7749, -122.4194);
        Location dropoff = new Location(37.7849, -122.4294);
        int time = pickup.estimateTravelTimeMinutes(dropoff);
        assertTrue(time > 0, "Travel time should be positive");
    }

    @Test
    @DisplayName("Distance to null returns zero (null safety)")
    void location_distanceToNull_returnsZero() {
        Location loc = new Location(37.7749, -122.4194);
        assertEquals(0.0, loc.distanceKm(null));
    }

    // ──────────────────────────────────────────────────────────
    // Passenger validation tests
    // ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Valid passenger passes isValid() check")
    void passenger_validFields_isValidTrue() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        assertTrue(p.isValid());
    }

    @Test
    @DisplayName("Passenger can tolerate travel within threshold")
    void passenger_withinTolerance_canTolerate() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        // Direct time is small; add 10 minutes and check tolerance (15 min)
        int directTime = p.getDirectTravelTime();
        assertTrue(p.canTolerateTravelTime(directTime + 10));
    }

    @Test
    @DisplayName("Passenger rejects travel time beyond tolerance")
    void passenger_beyondTolerance_cannotTolerate() {
        Passenger p = buildPassenger(37.7749, -122.4194, 37.7849, -122.4294);
        int directTime = p.getDirectTravelTime();
        assertFalse(p.canTolerateTravelTime(directTime + 9999));
    }
}
