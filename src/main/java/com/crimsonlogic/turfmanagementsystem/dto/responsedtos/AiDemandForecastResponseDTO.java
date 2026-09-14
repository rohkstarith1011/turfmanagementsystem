package com.crimsonlogic.turfmanagementsystem.dto.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDemandForecastResponseDTO {
    
    // LOW, MEDIUM, or HIGH
    private String demandLevel;
    
    // 0 to 100
    private Integer expectedOccupancyPercentage;
    
    // Detailed explanation
    private String explanation;

    // Deterministic fallback indicators
    private Boolean isFallback;

    private String fallbackReason;
}
