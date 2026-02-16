package com.airpool.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for ride assignment.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RideAssignmentDTO {
    private Long passengerId;
    private Long rideId;
    private PassengerStatus status;
    private Double fare;
    private Integer estimatedWaitTime; // minutes
    private Integer estimatedTotalTime; // minutes
    private Integer passengerCount;
    private String message;
}
