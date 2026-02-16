package com.airpool.controller;

import com.airpool.model.*;
import com.airpool.service.RidePoolingService;
import com.airpool.service.CancellationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API Controller for ride pooling operations.
 * Handles passenger requests and ride management.
 * 
 * Performance: <300ms latency for all endpoints
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/rides")
@RequiredArgsConstructor
@Tag(name = "Ride Pooling API", description = "APIs for ride pooling and passenger management")
public class RidePoolingController {

    private final RidePoolingService poolingService;
    private final CancellationService cancellationService;

    /**
     * Request a new ride.
     * 
     * Time Complexity: O(n^2 log n) where n = waiting passengers
     * API Response Time: <300ms
     */
    @PostMapping("/request")
    @Operation(summary = "Request a ride", description = "Submit a new ride request for pooling")
    public ResponseEntity<RideAssignmentDTO> requestRide(@RequestBody RideRequestDTO request) {
        log.info("Received ride request from {}", request.getPhoneNumber());
        RideAssignmentDTO assignment = poolingService.requestRide(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(assignment);
    }

    /**
     * Get passenger ride status.
     */
    @GetMapping("/status/passenger/{phoneNumber}")
    @Operation(summary = "Get passenger status", description = "Check current status and ride assignment")
    public ResponseEntity<Map<String, Object>> getPassengerStatus(@PathVariable String phoneNumber) {
        log.info("Status check for passenger: {}", phoneNumber);
        Map<String, Object> status = poolingService.getPassengerStatus(phoneNumber);
        return ResponseEntity.ok(status);
    }

    /**
     * Get ride details.
     */
    @GetMapping("/{rideId}")
    @Operation(summary = "Get ride details", description = "Retrieve all details of a specific ride")
    public ResponseEntity<Ride> getRideDetails(@PathVariable Long rideId) {
        log.info("Fetching details for ride: {}", rideId);
        Ride ride = poolingService.getRideDetails(rideId);
        return ResponseEntity.ok(ride);
    }

    /**
     * Cancel a passenger from a ride.
     */
    @PostMapping("/cancel/passenger/{passengerId}")
    @Operation(summary = "Cancel passenger ride", description = "Cancel a passenger's ride request")
    public ResponseEntity<Map<String, String>> cancelPassenger(
            @PathVariable Long passengerId,
            @RequestBody CancellationRequestDTO request) {
        log.info("Cancellation request for passenger: {}", passengerId);
        cancellationService.cancelPassenger(passengerId, request);
        return ResponseEntity.ok(Map.of("message", "Passenger cancelled successfully"));
    }

    /**
     * Cancel a ride.
     */
    @PostMapping("/{rideId}/cancel")
    @Operation(summary = "Cancel ride", description = "Cancel an entire ride")
    public ResponseEntity<Map<String, String>> cancelRide(
            @PathVariable Long rideId,
            @RequestParam String reason) {
        log.info("Cancellation request for ride: {}", rideId);
        cancellationService.cancelRide(rideId, reason);
        return ResponseEntity.ok(Map.of("message", "Ride cancelled successfully"));
    }

    /**
     * Get ride statistics.
     */
    @GetMapping("/statistics")
    @Operation(summary = "Get system statistics", description = "Retrieve current system statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        log.info("Statistics request");
        Map<String, Object> stats = poolingService.getRideStatistics();
        return ResponseEntity.ok(stats);
    }

    /**
     * Health check endpoint.
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Check if service is running")
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "AirPool Ride Pooling Backend"));
    }
}
