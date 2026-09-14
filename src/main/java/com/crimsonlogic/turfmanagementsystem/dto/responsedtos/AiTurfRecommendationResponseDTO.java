package com.crimsonlogic.turfmanagementsystem.dto.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiTurfRecommendationResponseDTO {
    private List<RecommendedTurfDTO> recommendations;
    private Boolean isFallback;
    private String fallbackReason;
}

