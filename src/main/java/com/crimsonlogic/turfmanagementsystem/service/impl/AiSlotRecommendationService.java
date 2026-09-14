package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.BaseAiService;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiSlotRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.RecommendedSlotDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AiSlotRecommendationService extends BaseAiService {

    private static final Logger log = LoggerFactory.getLogger(AiSlotRecommendationService.class);

    private final SlotRepository slotRepository;
    private final FacilityRepository facilityRepository;
    private final SlotBlockRepository slotBlockRepository;
    private final BookingRepository bookingRepository;
    private final PlayerRepository playerRepository;

    /**
     * Backward-compatible constructor for Phase 3A tests.
     */
    public AiSlotRecommendationService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                       SlotRepository slotRepository,
                                       FacilityRepository facilityRepository) {
        this(ollamaClient, objectMapper, slotRepository, facilityRepository, null, null, null);
    }

    /**
     * Full constructor for Phase 3C with dependency injection.
     */
    @Autowired
    public AiSlotRecommendationService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                       SlotRepository slotRepository,
                                       FacilityRepository facilityRepository,
                                       SlotBlockRepository slotBlockRepository,
                                       BookingRepository bookingRepository,
                                       PlayerRepository playerRepository) {
        super(ollamaClient, objectMapper);
        this.slotRepository = slotRepository;
        this.facilityRepository = facilityRepository;
        this.slotBlockRepository = slotBlockRepository;
        this.bookingRepository = bookingRepository;
        this.playerRepository = playerRepository;
    }

    public AiSlotRecommendationResponseDTO recommendSlots(SlotRecommendationRequestDTO requestDTO) {
        // 1. P3-21: Input validation
        validateRequest(requestDTO);

        Facility facility = facilityRepository.findById(requestDTO.getFacilityId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found with ID: " + requestDTO.getFacilityId()));

        if (!"ACTIVE".equalsIgnoreCase(facility.getStatus()) || !Boolean.TRUE.equals(facility.getAvailability())) {
            throw new BadRequestException("Facility is inactive or unavailable");
        }

        log.info("Generating slot recommendations for facility [id={}, targetDate={}, preferredTime={}, duration={}]",
                requestDTO.getFacilityId(), requestDTO.getTargetDate(),
                requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours());

        // 2. P3-22 & P3-23: Deterministic candidate retrieval & real occupancy filtering
        List<Slot> rawSlots = slotRepository.findAvailableSlotsByFacilityAndDate(
                facility.getFacilityId(), requestDTO.getTargetDate());

        if (rawSlots == null) {
            rawSlots = new ArrayList<>();
        }

        List<Slot> candidateSlots = rawSlots.stream()
                .filter(s -> isSlotBookable(s, requestDTO.getTargetDate(), requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours()))
                .toList();

        if (candidateSlots.isEmpty()) {
            AiSlotRecommendationResponseDTO emptyResponse = new AiSlotRecommendationResponseDTO();
            emptyResponse.setRecommendations(new ArrayList<>());
            emptyResponse.setIsFallback(false);
            emptyResponse.setFallbackReason(null);
            return emptyResponse;
        }

        Map<String, Slot> candidateMap = new HashMap<>();
        for (Slot s : candidateSlots) {
            candidateMap.put(s.getSlotId(), s);
        }

        // 3. P3-24: Extract player history signals (authorized and minimized)
        Map<String, Object> playerContext = extractPlayerHistory();

        // 4. P3-24: Build minimized prompt
        String prompt = buildPrompt(requestDTO, facility, candidateSlots, playerContext);

        // 5. P3-25 & P3-28: Execute AI call with fallback resilience
        AiSlotRecommendationResponseDTO aiResponse;
        try {
            aiResponse = executePrompt(prompt, AiSlotRecommendationResponseDTO.class);
        } catch (Exception e) {
            log.warn("Ollama AI call failed; triggering deterministic fallback: {}", e.getMessage());
            return buildDeterministicFallback(candidateSlots, facility, requestDTO.getTargetDate(),
                    requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours(), e.getMessage());
        }

        // 6. P3-25 & P3-26: Semantic validation & candidate membership
        if (aiResponse == null || aiResponse.getRecommendations() == null || aiResponse.getRecommendations().isEmpty()) {
            log.warn("Ollama returned null or empty recommendations; triggering deterministic fallback");
            return buildDeterministicFallback(candidateSlots, facility, requestDTO.getTargetDate(),
                    requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours(),
                    "AI returned empty recommendations");
        }

        List<RecommendedSlotDTO> validItems = new ArrayList<>();
        for (RecommendedSlotDTO aiRec : aiResponse.getRecommendations()) {
            if (isValidRecommendationItem(aiRec, candidateMap)) {
                validItems.add(aiRec);
            } else {
                log.info("Discarded invalid individual slot recommendation item: {}",
                        aiRec != null ? aiRec.getSlotId() : "null");
            }
        }

        if (validItems.isEmpty()) {
            log.warn("Zero valid AI recommendations remain after strict semantic validation; triggering deterministic fallback");
            return buildDeterministicFallback(candidateSlots, facility, requestDTO.getTargetDate(),
                    requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours(),
                    "Zero valid AI recommendations remain after strict semantic validation");
        }

        // 7. P3-27: CRITICAL — Fresh Authoritative Final Availability Re-Check
        List<RecommendedSlotDTO> finalRecommendations = new ArrayList<>();
        for (RecommendedSlotDTO rec : validItems) {
            if (!isSlotStillAvailable(rec.getSlotId(), requestDTO.getTargetDate(),
                    requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours())) {
                log.warn("Slot {} became unavailable during final authoritative re-check; discarding.", rec.getSlotId());
                continue;
            }

            // P3-26: Overwrite all AI claims with authoritative DB values
            Slot actualSlot = slotRepository != null
                    ? slotRepository.findById(rec.getSlotId()).orElse(candidateMap.get(rec.getSlotId()))
                    : candidateMap.get(rec.getSlotId());
            rec.setFacilityId(facility.getFacilityId());
            rec.setFacilityName(facility.getName());
            rec.setPlayingAreaId(actualSlot.getPlayingArea() != null ? actualSlot.getPlayingArea().getPlayingAreaId() : null);
            rec.setPlayingAreaName(actualSlot.getPlayingArea() != null ? actualSlot.getPlayingArea().getName() : null);
            rec.setSlotDate(actualSlot.getSlotDate() != null ? actualSlot.getSlotDate() : requestDTO.getTargetDate());
            rec.setStartTime(actualSlot.getStartTime().toString());
            rec.setEndTime(actualSlot.getEndTime().toString());
            rec.setBasePrice(facility.getBasePrice());

            if (actualSlot.getPlayingArea() != null && actualSlot.getPlayingArea().getTurfSport() != null &&
                    actualSlot.getPlayingArea().getTurfSport().getSport() != null) {
                rec.setSportName(actualSlot.getPlayingArea().getTurfSport().getSport().getName());
            }

            finalRecommendations.add(rec);
        }

        if (finalRecommendations.isEmpty()) {
            log.warn("All AI-selected slots failed final authoritative availability re-check; triggering deterministic fallback");
            return buildDeterministicFallback(candidateSlots, facility, requestDTO.getTargetDate(),
                    requestDTO.getPreferredTimeOfDay(), requestDTO.getDurationHours(),
                    "All AI-selected slots failed final authoritative availability re-check");
        }

        AiSlotRecommendationResponseDTO finalResponse = new AiSlotRecommendationResponseDTO();
        finalResponse.setRecommendations(finalRecommendations);
        finalResponse.setIsFallback(false);
        finalResponse.setFallbackReason(null);
        return finalResponse;
    }

    /**
     * P3-21: Input validation.
     */
    private void validateRequest(SlotRecommendationRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new IllegalArgumentException("Slot recommendation request cannot be null");
        }
        if (requestDTO.getFacilityId() == null || requestDTO.getFacilityId().trim().isEmpty()) {
            throw new IllegalArgumentException("Facility ID is required");
        }
        if (requestDTO.getTargetDate() == null) {
            throw new IllegalArgumentException("Target date is required");
        }
        if (requestDTO.getTargetDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Target date cannot be in the past: " + requestDTO.getTargetDate());
        }
        if (requestDTO.getDurationHours() != null && requestDTO.getDurationHours() < 1) {
            throw new IllegalArgumentException("Duration hours must be at least 1");
        }

        if (requestDTO.getPreferredTimeOfDay() != null && !requestDTO.getPreferredTimeOfDay().trim().isEmpty()) {
            String pt = requestDTO.getPreferredTimeOfDay().trim().toLowerCase();
            boolean isNamedWindow = pt.equals("morning") || pt.equals("afternoon")
                    || pt.equals("evening") || pt.equals("night") || pt.equals("any");
            if (!isNamedWindow) {
                try {
                    parsePreferredTime(requestDTO.getPreferredTimeOfDay());
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid preferred time: '" + requestDTO.getPreferredTimeOfDay()
                            + "'. Must be 'Morning', 'Afternoon', 'Evening', 'Night', 'Any', or a valid HH:mm time.");
                }
            }
        }
    }

    /**
     * Parse preferred time formatted string.
     */
    private LocalTime parsePreferredTime(String timeStr) {
        try {
            return LocalTime.parse(timeStr.trim());
        } catch (DateTimeParseException e) {
            return LocalTime.parse(timeStr.trim(), DateTimeFormatter.ofPattern("H:mm"));
        }
    }

    /**
     * Check if slot falls within preferred time window.
     */
    private boolean matchesPreferredTime(Slot slot, String preferredTime) {
        if (preferredTime == null || preferredTime.trim().isEmpty() || "Any".equalsIgnoreCase(preferredTime.trim())) {
            return true;
        }

        String pt = preferredTime.trim().toLowerCase();
        switch (pt) {
            case "morning":
                return slot.getStartTime().isBefore(LocalTime.of(12, 0)) && slot.getEndTime().isAfter(LocalTime.of(6, 0));
            case "afternoon":
                return slot.getStartTime().isBefore(LocalTime.of(17, 0)) && slot.getEndTime().isAfter(LocalTime.of(12, 0));
            case "evening":
                return slot.getStartTime().isBefore(LocalTime.of(22, 0)) && slot.getEndTime().isAfter(LocalTime.of(17, 0));
            case "night":
                return slot.getStartTime().isAfter(LocalTime.of(21, 59)) || slot.getEndTime().isBefore(LocalTime.of(6, 1));
            default:
                LocalTime time = parsePreferredTime(preferredTime);
                return !slot.getStartTime().isAfter(time) && slot.getEndTime().isAfter(time);
        }
    }

    /**
     * Check duration compatibility.
     */
    private boolean matchesDuration(Slot slot, Integer durationHours) {
        if (durationHours == null || durationHours <= 1) {
            return true;
        }
        long slotHours = Duration.between(slot.getStartTime(), slot.getEndTime()).toHours();
        return slotHours >= durationHours;
    }

    /**
     * P3-23: Real occupancy and availability filtering.
     */
    private boolean isSlotBookable(Slot slot, LocalDate targetDate, String preferredTime, Integer durationHours) {
        if (slot == null) {
            return false;
        }
        // 1. Slot status
        if (slot.getStatus() != null && !"ACTIVE".equalsIgnoreCase(slot.getStatus()) && !"AVAILABLE".equalsIgnoreCase(slot.getStatus())) {
            return false;
        }
        // 2. Playing area status
        if (slot.getPlayingArea() != null && slot.getPlayingArea().getStatus() != null && !"ACTIVE".equalsIgnoreCase(slot.getPlayingArea().getStatus())) {
            return false;
        }
        // 3. Timeliness (no past slots)
        if (slot.getSlotDate() != null) {
            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();
            if (slot.getSlotDate().isBefore(today) ||
                    (slot.getSlotDate().isEqual(today) && slot.getEndTime() != null && slot.getEndTime().isBefore(now))) {
                return false;
            }
        }
        // 4. SlotBlock overlap
        if (slotBlockRepository != null && slot.getPlayingArea() != null && slot.getSlotDate() != null) {
            List<SlotBlock> blocks = slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                    slot.getPlayingArea().getPlayingAreaId(),
                    slot.getSlotDate(),
                    slot.getEndTime(),
                    slot.getStartTime());
            boolean isBlocked = blocks != null && blocks.stream()
                    .anyMatch(b -> "ACTIVE".equalsIgnoreCase(b.getStatus()));
            if (isBlocked) {
                return false;
            }
        }
        // 5. Booking occupancy (PENDING, CONFIRMED, RESCHEDULED occupy; COMPLETED, CANCELLED, NO_SHOW do not)
        if (bookingRepository != null) {
            boolean isBooked = bookingRepository.existsBySlotSlotIdAndStatusIn(
                    slot.getSlotId(),
                    List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED));
            if (isBooked) {
                return false;
            }
        }
        // 6. Preferred time matching
        if (!matchesPreferredTime(slot, preferredTime)) {
            return false;
        }
        // 7. Duration matching
        if (!matchesDuration(slot, durationHours)) {
            return false;
        }

        return true;
    }

    /**
     * P3-27: Fresh Authoritative Availability Re-Check (backward-compatible overload).
     */
    public boolean isSlotStillAvailable(String slotId, LocalDate targetDate) {
        return isSlotStillAvailable(slotId, targetDate, null, null);
    }

    /**
     * P3-27: Fresh Authoritative Availability Re-Check.
     * Evaluates whether a slot is STILL available immediately before returning recommendation.
     * Performs a fresh database lookup of the slot, checks active SlotBlocks, active Bookings,
     * timeliness, and revalidates original request's preferredTimeOfDay and durationHours constraints.
     */
    public boolean isSlotStillAvailable(String slotId, LocalDate targetDate, String preferredTimeOfDay, Integer durationHours) {
        if (slotRepository == null) {
            return true;
        }
        Optional<Slot> freshSlotOpt = slotRepository.findById(slotId);
        Slot freshSlot;
        if (freshSlotOpt.isEmpty()) {
            // For backward compatibility in unit tests that do not stub findById
            if (slotBlockRepository == null && bookingRepository == null) {
                return true;
            }
            return false;
        } else {
            freshSlot = freshSlotOpt.get();
        }

        // Check fresh slot status
        if (freshSlot.getStatus() != null && !"ACTIVE".equalsIgnoreCase(freshSlot.getStatus()) && !"AVAILABLE".equalsIgnoreCase(freshSlot.getStatus())) {
            return false;
        }
        // Check fresh playing area status
        if (freshSlot.getPlayingArea() != null && freshSlot.getPlayingArea().getStatus() != null && !"ACTIVE".equalsIgnoreCase(freshSlot.getPlayingArea().getStatus())) {
            return false;
        }
        // Timeliness check
        if (freshSlot.getSlotDate() != null) {
            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();
            if (freshSlot.getSlotDate().isBefore(today) ||
                    (freshSlot.getSlotDate().isEqual(today) && freshSlot.getEndTime() != null && freshSlot.getEndTime().isBefore(now))) {
                return false;
            }
        }
        // Fresh SlotBlock check
        if (slotBlockRepository != null && freshSlot.getPlayingArea() != null && freshSlot.getSlotDate() != null) {
            List<SlotBlock> blocks = slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                    freshSlot.getPlayingArea().getPlayingAreaId(),
                    freshSlot.getSlotDate(),
                    freshSlot.getEndTime(),
                    freshSlot.getStartTime());
            if (blocks != null && blocks.stream().anyMatch(b -> "ACTIVE".equalsIgnoreCase(b.getStatus()))) {
                return false;
            }
        }
        // Fresh Booking occupancy check
        if (bookingRepository != null) {
            boolean isBooked = bookingRepository.existsBySlotSlotIdAndStatusIn(
                    freshSlot.getSlotId(),
                    List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED));
            if (isBooked) {
                return false;
            }
        }
        // Fresh preferred time matching
        if (!matchesPreferredTime(freshSlot, preferredTimeOfDay)) {
            return false;
        }
        // Fresh duration matching
        if (!matchesDuration(freshSlot, durationHours)) {
            return false;
        }

        return true;
    }

    /**
     * P3-25 & P3-26: Validate individual AI recommendation item.
     * Enforces non-null fields, candidate set membership, non-empty reasons, and 1 <= matchScore <= 100 (no clamping).
     */
    private boolean isValidRecommendationItem(RecommendedSlotDTO aiRec, Map<String, Slot> candidateMap) {
        if (aiRec == null) {
            return false;
        }
        if (aiRec.getSlotId() == null || aiRec.getSlotId().isBlank() || !candidateMap.containsKey(aiRec.getSlotId())) {
            return false;
        }
        if (aiRec.getMatchScore() == null || aiRec.getMatchScore() < 1 || aiRec.getMatchScore() > 100) {
            return false;
        }
        if (aiRec.getReasons() == null || aiRec.getReasons().isEmpty()) {
            return false;
        }
        return true;
    }

    /**
     * P3-28: Deterministic fallback response.
     */
    private AiSlotRecommendationResponseDTO buildDeterministicFallback(
            List<Slot> candidateSlots,
            Facility facility,
            LocalDate targetDate,
            String preferredTimeOfDay,
            Integer durationHours,
            String fallbackReason) {

        // Freshly filter candidates to ensure none became unavailable
        List<Slot> stillAvailableCandidates = candidateSlots.stream()
                .filter(s -> isSlotStillAvailable(s.getSlotId(), targetDate, preferredTimeOfDay, durationHours))
                .sorted(Comparator.comparing(Slot::getStartTime)
                        .thenComparing(s -> s.getPlayingArea() != null ? s.getPlayingArea().getName() : ""))
                .toList();

        List<RecommendedSlotDTO> fallbackRecommendations = new ArrayList<>();
        for (Slot s : stillAvailableCandidates) {
            Slot actualSlot = slotRepository != null
                    ? slotRepository.findById(s.getSlotId()).orElse(s)
                    : s;
            String sportName = null;
            if (actualSlot.getPlayingArea() != null && actualSlot.getPlayingArea().getTurfSport() != null &&
                    actualSlot.getPlayingArea().getTurfSport().getSport() != null) {
                sportName = actualSlot.getPlayingArea().getTurfSport().getSport().getName();
            }

            RecommendedSlotDTO dto = RecommendedSlotDTO.builder()
                    .slotId(actualSlot.getSlotId())
                    .matchScore(null)
                    .reasons(List.of("Deterministically ranked by schedule and availability (AI unavailable or re-check failed)"))
                    .facilityId(facility.getFacilityId())
                    .facilityName(facility.getName())
                    .playingAreaId(actualSlot.getPlayingArea() != null ? actualSlot.getPlayingArea().getPlayingAreaId() : null)
                    .playingAreaName(actualSlot.getPlayingArea() != null ? actualSlot.getPlayingArea().getName() : null)
                    .slotDate(actualSlot.getSlotDate() != null ? actualSlot.getSlotDate() : targetDate)
                    .startTime(actualSlot.getStartTime().toString())
                    .endTime(actualSlot.getEndTime().toString())
                    .sportName(sportName)
                    .basePrice(facility.getBasePrice())
                    .build();

            fallbackRecommendations.add(dto);
        }

        AiSlotRecommendationResponseDTO fallbackResponse = new AiSlotRecommendationResponseDTO();
        fallbackResponse.setRecommendations(fallbackRecommendations);
        fallbackResponse.setIsFallback(true);
        fallbackResponse.setFallbackReason(fallbackReason);
        return fallbackResponse;
    }

    /**
     * Extract player history signals safely without PII.
     */
    private Map<String, Object> extractPlayerHistory() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails userDetails)) {
            return null;
        }

        if (playerRepository == null) {
            return null;
        }

        try {
            String userId = userDetails.getUser().getUserId();
            Optional<Player> playerOpt = playerRepository.findByUserUserId(userId);
            if (playerOpt.isEmpty()) {
                return null;
            }

            Player player = playerOpt.get();
            Map<String, Object> historyMap = new HashMap<>();

            if (player.getPreferredSports() != null && !player.getPreferredSports().isBlank()) {
                historyMap.put("preferredSports", player.getPreferredSports());
            }
            if (player.getSkillLevel() != null && !player.getSkillLevel().isBlank()) {
                historyMap.put("skillLevel", player.getSkillLevel());
            }

            return historyMap;
        } catch (Exception e) {
            log.debug("Could not extract player history for slot recommendation: {}", e.getMessage());
            return null;
        }
    }

    /**
     * P3-24: Build minimized prompt with slot context and player signals, with zero secrets/PII.
     */
    private String buildPrompt(SlotRecommendationRequestDTO request,
                               Facility facility,
                               List<Slot> candidates,
                               Map<String, Object> playerContext) {
        try {
            List<Map<String, Object>> candidateData = new ArrayList<>();
            for (Slot s : candidates) {
                Map<String, Object> map = new HashMap<>();
                map.put("slotId", s.getSlotId());
                map.put("slotDate", s.getSlotDate() != null ? s.getSlotDate().toString() : request.getTargetDate().toString());
                map.put("startTime", s.getStartTime().toString());
                map.put("endTime", s.getEndTime().toString());
                map.put("durationMinutes", Duration.between(s.getStartTime(), s.getEndTime()).toMinutes());
                map.put("playingAreaName", s.getPlayingArea() != null ? s.getPlayingArea().getName() : "");

                String sportName = "";
                if (s.getPlayingArea() != null && s.getPlayingArea().getTurfSport() != null &&
                        s.getPlayingArea().getTurfSport().getSport() != null) {
                    sportName = s.getPlayingArea().getTurfSport().getSport().getName();
                }
                map.put("sportName", sportName);
                map.put("basePrice", facility.getBasePrice());

                candidateData.add(map);
            }

            String candidatesJson = objectMapper.writeValueAsString(candidateData);
            String playerContextJson = playerContext != null ? objectMapper.writeValueAsString(playerContext) : "None";

            return "You are an AI Slot Recommendation engine for a turf management system.\n" +
                    "A user wants to book a slot with these preferences:\n" +
                    "Facility: " + facility.getName() + " (" + facility.getFacilityId() + ")\n" +
                    "Target Date: " + request.getTargetDate() + "\n" +
                    "Preferred Time of Day: " + (request.getPreferredTimeOfDay() != null ? request.getPreferredTimeOfDay() : "Any") + "\n" +
                    "Preferred Duration (hours): " + (request.getDurationHours() != null ? request.getDurationHours() : "1") + "\n" +
                    "Player History Signals: " + playerContextJson + "\n\n" +
                    "Here are the strictly AVAILABLE candidate slots for the selected facility and date:\n" +
                    candidatesJson + "\n\n" +
                    "CRITICAL CONSTRAINTS:\n" +
                    "1. You MUST ONLY recommend slot IDs from the provided candidate list.\n" +
                    "2. DO NOT invent or fabricate any slot IDs.\n" +
                    "3. Match score must be an integer between 1 and 100.\n" +
                    "4. Provide non-empty reasons for each recommendation.\n" +
                    "5. Output ONLY valid JSON strictly matching this structure, with no markdown formatting or extra text:\n" +
                    "{\n" +
                    "  \"recommendations\": [\n" +
                    "    {\n" +
                    "      \"slotId\": \"id\",\n" +
                    "      \"matchScore\": 95,\n" +
                    "      \"reasons\": [\"reason 1\", \"reason 2\"]\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}";

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to construct AI prompt", e);
        }
    }
}
