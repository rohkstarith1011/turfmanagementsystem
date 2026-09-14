package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.BaseAiService;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TurfRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiTurfRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.RecommendedTurfDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.TurfAmenity;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.ReviewRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SportRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfAmenityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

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
import java.util.stream.Collectors;

@Service
public class AiTurfRecommendationService extends BaseAiService {

    private static final Logger log = LoggerFactory.getLogger(AiTurfRecommendationService.class);

    private final FacilityRepository facilityRepository;
    private final TurfSportRepository turfSportRepository;
    private final ReviewRepository reviewRepository;
    private final SlotRepository slotRepository;
    private final SlotBlockRepository slotBlockRepository;
    private final BookingRepository bookingRepository;
    private final SportRepository sportRepository;
    private final TurfAmenityRepository turfAmenityRepository;
    private final PlayerRepository playerRepository;

    /**
     * 5-argument constructor preserved for backward compatibility with 3A tests.
     */
    public AiTurfRecommendationService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                       FacilityRepository facilityRepository,
                                       TurfSportRepository turfSportRepository,
                                       ReviewRepository reviewRepository) {
        this(ollamaClient, objectMapper, facilityRepository, turfSportRepository, reviewRepository,
                null, null, null, null, null, null);
    }

    /**
     * Full constructor for complete Phase 3B dependency injection.
     */
    @Autowired
    public AiTurfRecommendationService(OllamaClient ollamaClient, ObjectMapper objectMapper,
                                       FacilityRepository facilityRepository,
                                       TurfSportRepository turfSportRepository,
                                       ReviewRepository reviewRepository,
                                       SlotRepository slotRepository,
                                       SlotBlockRepository slotBlockRepository,
                                       BookingRepository bookingRepository,
                                       SportRepository sportRepository,
                                       TurfAmenityRepository turfAmenityRepository,
                                       PlayerRepository playerRepository) {
        super(ollamaClient, objectMapper);
        this.facilityRepository = facilityRepository;
        this.turfSportRepository = turfSportRepository;
        this.reviewRepository = reviewRepository;
        this.slotRepository = slotRepository;
        this.slotBlockRepository = slotBlockRepository;
        this.bookingRepository = bookingRepository;
        this.sportRepository = sportRepository;
        this.turfAmenityRepository = turfAmenityRepository;
        this.playerRepository = playerRepository;
    }

    public AiTurfRecommendationResponseDTO recommendTurfs(TurfRecommendationRequestDTO requestDTO) {
        // 1. P3-11: Validate player inputs and recommendation request contract
        validateRequest(requestDTO);

        log.info("Generating turf recommendations for city: {}, sportId: {}, maxBudget: {}, preferredTime: {}, date: {}",
                requestDTO.getCity(), requestDTO.getSportId(), requestDTO.getMaxBudget(),
                requestDTO.getPreferredTime(), requestDTO.getPreferredDate());

        // 2. Fetch deterministic candidates
        List<Facility> rawFacilities = facilityRepository.findByCityIgnoreCase(requestDTO.getCity().trim());

        List<Facility> candidateFacilities = new ArrayList<>();
        Map<String, Facility> candidateMap = new HashMap<>();
        Map<String, Integer> availableSlotsMap = new HashMap<>();
        Map<String, List<String>> facilityAmenitiesMap = new HashMap<>();
        Map<String, List<String>> facilitySportsMap = new HashMap<>();

        LocalDate targetDate = requestDTO.getPreferredDate() != null ? requestDTO.getPreferredDate() : LocalDate.now();

        for (Facility f : rawFacilities) {
            // P3-12: Filter inactive/unavailable facility
            if (!"ACTIVE".equalsIgnoreCase(f.getStatus()) || !Boolean.TRUE.equals(f.getAvailability())) {
                continue;
            }

            // P3-14: Filter sport deterministically
            if (requestDTO.getSportId() != null && !requestDTO.getSportId().trim().isEmpty()) {
                boolean supportsSport = turfSportRepository.existsByFacilityFacilityIdAndSportSportId(
                        f.getFacilityId(), requestDTO.getSportId().trim());
                if (!supportsSport) {
                    continue;
                }
            }

            // P3-15: Filter budget deterministically
            if (requestDTO.getMaxBudget() != null && f.getBasePrice() > requestDTO.getMaxBudget()) {
                continue;
            }

            // Capacity filter
            if (requestDTO.getGroupSize() != null && f.getCapacity() != null && f.getCapacity() < requestDTO.getGroupSize()) {
                continue;
            }

            // P3-13: Real slot availability
            int availableSlots = checkRealSlotAvailability(f, targetDate, requestDTO.getPreferredTime());
            if (availableSlots == 0 && slotRepository != null) {
                // Exclude facility with 0 bookable slots on requested date/time
                continue;
            }
            availableSlotsMap.put(f.getFacilityId(), availableSlots);

            // P3-16: Collect amenities & sports for context
            List<String> amenities = getFacilityAmenities(f.getFacilityId());
            facilityAmenitiesMap.put(f.getFacilityId(), amenities);

            List<String> sports = getFacilitySports(f.getFacilityId());
            facilitySportsMap.put(f.getFacilityId(), sports);

            candidateFacilities.add(f);
            candidateMap.put(f.getFacilityId(), f);
        }

        // Return empty if no deterministic matches
        if (candidateFacilities.isEmpty()) {
            AiTurfRecommendationResponseDTO emptyResponse = new AiTurfRecommendationResponseDTO();
            emptyResponse.setRecommendations(new ArrayList<>());
            emptyResponse.setIsFallback(false);
            emptyResponse.setFallbackReason(null);
            return emptyResponse;
        }

        // 3. P3-17: Authorized prior booking / player preference signals
        Map<String, Object> playerContext = extractPlayerHistory();

        // 4. P3-16: Build Minimized AI Prompt
        String prompt = buildPrompt(requestDTO, candidateFacilities, availableSlotsMap,
                facilityAmenitiesMap, facilitySportsMap, playerContext);

        // 5. P3-18 / P3-20: Call AI with Fallback Handling
        AiTurfRecommendationResponseDTO aiResponse;
        try {
            aiResponse = executePrompt(prompt, AiTurfRecommendationResponseDTO.class);
        } catch (Exception e) {
            log.warn("Ollama AI call failed; triggering deterministic fallback: {}", e.getMessage());
            return buildDeterministicFallback(candidateFacilities, availableSlotsMap, facilityAmenitiesMap,
                    facilitySportsMap, "AI service unavailable: " + e.getMessage());
        }

        // Case B: Entire AI response is empty or null
        if (aiResponse == null || aiResponse.getRecommendations() == null || aiResponse.getRecommendations().isEmpty()) {
            log.warn("AI returned empty or null recommendations; triggering deterministic fallback");
            return buildDeterministicFallback(candidateFacilities, availableSlotsMap, facilityAmenitiesMap,
                    facilitySportsMap, "AI response contained no recommendations");
        }

        // 6. P3-18 / P3-19: Post-validate AI results (Case A vs Case B)
        List<RecommendedTurfDTO> validatedRecommendations = new ArrayList<>();
        for (RecommendedTurfDTO aiRec : aiResponse.getRecommendations()) {
            if (isValidRecommendationItem(aiRec, candidateMap)) {
                Facility actualFacility = candidateMap.get(aiRec.getFacilityId());

                // P3-19: Overwrite with authoritative database values
                aiRec.setFacilityName(actualFacility.getName());
                aiRec.setBasePrice(actualFacility.getBasePrice());

                Double rating = reviewRepository.findAverageRatingByFacilityId(actualFacility.getFacilityId());
                aiRec.setRating(rating != null ? rating : actualFacility.getRating());

                aiRec.setLocation(actualFacility.getLocation());
                aiRec.setLocality(actualFacility.getLocality());
                aiRec.setCapacity(actualFacility.getCapacity());
                aiRec.setAmenities(facilityAmenitiesMap.get(actualFacility.getFacilityId()));
                aiRec.setSupportedSports(facilitySportsMap.get(actualFacility.getFacilityId()));
                aiRec.setAvailableSlotsCount(availableSlotsMap.get(actualFacility.getFacilityId()));

                validatedRecommendations.add(aiRec);
            } else {
                log.info("Discarded invalid individual recommendation item: {}", aiRec != null ? aiRec.getFacilityId() : "null");
            }
        }

        // Case B: If zero valid recommendations remain after strict semantic validation
        if (validatedRecommendations.isEmpty()) {
            log.warn("Zero valid AI recommendations remain after strict semantic validation; triggering deterministic fallback");
            return buildDeterministicFallback(candidateFacilities, availableSlotsMap, facilityAmenitiesMap,
                    facilitySportsMap, "AI response contained no valid candidate recommendations; ranked deterministically by rating and price");
        }

        // Case A handled: At least one valid item remained
        AiTurfRecommendationResponseDTO finalResponse = new AiTurfRecommendationResponseDTO();
        finalResponse.setRecommendations(validatedRecommendations);
        finalResponse.setIsFallback(false);
        finalResponse.setFallbackReason(null);
        return finalResponse;
    }

    /**
     * P3-11: Validate player input constraints.
     */
    private void validateRequest(TurfRecommendationRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new IllegalArgumentException("Turf recommendation request cannot be null");
        }
        if (requestDTO.getCity() == null || requestDTO.getCity().trim().isEmpty()) {
            throw new IllegalArgumentException("City is required for recommendation");
        }
        if (requestDTO.getMaxBudget() != null && requestDTO.getMaxBudget() < 0) {
            throw new IllegalArgumentException("Maximum budget cannot be negative");
        }
        if (requestDTO.getGroupSize() != null && requestDTO.getGroupSize() < 1) {
            throw new IllegalArgumentException("Group size must be at least 1");
        }
        if (requestDTO.getSportId() != null && !requestDTO.getSportId().trim().isEmpty()) {
            if (sportRepository != null && !sportRepository.existsById(requestDTO.getSportId().trim())) {
                throw new IllegalArgumentException("Sport not found with ID: " + requestDTO.getSportId());
            }
        }
        if (requestDTO.getPreferredTime() != null && !requestDTO.getPreferredTime().trim().isEmpty()) {
            String pt = requestDTO.getPreferredTime().trim().toLowerCase();
            boolean isNamedWindow = pt.equals("morning") || pt.equals("afternoon")
                    || pt.equals("evening") || pt.equals("night") || pt.equals("any");
            if (!isNamedWindow) {
                try {
                    parsePreferredTime(requestDTO.getPreferredTime());
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid preferred time: '" + requestDTO.getPreferredTime()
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
     * P3-13: Real slot availability check derived from domain models.
     */
    private int checkRealSlotAvailability(Facility f, LocalDate targetDate, String preferredTime) {
        if (slotRepository == null) {
            return 1; // Fallback for 3A unit tests that do not mock slotRepository
        }

        List<Slot> slots = slotRepository.findAvailableSlotsByFacilityAndDate(f.getFacilityId(), targetDate);
        if (slots == null || slots.isEmpty()) {
            return 0;
        }

        int trulyAvailable = 0;
        LocalTime now = LocalTime.now();
        LocalDate today = LocalDate.now();

        for (Slot slot : slots) {
            // 1. Check slot active/available status
            if (!"ACTIVE".equalsIgnoreCase(slot.getStatus()) && !"AVAILABLE".equalsIgnoreCase(slot.getStatus())) {
                continue;
            }

            // 2. Check timeliness (no past slots)
            if (slot.getSlotDate().isBefore(today) ||
                    (slot.getSlotDate().isEqual(today) && slot.getEndTime().isBefore(now))) {
                continue;
            }

            // 3. Check SlotBlock overlap
            if (slotBlockRepository != null && slot.getPlayingArea() != null) {
                List<SlotBlock> blocks = slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                        slot.getPlayingArea().getPlayingAreaId(),
                        slot.getSlotDate(),
                        slot.getEndTime(),
                        slot.getStartTime());
                boolean isBlocked = blocks != null && blocks.stream()
                        .anyMatch(b -> "ACTIVE".equalsIgnoreCase(b.getStatus()));
                if (isBlocked) {
                    continue;
                }
            }

            // 4. Check active Booking occupancy (PENDING, CONFIRMED, RESCHEDULED occupy; COMPLETED, CANCELLED, NO_SHOW do not)
            if (bookingRepository != null) {
                boolean isBooked = bookingRepository.existsBySlotSlotIdAndStatusIn(
                        slot.getSlotId(),
                        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED));
                if (isBooked) {
                    continue;
                }
            }

            // 5. Check preferred time matching
            if (!matchesPreferredTime(slot, preferredTime)) {
                continue;
            }

            trulyAvailable++;
        }

        return trulyAvailable;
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
     * P3-16: Fetch facility amenity names.
     */
    private List<String> getFacilityAmenities(String facilityId) {
        if (turfAmenityRepository == null) {
            return new ArrayList<>();
        }
        try {
            List<TurfAmenity> amenities = turfAmenityRepository.findByFacilityFacilityId(facilityId);
            if (amenities != null) {
                return amenities.stream()
                        .filter(ta -> ta.getAmenity() != null && ta.getAmenity().getName() != null)
                        .map(ta -> ta.getAmenity().getName())
                        .distinct()
                        .toList();
            }
        } catch (Exception e) {
            log.debug("Could not fetch amenities for facility {}: {}", facilityId, e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * P3-16: Fetch facility supported sport names.
     */
    private List<String> getFacilitySports(String facilityId) {
        if (turfSportRepository == null) {
            return new ArrayList<>();
        }
        try {
            List<TurfSport> sports = turfSportRepository.findByFacilityFacilityId(facilityId);
            if (sports != null) {
                return sports.stream()
                        .filter(ts -> ts.getSport() != null && ts.getSport().getName() != null)
                        .map(ts -> ts.getSport().getName())
                        .distinct()
                        .toList();
            }
        } catch (Exception e) {
            log.debug("Could not fetch sports for facility {}: {}", facilityId, e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * P3-17: Extract player booking history and preferences without PII.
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

            if (bookingRepository != null) {
                List<Booking> playerBookings = bookingRepository.findByPlayerPlayerId(player.getPlayerId());
                if (playerBookings != null && !playerBookings.isEmpty()) {
                    // Aggregate bookings per facility and calculate truthful booking frequency
                    Map<String, Long> facilityFrequency = playerBookings.stream()
                            .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                            .filter(b -> b.getSlot() != null && b.getSlot().getPlayingArea() != null &&
                                    b.getSlot().getPlayingArea().getFacility() != null &&
                                    b.getSlot().getPlayingArea().getFacility().getFacilityId() != null)
                            .collect(Collectors.groupingBy(
                                    b -> b.getSlot().getPlayingArea().getFacility().getFacilityId(),
                                    Collectors.counting()
                            ));

                    if (!facilityFrequency.isEmpty()) {
                        // Rank facilities by booking frequency descending, tie-breaking deterministically by facilityId
                        List<String> rankedFacilityIds = facilityFrequency.entrySet().stream()
                                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                                        .thenComparing(Map.Entry::getKey))
                                .map(Map.Entry::getKey)
                                .limit(5)
                                .toList();

                        historyMap.put("frequentlyBookedFacilityIds", rankedFacilityIds);
                        historyMap.put("facilityBookingFrequencies", facilityFrequency);
                    }

                    long completedCount = playerBookings.stream()
                            .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                            .count();

                    if (completedCount > 0) {
                        historyMap.put("completedBookingsCount", completedCount);
                    }
                }
            }
            return historyMap;
        } catch (Exception e) {
            log.debug("Could not extract player history: {}", e.getMessage());
            return null;
        }
    }

    /**
     * P3-18 / P3-19: Validate individual AI recommendation item.
     * Enforces non-null fields, candidate set membership, non-empty reasons, and 0 <= matchScore <= 100 (no clamping).
     */
    private boolean isValidRecommendationItem(RecommendedTurfDTO aiRec, Map<String, Facility> candidateMap) {
        if (aiRec == null) {
            return false;
        }
        if (aiRec.getFacilityId() == null || aiRec.getFacilityId().isBlank() || !candidateMap.containsKey(aiRec.getFacilityId())) {
            return false;
        }
        if (aiRec.getMatchScore() == null || aiRec.getMatchScore() < 0 || aiRec.getMatchScore() > 100) {
            return false;
        }
        if (aiRec.getReasons() == null || aiRec.getReasons().isEmpty()) {
            return false;
        }
        return true;
    }

    /**
     * P3-20: Build deterministic fallback response.
     */
    private AiTurfRecommendationResponseDTO buildDeterministicFallback(
            List<Facility> candidateFacilities,
            Map<String, Integer> availableSlotsMap,
            Map<String, List<String>> facilityAmenitiesMap,
            Map<String, List<String>> facilitySportsMap,
            String fallbackReason) {

        List<Facility> sorted = new ArrayList<>(candidateFacilities);
        sorted.sort(Comparator.comparing(Facility::getRating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Facility::getBasePrice));

        List<RecommendedTurfDTO> fallbackList = new ArrayList<>();
        for (Facility f : sorted) {
            Double rating = reviewRepository.findAverageRatingByFacilityId(f.getFacilityId());

            RecommendedTurfDTO dto = RecommendedTurfDTO.builder()
                    .facilityId(f.getFacilityId())
                    .facilityName(f.getName())
                    .matchScore(null)
                    .reasons(List.of("Deterministically ranked by rating and price (AI unavailable or invalid)"))
                    .basePrice(f.getBasePrice())
                    .rating(rating != null ? rating : f.getRating())
                    .location(f.getLocation())
                    .locality(f.getLocality())
                    .capacity(f.getCapacity())
                    .amenities(facilityAmenitiesMap.get(f.getFacilityId()))
                    .supportedSports(facilitySportsMap.get(f.getFacilityId()))
                    .availableSlotsCount(availableSlotsMap.get(f.getFacilityId()))
                    .build();

            fallbackList.add(dto);
        }

        AiTurfRecommendationResponseDTO fallbackResponse = new AiTurfRecommendationResponseDTO();
        fallbackResponse.setRecommendations(fallbackList);
        fallbackResponse.setIsFallback(true);
        fallbackResponse.setFallbackReason(fallbackReason);
        return fallbackResponse;
    }

    /**
     * P3-16: Build minimized prompt containing only necessary context without secrets/PII.
     */
    private String buildPrompt(TurfRecommendationRequestDTO request,
                               List<Facility> candidates,
                               Map<String, Integer> availableSlotsMap,
                               Map<String, List<String>> facilityAmenitiesMap,
                               Map<String, List<String>> facilitySportsMap,
                               Map<String, Object> playerContext) {
        try {
            List<Map<String, Object>> candidateData = new ArrayList<>();
            for (Facility f : candidates) {
                Map<String, Object> map = new HashMap<>();
                map.put("facilityId", f.getFacilityId());
                map.put("facilityName", f.getName());
                map.put("basePrice", f.getBasePrice());

                Double rating = reviewRepository.findAverageRatingByFacilityId(f.getFacilityId());
                map.put("rating", rating != null ? rating : f.getRating());

                map.put("capacity", f.getCapacity());
                map.put("locality", f.getLocality());
                map.put("location", f.getLocation());
                map.put("amenities", facilityAmenitiesMap.getOrDefault(f.getFacilityId(), List.of()));
                map.put("sports", facilitySportsMap.getOrDefault(f.getFacilityId(), List.of()));
                map.put("availableSlotsCount", availableSlotsMap.getOrDefault(f.getFacilityId(), 0));

                candidateData.add(map);
            }

            String candidatesJson = objectMapper.writeValueAsString(candidateData);
            String playerContextJson = playerContext != null ? objectMapper.writeValueAsString(playerContext) : "None";

            return "You are an AI Turf Recommendation engine.\n" +
                    "A user wants to book a turf with these preferences:\n" +
                    "Preferred Time: " + (request.getPreferredTime() != null ? request.getPreferredTime() : "Any") + "\n" +
                    "Group Size: " + (request.getGroupSize() != null ? request.getGroupSize() : "Not specified") + "\n" +
                    "Player History Signals: " + playerContextJson + "\n\n" +
                    "Here are the candidate facilities that meet the user's budget and sport requirements:\n" +
                    candidatesJson + "\n\n" +
                    "CRITICAL CONSTRAINTS:\n" +
                    "1. You MUST ONLY recommend facility IDs from the provided candidate list.\n" +
                    "2. DO NOT invent or fabricate any facility IDs.\n" +
                    "3. Match score must be an integer between 0 and 100.\n" +
                    "4. Provide non-empty reasons for each recommendation.\n" +
                    "5. Output ONLY valid JSON strictly matching this structure, with no markdown formatting or extra text:\n" +
                    "{\n" +
                    "  \"recommendations\": [\n" +
                    "    {\n" +
                    "      \"facilityId\": \"id\",\n" +
                    "      \"facilityName\": \"name\",\n" +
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

