package com.crimsonlogic.turfmanagementsystem.dto.responsedtos;

import lombok.Data;
import java.util.List;

@Data
public class AiPricingSimulationResponseDTO {
    
    private Double basePrice;
    
    private Double recommendedPrice;
    
    private String demandLevel;
    
    private List<String> factors;

    /**
     * Authoritative backend peak/off-peak classification (PEAK or OFF_PEAK).
     * Never overridable by untrusted AI output.
     */
    private String peakClassification;

    /**
     * Authoritative list of peak booking hours formatted as "HH:mm".
     */
    private List<String> peakHours;
}
