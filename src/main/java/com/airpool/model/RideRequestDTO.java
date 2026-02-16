package com.airpool.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating a new ride request.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RideRequestDTO {
    private String phoneNumber;
    private String name;
    private Integer luggageCount;
    private Integer detourToleranceMinutes;
    private Location pickupLocation;
    private Location dropoffLocation;
}
