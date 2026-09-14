package com.crimsonlogic.turfmanagementsystem.dto.requestdtos;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Data;

@Data
public class PricingSimulationRequestDTO {

    @NotBlank(message = "Facility ID is required")
    private String facilityId;

    @NotNull(message = "Minimum price limit is required")
    @Min(value = 0, message = "Minimum price cannot be negative")
    private Double minimumPrice;

    @NotNull(message = "Maximum price limit is required")
    @Min(value = 0, message = "Maximum price cannot be negative")
    private Double maximumPrice;

    /**
     * Optional target date for simulation. Defaults to LocalDate.now() if null.
     */
    private LocalDate targetDate;

    /**
     * Optional target time for slot/time-specific peak/off-peak pricing simulation.
     */
    private LocalTime targetTime;
}
