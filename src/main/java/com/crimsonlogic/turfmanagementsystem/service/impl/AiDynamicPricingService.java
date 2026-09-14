package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.BaseAiService;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.config.PricingBoundaryPolicy;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingApprovalRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingSimulationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiPricingSimulationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crimsonlogic.turfmanagementsystem.entity.enums.PeakOffPeakClassification;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AiDynamicPricingService extends BaseAiService {

    private static final Logger log = LoggerFactory.getLogger(AiDynamicPricingService.class);

    private final FacilityRepository facilityRepository;
    private final BookingRepository bookingRepository;
    private final SlotRepository slotRepository;
    private final AuditLogRepository auditLogRepository;
    private final PricingBoundaryPolicy pricingBoundaryPolicy;
    private final PeakOffPeakService peakOffPeakService;

    @Autowired
    public AiDynamicPricingService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                   FacilityRepository facilityRepository,
                                   BookingRepository bookingRepository,
                                   SlotRepository slotRepository,
                                   AuditLogRepository auditLogRepository,
                                   PricingBoundaryPolicy pricingBoundaryPolicy,
                                   PeakOffPeakService peakOffPeakService) {
        super(ollamaClient, objectMapper);
        this.facilityRepository = facilityRepository;
        this.bookingRepository = bookingRepository;
        this.slotRepository = slotRepository;
        this.auditLogRepository = auditLogRepository;
        this.pricingBoundaryPolicy = pricingBoundaryPolicy;
        this.peakOffPeakService = peakOffPeakService;
    }

    public AiDynamicPricingService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                   FacilityRepository facilityRepository,
                                   BookingRepository bookingRepository,
                                   SlotRepository slotRepository,
                                   AuditLogRepository auditLogRepository,
                                   PricingBoundaryPolicy pricingBoundaryPolicy) {
        this(ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository, auditLogRepository,
                pricingBoundaryPolicy, new PeakOffPeakService(bookingRepository));
    }

    public AiDynamicPricingService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                   FacilityRepository facilityRepository,
                                   BookingRepository bookingRepository,
                                   SlotRepository slotRepository,
                                   AuditLogRepository auditLogRepository) {
        this(ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository, auditLogRepository,
                new PricingBoundaryPolicy(10.0, 2000.0), new PeakOffPeakService(bookingRepository));
    }

    /**
     * P3-38, P3-39, P3-40, P3-41, P3-42, P3-43, P3-48:
     * Simulate dynamic pricing using real authoritative business inputs and bounds.
     * Simulation is strictly read-only with respect to live facility price.
     */
    public AiPricingSimulationResponseDTO simulatePricing(PricingSimulationRequestDTO requestDTO) {
        validateSimulationRequest(requestDTO);

        log.info("Simulating dynamic pricing for facility [id={}, min={}, max={}]",
                requestDTO.getFacilityId(), requestDTO.getMinimumPrice(), requestDTO.getMaximumPrice());

        Facility facility = facilityRepository.findById(requestDTO.getFacilityId())
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new BadRequestException("Facility is not active: " + facility.getFacilityId());
        }
        if (facility.getAvailability() == null || !facility.getAvailability()) {
            throw new BadRequestException("Facility is currently unavailable for pricing simulation: " + facility.getFacilityId());
        }

        verifyOwnership(facility);

        // P3-40: Authoritative Pricing Boundaries (sourced from configured business policy)
        double authMin = pricingBoundaryPolicy.getAuthoritativeMinPrice();
        double authMax = pricingBoundaryPolicy.getAuthoritativeMaxPrice();

        // Caller-provided bounds cannot expand authoritative backend bounds
        double effectiveMin = Math.max(authMin, requestDTO.getMinimumPrice());
        double effectiveMax = Math.min(authMax, requestDTO.getMaximumPrice());
        if (effectiveMin > effectiveMax) {
            throw new BadRequestException("Effective pricing bounds are invalid: minimum " + effectiveMin +
                    " exceeds maximum " + effectiveMax + " within authoritative bounds [" + authMin + ", " + authMax + "]");
        }

        // P3-39: Authoritative Business Inputs (scoped to facility, excluding cancelled bookings, including real time facts)
        LocalDate targetDate = requestDTO.getTargetDate() != null ? requestDTO.getTargetDate() : LocalDate.now();
        Long totalSlots = slotRepository.countActiveSlotsByFacilityAndDate(facility.getFacilityId(), targetDate);

        LocalDate today = LocalDate.now();
        LocalDate baselineEnd = targetDate.isAfter(today) ? today : targetDate;
        LocalDate baselineStart = baselineEnd.minusDays(30);
        Long past30DaysBookings = bookingRepository.countBookingsByFacilityAndBookingDateBetween(
                facility.getFacilityId(), baselineStart, baselineEnd);

        double dailyAverage = (past30DaysBookings != null ? past30DaysBookings : 0) / 30.0;
        double currentOccupancy = (totalSlots != null && totalSlots > 0)
                ? Math.min(100.0, Math.max(0.0, (dailyAverage / totalSlots) * 100.0))
                : 0.0;

        // P3-49 & P3-50: Authoritative deterministic peak/off-peak classification from domain booking patterns
        List<String> peakHoursFormatted = peakOffPeakService.getPeakHoursFormatted(facility.getFacilityId());
        PeakOffPeakClassification classification = requestDTO.getTargetTime() != null
                ? peakOffPeakService.classify(facility.getFacilityId(), requestDTO.getTargetTime())
                : PeakOffPeakClassification.OFF_PEAK;

        // P3-39, P3-41, P3-50: Prompt generation incorporating real domain time data and deterministic peak context
        String prompt = buildSimulationPrompt(requestDTO, facility, currentOccupancy, targetDate, totalSlots,
                effectiveMin, effectiveMax, classification, peakHoursFormatted);

        // P3-41, P3-42, P3-48: Execute AI prompt with strict validation and zero clamping
        AiPricingSimulationResponseDTO aiResponse = executePrompt(prompt, AiPricingSimulationResponseDTO.class);

        if (aiResponse == null || aiResponse.getRecommendedPrice() == null ||
            !Double.isFinite(aiResponse.getRecommendedPrice()) ||
            aiResponse.getRecommendedPrice() < effectiveMin ||
            aiResponse.getRecommendedPrice() > effectiveMax ||
            aiResponse.getRecommendedPrice() <= 0) {

            Double rec = (aiResponse != null) ? aiResponse.getRecommendedPrice() : null;
            throw new AiIntegrationException("AI recommended a price out of the required bounds. " +
                    "Recommended: " + rec + ", Bounds: [" +
                    effectiveMin + ", " + effectiveMax + "]");
        }

        // P3-41 & P3-43: Enforce base price accuracy; simulation remains read-only
        aiResponse.setBasePrice(facility.getBasePrice());

        // P3-50 & P3-52: Authoritative classification remains backend-deterministic (never overridable by AI)
        aiResponse.setPeakClassification(classification.name());
        aiResponse.setPeakHours(peakHoursFormatted);

        return aiResponse;
    }

    /**
     * P3-44, P3-45, P3-46, P3-47:
     * Authorize, revalidate bounds at approval time, apply new price, and record audit log.
     */
    @Transactional
    public void approvePricing(PricingApprovalRequestDTO requestDTO) {
        validateApprovalRequest(requestDTO);

        Facility facility = facilityRepository.findById(requestDTO.getFacilityId())
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus())) {
            throw new BadRequestException("Facility is not active: " + facility.getFacilityId());
        }
        if (facility.getAvailability() == null || !facility.getAvailability()) {
            throw new BadRequestException("Facility is currently unavailable for pricing approval: " + facility.getFacilityId());
        }

        // P3-44: Approval Authorization
        CustomUserDetails currentUser = verifyOwnership(facility);

        // P3-45: Revalidate Price Bounds at Approval Time using CURRENT authoritative bounds
        Double approvedPrice = requestDTO.getApprovedPrice();
        if (approvedPrice == null || !Double.isFinite(approvedPrice) || approvedPrice <= 0) {
            throw new BadRequestException("Approved price must be a positive finite number: " + approvedPrice);
        }

        // Reload CURRENT authoritative bounds from the authoritative configured policy
        double currentAuthMin = pricingBoundaryPolicy.getAuthoritativeMinPrice();
        double currentAuthMax = pricingBoundaryPolicy.getAuthoritativeMaxPrice();

        // Validate approved price against current authoritative boundaries
        if (approvedPrice < currentAuthMin) {
            throw new BadRequestException("Approved price " + approvedPrice +
                    " is below authoritative minimum allowed price " + currentAuthMin);
        }
        if (approvedPrice > currentAuthMax) {
            throw new BadRequestException("Approved price " + approvedPrice +
                    " exceeds authoritative maximum allowed price " + currentAuthMax);
        }

        // Caller-provided minimumPrice/maximumPrice may only act as additional caller constraints
        // They must NEVER expand or override authoritative backend bounds
        if (requestDTO.getMinimumPrice() != null) {
            if (!Double.isFinite(requestDTO.getMinimumPrice()) || requestDTO.getMinimumPrice() < 0) {
                throw new BadRequestException("Minimum price bound must be a non-negative finite number");
            }
            double effectiveMin = Math.max(currentAuthMin, requestDTO.getMinimumPrice());
            if (approvedPrice < effectiveMin) {
                throw new BadRequestException("Approved price " + approvedPrice +
                        " is below minimum allowed price " + effectiveMin);
            }
        }

        if (requestDTO.getMaximumPrice() != null) {
            if (!Double.isFinite(requestDTO.getMaximumPrice()) || requestDTO.getMaximumPrice() < 0) {
                throw new BadRequestException("Maximum price bound must be a non-negative finite number");
            }
            double effectiveMax = Math.min(currentAuthMax, requestDTO.getMaximumPrice());
            if (approvedPrice > effectiveMax) {
                throw new BadRequestException("Approved price " + approvedPrice +
                        " exceeds maximum allowed price " + effectiveMax);
            }
        }

        if (requestDTO.getMinimumPrice() != null && requestDTO.getMaximumPrice() != null) {
            if (requestDTO.getMinimumPrice() > requestDTO.getMaximumPrice()) {
                throw new BadRequestException("Minimum price cannot be greater than maximum price");
            }
        }

        // P3-46: Apply only valid, authorized, bounded approved price
        Double oldPrice = facility.getBasePrice();
        facility.setBasePrice(approvedPrice);
        facilityRepository.save(facility);

        // P3-47: Record auditable approval/application information
        AuditLog auditLog = new AuditLog();
        auditLog.setAction("PRICE_APPROVAL");
        auditLog.setEntityType("FACILITY");
        auditLog.setEntityId(facility.getFacilityId());
        auditLog.setOldValue(String.valueOf(oldPrice));
        auditLog.setNewValue(String.valueOf(approvedPrice));
        auditLog.setPerformedBy(currentUser.getUser());
        auditLog.setTimestamp(LocalDateTime.now());

        auditLogRepository.save(auditLog);
    }

    private void validateSimulationRequest(PricingSimulationRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BadRequestException("Simulation request cannot be null");
        }
        if (requestDTO.getFacilityId() == null || requestDTO.getFacilityId().trim().isEmpty()) {
            throw new BadRequestException("Facility ID is required");
        }
        if (requestDTO.getMinimumPrice() == null || requestDTO.getMaximumPrice() == null) {
            throw new BadRequestException("Minimum and maximum price bounds are required");
        }
        if (!Double.isFinite(requestDTO.getMinimumPrice()) || !Double.isFinite(requestDTO.getMaximumPrice())) {
            throw new BadRequestException("Price bounds must be finite numbers");
        }
        if (requestDTO.getMinimumPrice() < 0 || requestDTO.getMaximumPrice() < 0) {
            throw new BadRequestException("Price bounds cannot be negative");
        }
        if (requestDTO.getMinimumPrice() > requestDTO.getMaximumPrice()) {
            throw new BadRequestException("Minimum price cannot be greater than maximum price");
        }
        if (requestDTO.getTargetDate() != null && requestDTO.getTargetDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Target date cannot be in the past: " + requestDTO.getTargetDate());
        }
    }

    private void validateApprovalRequest(PricingApprovalRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BadRequestException("Approval request cannot be null");
        }
        if (requestDTO.getFacilityId() == null || requestDTO.getFacilityId().trim().isEmpty()) {
            throw new BadRequestException("Facility ID is required");
        }
        if (requestDTO.getApprovedPrice() == null) {
            throw new BadRequestException("Approved price is required");
        }
    }

    private String buildSimulationPrompt(PricingSimulationRequestDTO request, Facility facility,
                                         double occupancyPercentage, LocalDate targetDate,
                                         Long totalSlots, double effectiveMin, double effectiveMax,
                                         PeakOffPeakClassification classification, List<String> peakHoursFormatted) {
        String openingTimeStr = facility.getOpeningTime() != null ? facility.getOpeningTime().toString() : "Not Specified";
        String closingTimeStr = facility.getClosingTime() != null ? facility.getClosingTime().toString() : "Not Specified";
        String dayOfWeekStr = targetDate != null ? targetDate.getDayOfWeek().name() : "N/A";
        long slotsCount = totalSlots != null ? totalSlots : 0L;
        String peakHoursStr = (peakHoursFormatted != null && !peakHoursFormatted.isEmpty())
                ? String.join(", ", peakHoursFormatted)
                : "None (Uniform booking distribution)";
        String targetTimeStr = (request != null && request.getTargetTime() != null)
                ? request.getTargetTime().toString()
                : "Not Specified";
        String classificationStr = classification != null ? classification.name() : "OFF_PEAK";

        return "You are an AI Dynamic Pricing Simulator.\n" +
               "A facility owner wants to optimize their base price based on current demand.\n\n" +
               "Facility Context:\n" +
               "- Facility Name: " + facility.getName() + "\n" +
               "- City: " + facility.getCity() + "\n" +
               "- Operating Hours: " + openingTimeStr + " to " + closingTimeStr + "\n" +
               "- Target Date: " + targetDate + " (" + dayOfWeekStr + ")\n" +
               "- Target Time: " + targetTimeStr + "\n" +
               "- Deterministic Peak/Off-Peak Classification: " + classificationStr + "\n" +
               "- Facility Peak Hours: " + peakHoursStr + "\n" +
               "- Active Slots on Target Date: " + slotsCount + "\n" +
               "- Current Base Price: " + facility.getBasePrice() + "\n" +
               "- Recent Occupancy Average: " + String.format("%.1f", occupancyPercentage) + "%\n" +
               "- Minimum Allowed Price Bound: " + effectiveMin + "\n" +
               "- Maximum Allowed Price Bound: " + effectiveMax + "\n\n" +
               "Recommend a new base price. The recommended price MUST be strictly between the Minimum and Maximum price bounds.\n" +
               "Output ONLY valid JSON strictly matching this structure, with no markdown formatting or extra text:\n" +
               "{\n" +
               "  \"recommendedPrice\": 150.0,\n" +
               "  \"demandLevel\": \"HIGH\",\n" +
               "  \"factors\": [\"High recent occupancy justifies a price increase\"]\n" +
               "}";
    }

    private CustomUserDetails verifyOwnership(Facility facility) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();

            boolean isAdmin = userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_ROLE_ADMIN"));
            if (isAdmin) {
                return userDetails;
            }

            String currentUserId = userDetails.getUser().getUserId();
            boolean isOwner = facility.getOwner() != null && facility.getOwner().getUser() != null
                    && facility.getOwner().getUser().getUserId().equals(currentUserId);
            boolean isManager = facility.getManager() != null && facility.getManager().getUser() != null
                    && facility.getManager().getUser().getUserId().equals(currentUserId);

            if (!isOwner && !isManager) {
                throw new AccessDeniedException("You do not have permission to manage pricing for this facility.");
            }
            return userDetails;
        }
        throw new AccessDeniedException("Authentication required.");
    }
}
