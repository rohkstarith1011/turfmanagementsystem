package com.crimsonlogic.turfmanagementsystem.dto.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSlotRecommendationResponseDTO {
    private List<RecommendedSlotDTO> recommendations;
    private Boolean isFallback;
    private String fallbackReason;
}
