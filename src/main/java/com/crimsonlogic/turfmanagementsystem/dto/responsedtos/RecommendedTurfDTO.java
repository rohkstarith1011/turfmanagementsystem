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
public class RecommendedTurfDTO {
    private String facilityId;
    private String facilityName;
    private Integer matchScore; // 1-100
    private List<String> reasons;
    
    // These are overridden by the backend post-validation from authoritative DB entities
    private Double basePrice;
    private Double rating;
    private String location;
    private String locality;
    private Integer capacity;
    private List<String> amenities;
    private List<String> supportedSports;
    private Integer availableSlotsCount;
}

