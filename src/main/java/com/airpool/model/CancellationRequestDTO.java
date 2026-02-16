package com.airpool.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for cancellation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CancellationRequestDTO {
    private String reason;
    private CancellationType type;
}
