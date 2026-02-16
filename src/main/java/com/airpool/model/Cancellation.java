package com.airpool.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Represents a ride cancellation event.
 */
@Entity
@Table(name = "cancellations", indexes = {
    @Index(name = "idx_cancellation_passenger_id", columnList = "passenger_id"),
    @Index(name = "idx_cancellation_ride_id", columnList = "ride_id"),
    @Index(name = "idx_cancellation_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cancellation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column
    private Long passengerId; // null if ride was cancelled
    
    @Column
    private Long rideId;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CancellationType type;
    
    @Column
    private String reason;
    
    @Column(nullable = false)
    private LocalDateTime cancelledAt;
    
    @Column
    private Double refundAmount;

    @PrePersist
    protected void onCreate() {
        cancelledAt = LocalDateTime.now();
    }
}
