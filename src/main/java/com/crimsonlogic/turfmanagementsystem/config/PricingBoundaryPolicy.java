package com.crimsonlogic.turfmanagementsystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Authoritative source of dynamic pricing boundaries configured at the application level.
 * Guarantees that neither caller inputs nor AI recommendations can expand backend boundaries.
 */
@Component
public class PricingBoundaryPolicy {

    private double minPrice;
    private double maxPrice;

    public PricingBoundaryPolicy(
            @Value("${pricing.boundaries.min-price:10.0}") double minPrice,
            @Value("${pricing.boundaries.max-price:2000.0}") double maxPrice) {
        if (minPrice < 0 || maxPrice < minPrice) {
            throw new IllegalArgumentException("Invalid authoritative pricing bounds: min=" + minPrice + ", max=" + maxPrice);
        }
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    public double getAuthoritativeMinPrice() {
        return minPrice;
    }

    public double getAuthoritativeMaxPrice() {
        return maxPrice;
    }

    /**
     * Allows dynamic administrative reconfiguration or testing of live current bounds.
     */
    public synchronized void updateAuthoritativeBounds(double minPrice, double maxPrice) {
        if (minPrice < 0 || maxPrice < minPrice) {
            throw new IllegalArgumentException("Invalid authoritative pricing bounds: min=" + minPrice + ", max=" + maxPrice);
        }
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }
}
