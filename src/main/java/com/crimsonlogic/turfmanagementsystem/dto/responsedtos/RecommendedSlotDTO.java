package com.crimsonlogic.turfmanagementsystem.dto.responsedtos;
 
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.List;
 
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendedSlotDTO {
    private String slotId;
    private Integer matchScore; // 1-100
    private List<String> reasons;
 
    // Populated from authoritative DB post-AI validation (trust boundary)
    private String facilityId;
    private String facilityName;
    private String playingAreaId;
    private String playingAreaName;
    private LocalDate slotDate;
    private String startTime;
    private String endTime;
    private String sportName;
    private Double basePrice;
}
