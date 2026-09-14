package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PeakOffPeakClassification;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Authoritative deterministic peak/off-peak classification service.
 * Sourced directly from established domain booking patterns (reusing TurfOwnerDashboardServiceImpl semantics).
 * Guaranteed backend-authoritative: neither caller input nor untrusted AI output can alter classification.
 */
@Service
@Transactional(readOnly = true)
public class PeakOffPeakService {

    private static final Logger log = LoggerFactory.getLogger(PeakOffPeakService.class);

    private final BookingRepository bookingRepository;
    private final Map<String, List<LocalTime>> configuredFacilityPeakHours = new ConcurrentHashMap<>();

    public PeakOffPeakService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    /**
     * Determines authoritative peak hours for a facility.
     * Evaluates non-cancelled, non-no-show bookings, identifying the hour(s) with maximum demand.
     */
    public List<LocalTime> getPeakHours(String facilityId) {
        if (facilityId == null || facilityId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        // Check if an explicit administrative policy is configured for this facility
        if (configuredFacilityPeakHours.containsKey(facilityId)) {
            return new ArrayList<>(configuredFacilityPeakHours.get(facilityId));
        }

        List<Booking> bookings = bookingRepository.findAllBookingsByFacility(facilityId);
        if (bookings == null || bookings.isEmpty()) {
            return Collections.emptyList();
        }

        Map<LocalTime, Long> hourCounts = new LinkedHashMap<>();
        for (Booking booking : bookings) {
            if (booking.getStartTime() == null
                    || booking.getStatus() == BookingStatus.CANCELLED
                    || booking.getStatus() == BookingStatus.NO_SHOW) {
                continue;
            }

            LocalTime hour = booking.getStartTime()
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            hourCounts.merge(hour, 1L, Long::sum);
        }

        if (hourCounts.isEmpty()) {
            return Collections.emptyList();
        }

        Long maxCount = hourCounts.values()
                .stream()
                .max(Long::compareTo)
                .orElse(0L);

        if (maxCount <= 0) {
            return Collections.emptyList();
        }

        return hourCounts.entrySet()
                .stream()
                .filter(entry -> entry.getValue().equals(maxCount))
                .map(Map.Entry::getKey)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns peak hours formatted as "HH:mm" strings, consistent with dashboard conventions.
     */
    public List<String> getPeakHoursFormatted(String facilityId) {
        return getPeakHours(facilityId)
                .stream()
                .map(t -> String.format("%02d:00", t.getHour()))
                .collect(Collectors.toList());
    }

    /**
     * Classifies a target time as PEAK or OFF_PEAK for the given facility.
     * An hour interval [H:00, H:59:59] is PEAK if H is an authoritative peak hour.
     */
    public PeakOffPeakClassification classify(String facilityId, LocalTime time) {
        if (time == null || facilityId == null || facilityId.trim().isEmpty()) {
            return PeakOffPeakClassification.OFF_PEAK;
        }

        List<LocalTime> peakHours = getPeakHours(facilityId);
        if (peakHours.isEmpty()) {
            return PeakOffPeakClassification.OFF_PEAK;
        }

        int targetHour = time.getHour();
        boolean isPeak = peakHours.stream().anyMatch(ph -> ph.getHour() == targetHour);

        return isPeak ? PeakOffPeakClassification.PEAK : PeakOffPeakClassification.OFF_PEAK;
    }

    /**
     * Classifies an existing slot based on its start time.
     */
    public PeakOffPeakClassification classifySlot(Slot slot) {
        if (slot == null || slot.getStartTime() == null) {
            return PeakOffPeakClassification.OFF_PEAK;
        }

        String facilityId = null;
        if (slot.getPlayingArea() != null && slot.getPlayingArea().getFacility() != null) {
            facilityId = slot.getPlayingArea().getFacility().getFacilityId();
        }

        return classify(facilityId, slot.getStartTime());
    }

    /**
     * Allows administrative configuration or test stubbing of peak hours per facility.
     */
    public void setConfiguredFacilityPeakHours(String facilityId, List<LocalTime> hours) {
        if (facilityId != null) {
            if (hours == null || hours.isEmpty()) {
                configuredFacilityPeakHours.remove(facilityId);
            } else {
                configuredFacilityPeakHours.put(facilityId, new ArrayList<>(hours));
            }
        }
    }

    public void clearConfiguredFacilityPeakHours() {
        configuredFacilityPeakHours.clear();
    }
}
