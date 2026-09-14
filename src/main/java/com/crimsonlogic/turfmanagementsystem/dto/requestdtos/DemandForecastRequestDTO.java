package com.crimsonlogic.turfmanagementsystem.dto.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class DemandForecastRequestDTO {

    @NotBlank(message = "Facility ID is required")
    private String facilityId;

    @NotNull(message = "Target date is required")
    private LocalDate targetDate;

    @Size(max = 500, message = "Local events description cannot exceed 500 characters")
    private String localEvents; // e.g., "City Marathon"

    private Boolean isHoliday;

    // Supported sport dimension: name or ID (e.g. "Football" or "SPORT-1")
    private String sport;

    private String sportId;

    // Supported time dimension: e.g. "Morning", "Evening", or "18:00"
    private String timeWindow;

    public String getEffectiveSport() {
        if (sportId != null && !sportId.isBlank()) {
            return sportId.trim();
        }
        if (sport != null && !sport.isBlank()) {
            return sport.trim();
        }
        return null;
    }

    public String getTimeOfDay() {
        return timeWindow;
    }

    public void setTimeOfDay(String timeOfDay) {
        this.timeWindow = timeOfDay;
    }
}
