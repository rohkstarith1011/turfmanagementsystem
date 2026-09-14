package com.crimsonlogic.turfmanagementsystem.dto.requestdtos;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TurfRecommendationRequestDTO {

    @NotBlank(message = "City is required for recommendation")
    private String city;

    private String sportId;

    @PositiveOrZero(message = "Maximum budget cannot be negative")
    private Double maxBudget;

    private String preferredTime;

    @Min(value = 1, message = "Group size must be at least 1")
    private Integer groupSize;

    private LocalDate preferredDate;
}

