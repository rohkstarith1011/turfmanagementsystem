package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaRequest;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TurfRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiTurfRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.RecommendedTurfDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Amenity;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.TurfAmenity;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3BCorrectiveTest {

    @Mock private FacilityRepository facilityRepository;
    @Mock private TurfSportRepository turfSportRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private SlotBlockRepository slotBlockRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private SportRepository sportRepository;
    @Mock private TurfAmenityRepository turfAmenityRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private RestTemplate restTemplate;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;
    private AiTurfRecommendationService turfRecommendationService;

    private Facility facility1;
    private Facility facility2;
    private PlayingArea playingArea1;
    private Slot slot1;
    private CustomUserDetails playerUserDetails;
    private Player player1;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ollamaClient = new OllamaClient("http://localhost:11434", "llama3.2:latest", 5000, restTemplate);

        turfRecommendationService = new AiTurfRecommendationService(
                ollamaClient, objectMapper, facilityRepository, turfSportRepository, reviewRepository,
                slotRepository, slotBlockRepository, bookingRepository, sportRepository,
                turfAmenityRepository, playerRepository);

        // Facility 1 setup
        facility1 = new Facility();
        facility1.setFacilityId("FAC-1");
        facility1.setName("Downtown Arena");
        facility1.setCity("Metropolis");
        facility1.setStatus("ACTIVE");
        facility1.setAvailability(true);
        facility1.setBasePrice(100.0);
        facility1.setRating(4.5);
        facility1.setCapacity(20);
        facility1.setLocality("Center City");
        facility1.setLocation("Downtown District");

        // Facility 2 setup
        facility2 = new Facility();
        facility2.setFacilityId("FAC-2");
        facility2.setName("Uptown Sports Complex");
        facility2.setCity("Metropolis");
        facility2.setStatus("ACTIVE");
        facility2.setAvailability(true);
        facility2.setBasePrice(150.0);
        facility2.setRating(4.8);
        facility2.setCapacity(30);
        facility2.setLocality("North End");
        facility2.setLocation("Uptown Park");

        // Playing area and slot setup
        playingArea1 = new PlayingArea();
        playingArea1.setPlayingAreaId("PLA-1");
        playingArea1.setName("Pitch Alpha");
        playingArea1.setFacility(facility1);
        playingArea1.setStatus("ACTIVE");

        slot1 = new Slot();
        slot1.setSlotId("SLOT-1");
        slot1.setPlayingArea(playingArea1);
        slot1.setSlotDate(LocalDate.now().plusDays(1));
        slot1.setStartTime(LocalTime.of(18, 0));
        slot1.setEndTime(LocalTime.of(19, 0));
        slot1.setStatus("ACTIVE");

        // Player & Security context setup
        Role rolePlayer = new Role();
        rolePlayer.setRoleName("ROLE_PLAYER");

        User user = new User();
        user.setUserId("USR-PLAYER-1");
        user.setEmail("player1@test.com");
        user.setPassword("hashedSecret");
        user.setStatus(UserStatus.ACTIVE);

        com.crimsonlogic.turfmanagementsystem.entity.UserRole urPlayer = new com.crimsonlogic.turfmanagementsystem.entity.UserRole();
        urPlayer.setUser(user);
        urPlayer.setRole(rolePlayer);
        urPlayer.setStatus(UserStatus.ACTIVE);

        playerUserDetails = new CustomUserDetails(user, List.of(urPlayer));

        player1 = new Player();
        player1.setPlayerId("PLY-1");
        player1.setUser(user);
        player1.setPreferredSports("Football, Cricket");
        player1.setSkillLevel("Intermediate");
        player1.setLocality("Metropolis Center");


        // Default mock behaviors
        when(sportRepository.existsById("SPORT-FOOTBALL")).thenReturn(true);
        when(sportRepository.existsById("SPORT-CRICKET")).thenReturn(true);
        when(turfSportRepository.existsByFacilityFacilityIdAndSportSportId("FAC-1", "SPORT-FOOTBALL")).thenReturn(true);
        when(turfSportRepository.existsByFacilityFacilityIdAndSportSportId("FAC-2", "SPORT-FOOTBALL")).thenReturn(true);

        when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any(LocalDate.class)))
                .thenReturn(List.of(slot1));
        when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-2"), any(LocalDate.class)))
                .thenReturn(List.of(slot1));

        when(reviewRepository.findAverageRatingByFacilityId("FAC-1")).thenReturn(4.5);
        when(reviewRepository.findAverageRatingByFacilityId("FAC-2")).thenReturn(4.8);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockOllamaSuccess(String jsonBody) {
        OllamaResponse resp = new OllamaResponse();
        resp.setResponse(jsonBody);
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(resp, HttpStatus.OK));
    }

    // ==========================================
    // P3-11: REQUEST VALIDATION
    // ==========================================

    @Test
    void test01_ValidRecommendationRequest_HappyPath() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 95, \"reasons\": [\"Great turf\", \"Within budget\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setSportId("SPORT-FOOTBALL");
        req.setMaxBudget(120.0);
        req.setPreferredDate(LocalDate.now().plusDays(1));
        req.setPreferredTime("Evening");
        req.setGroupSize(10);

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertNull(response.getFallbackReason());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
        assertEquals("Downtown Arena", response.getRecommendations().get(0).getFacilityName());
        assertEquals(100.0, response.getRecommendations().get(0).getBasePrice());
        assertEquals(4.5, response.getRecommendations().get(0).getRating());
    }

    @Test
    void test02_InvalidRequest_MissingCity_Rejected() {
        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("   ");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> turfRecommendationService.recommendTurfs(req));
        assertTrue(ex.getMessage().contains("City is required"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test03_InvalidRequest_NegativeBudget_Rejected() {
        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setMaxBudget(-50.0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> turfRecommendationService.recommendTurfs(req));
        assertTrue(ex.getMessage().contains("budget cannot be negative"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test04_InvalidRequest_InvalidGroupSize_Rejected() {
        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setGroupSize(0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> turfRecommendationService.recommendTurfs(req));
        assertTrue(ex.getMessage().contains("Group size must be at least 1"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test05_InvalidRequest_NonexistentSport_Rejected() {
        when(sportRepository.existsById("NONEXISTENT-SPORT")).thenReturn(false);

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setSportId("NONEXISTENT-SPORT");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> turfRecommendationService.recommendTurfs(req));
        assertTrue(ex.getMessage().contains("Sport not found with ID"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test05b_InvalidRequest_InvalidPreferredTime_RejectedBeforeOllama() {
        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setPreferredTime("asdf");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> turfRecommendationService.recommendTurfs(req));
        assertTrue(ex.getMessage().contains("Invalid preferred time"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test05c_ValidRequest_SupportedPreferredTimesAndHHmm_Accepted() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 90, \"reasons\": [\"Good fit\"]}\n" +
                "  ]\n" +
                "}");

        List<String> validTimeValues = List.of("Morning", "Afternoon", "Evening", "Night", "Any", "18:00", "09:30", "9:00");
        for (String validTime : validTimeValues) {
            TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
            req.setCity("Metropolis");
            req.setPreferredTime(validTime);

            assertDoesNotThrow(() -> turfRecommendationService.recommendTurfs(req),
                    "Expected valid time '" + validTime + "' to be accepted without validation exception");
        }
    }

    // ==========================================
    // P3-12: DETERMINISTIC CANDIDATE FILTERING
    // ==========================================

    @Test
    void test06_CandidateFiltering_InactiveFacilityExcluded() {
        facility1.setStatus("INACTIVE");
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test07_CandidateFiltering_UnavailableFacilityExcluded() {
        facility1.setAvailability(false);
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    // ==========================================
    // P3-14 & P3-15: SPORT MATCHING & BUDGET FILTERING
    // ==========================================

    @Test
    void test08_SportMatching_WrongSportCandidateExcluded() {
        when(turfSportRepository.existsByFacilityFacilityIdAndSportSportId("FAC-1", "SPORT-CRICKET")).thenReturn(false);
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setSportId("SPORT-CRICKET");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test09_BudgetFiltering_OverBudgetCandidateExcluded() {
        facility1.setBasePrice(300.0); // Above budget of 200
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setMaxBudget(200.0);

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    // ==========================================
    // P3-13: REAL SLOT AVAILABILITY DERIVED FROM DOMAIN
    // ==========================================

    @Test
    void test10_RealSlotAvailability_NoActiveSlots_Excluded() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));
        when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any(LocalDate.class)))
                .thenReturn(List.of()); // 0 slots

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test11_RealSlotAvailability_ActiveSlotBlock_Excluded() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        SlotBlock block = new SlotBlock();
        block.setStatus("ACTIVE");
        block.setBlockDate(slot1.getSlotDate());
        block.setStartTime(LocalTime.of(17, 30));
        block.setEndTime(LocalTime.of(19, 30));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PLA-1"), eq(slot1.getSlotDate()), eq(slot1.getEndTime()), eq(slot1.getStartTime())))
                .thenReturn(List.of(block));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setPreferredDate(slot1.getSlotDate());

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test12_RealSlotAvailability_InactiveSlotBlock_DoesNotExclude() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        SlotBlock block = new SlotBlock();
        block.setStatus("INACTIVE"); // Inactive maintenance block does NOT occupy slot
        block.setBlockDate(slot1.getSlotDate());
        block.setStartTime(LocalTime.of(17, 30));
        block.setEndTime(LocalTime.of(19, 30));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PLA-1"), eq(slot1.getSlotDate()), eq(slot1.getEndTime()), eq(slot1.getStartTime())))
                .thenReturn(List.of(block));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 90, \"reasons\": [\"Slot available\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setPreferredDate(slot1.getSlotDate());

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test13_RealSlotAvailability_OccupiedBooking_Excluded() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        // Slot has an active CONFIRMED booking
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("SLOT-1"),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED))))
                .thenReturn(true);

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setPreferredDate(slot1.getSlotDate());

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test14_RealSlotAvailability_CompletedOrCancelledBooking_DoesNotExclude() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        // Slot is NOT occupied by active statuses (existsBySlotSlotIdAndStatusIn returns false)
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("SLOT-1"),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED))))
                .thenReturn(false);

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 90, \"reasons\": [\"Slot freed by past or cancelled booking\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setPreferredDate(slot1.getSlotDate());

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    // ==========================================
    // P3-16: CONTEXT ENRICHMENT & PROMPT MINIMIZATION
    // ==========================================

    @Test
    void test15_PromptContext_EnrichedFieldsPresent() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        Amenity amenity = new Amenity();
        amenity.setName("Floodlights");
        TurfAmenity turfAmenity = new TurfAmenity("TA-1", facility1, amenity, "ACTIVE");
        when(turfAmenityRepository.findByFacilityFacilityId("FAC-1")).thenReturn(List.of(turfAmenity));

        Sport sport = new Sport();
        sport.setName("Football");
        TurfSport turfSport = new TurfSport("TS-1", facility1, sport, "ACTIVE");
        when(turfSportRepository.findByFacilityFacilityId("FAC-1")).thenReturn(List.of(turfSport));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 92, \"reasons\": [\"Top amenities\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        turfRecommendationService.recommendTurfs(req);

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertTrue(prompt.contains("Downtown Arena"));
        assertTrue(prompt.contains("Floodlights"));
        assertTrue(prompt.contains("Football"));
        assertTrue(prompt.contains("Center City"));
        assertTrue(prompt.contains("Downtown District"));
        assertTrue(prompt.contains("availableSlotsCount"));
    }

    @Test
    void test16_PromptDataMinimization_NoSecretsOrPii() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 90, \"reasons\": [\"Good fit\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        turfRecommendationService.recommendTurfs(req);

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertFalse(prompt.contains("password"));
        assertFalse(prompt.contains("jwt"));
        assertFalse(prompt.contains("secret"));
        assertFalse(prompt.contains("Bearer"));
        assertFalse(prompt.contains("email"));
        assertFalse(prompt.contains("phone"));
    }

    // ==========================================
    // P3-17: AUTHORIZED PLAYER HISTORY SIGNALS
    // ==========================================

    @Test
    void test17_AuthorizedPlayerHistory_AggregatedContextIncluded() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(playerRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(Optional.of(player1));

        Booking pastBooking = new Booking();
        pastBooking.setStatus(BookingStatus.COMPLETED);
        pastBooking.setSlot(slot1);
        when(bookingRepository.findByPlayerPlayerId("PLY-1")).thenReturn(List.of(pastBooking));

        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 98, \"reasons\": [\"Matches your preferred sports\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        turfRecommendationService.recommendTurfs(req);

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertTrue(prompt.contains("Football, Cricket"));
        assertTrue(prompt.contains("Intermediate"));
        assertTrue(prompt.contains("frequentlyBookedFacilityIds"));
        assertFalse(prompt.contains("USR-PLAYER-1"));
    }

    @Test
    void test18_PlayerHistory_UnauthenticatedOrNoHistory_HandledGracefully() {
        // No authentication in SecurityContext
        SecurityContextHolder.clearContext();

        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 85, \"reasons\": [\"Solid facility\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
    }

    @Test
    void test17b_PlayerHistory_TruthfulFrequencyCalculation_RanksByBookingCount() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(playerRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(Optional.of(player1));

        // Facility 3
        Facility facility3 = new Facility();
        facility3.setFacilityId("FAC-3");
        facility3.setName("Midtown Sports Hub");
        facility3.setCity("Metropolis");
        facility3.setStatus("ACTIVE");
        facility3.setAvailability(true);
        facility3.setBasePrice(120.0);
        facility3.setRating(4.6);

        PlayingArea playingArea2 = new PlayingArea();
        playingArea2.setPlayingAreaId("PLA-2");
        playingArea2.setFacility(facility2);

        Slot slot2 = new Slot();
        slot2.setSlotId("SLOT-2");
        slot2.setPlayingArea(playingArea2);

        PlayingArea playingArea3 = new PlayingArea();
        playingArea3.setPlayingAreaId("PLA-3");
        playingArea3.setFacility(facility3);

        Slot slot3 = new Slot();
        slot3.setSlotId("SLOT-3");
        slot3.setPlayingArea(playingArea3);

        // Player 1 has:
        // FAC-1: 3 bookings
        // FAC-2: 1 booking (plus 1 CANCELLED booking which must be ignored)
        // FAC-3: 2 bookings
        Booking b1_1 = new Booking(); b1_1.setStatus(BookingStatus.COMPLETED); b1_1.setSlot(slot1);
        Booking b1_2 = new Booking(); b1_2.setStatus(BookingStatus.CONFIRMED); b1_2.setSlot(slot1);
        Booking b1_3 = new Booking(); b1_3.setStatus(BookingStatus.COMPLETED); b1_3.setSlot(slot1);

        Booking b2_1 = new Booking(); b2_1.setStatus(BookingStatus.COMPLETED); b2_1.setSlot(slot2);
        Booking b2_cancelled = new Booking(); b2_cancelled.setStatus(BookingStatus.CANCELLED); b2_cancelled.setSlot(slot2);

        Booking b3_1 = new Booking(); b3_1.setStatus(BookingStatus.COMPLETED); b3_1.setSlot(slot3);
        Booking b3_2 = new Booking(); b3_2.setStatus(BookingStatus.CONFIRMED); b3_2.setSlot(slot3);

        List<Booking> player1Bookings = List.of(b1_1, b2_1, b3_1, b1_2, b3_2, b2_cancelled, b1_3);
        when(bookingRepository.findByPlayerPlayerId("PLY-1")).thenReturn(player1Bookings);

        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 95, \"reasons\": [\"Top frequent turf\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        turfRecommendationService.recommendTurfs(req);

        // 1. Verify ONLY authenticated player's history queried
        verify(bookingRepository).findByPlayerPlayerId("PLY-1");
        verify(bookingRepository, never()).findByPlayerPlayerId("PLY-2");

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        // 2. Verify booking frequency ranking: FAC-1 (3) before FAC-3 (2) before FAC-2 (1)
        int listStart = prompt.indexOf("\"frequentlyBookedFacilityIds\":[");
        assertTrue(listStart > 0, "Prompt must contain frequentlyBookedFacilityIds list");
        int listEnd = prompt.indexOf("]", listStart);
        String freqListSub = prompt.substring(listStart, listEnd + 1);

        int idxFac1 = freqListSub.indexOf("FAC-1");
        int idxFac3 = freqListSub.indexOf("FAC-3");
        int idxFac2 = freqListSub.indexOf("FAC-2");

        assertTrue(idxFac1 >= 0 && idxFac3 >= 0 && idxFac2 >= 0, "All 3 facilities must be in frequentlyBookedFacilityIds");
        assertTrue(idxFac1 < idxFac3, "FAC-1 (3 bookings) must rank before FAC-3 (2 bookings)");
        assertTrue(idxFac3 < idxFac2, "FAC-3 (2 bookings) must rank before FAC-2 (1 booking)");

        // 3. Verify truthful frequency map is present
        assertTrue(prompt.contains("\"FAC-1\":3") || prompt.contains("\"FAC-1\": 3"));
        assertTrue(prompt.contains("\"FAC-3\":2") || prompt.contains("\"FAC-3\": 2"));
        assertTrue(prompt.contains("\"FAC-2\":1") || prompt.contains("\"FAC-2\": 1"));

        // 4. Verify NO PII or credentials are sent to Ollama
        assertFalse(prompt.contains("player1@test.com"));
        assertFalse(prompt.contains("hashedSecret"));
        assertFalse(prompt.contains("USR-PLAYER-1"));
        assertFalse(prompt.contains("PLY-1"));
        assertFalse(prompt.contains("Bearer"));
    }

    @Test
    void test18b_PlayerHistory_AuthenticatedWithZeroBookings_HandledSafelyWithoutFabrication() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(playerRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(Optional.of(player1));
        when(bookingRepository.findByPlayerPlayerId("PLY-1")).thenReturn(List.of()); // 0 bookings

        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 88, \"reasons\": [\"Great turf\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertFalse(prompt.contains("frequentlyBookedFacilityIds"), "No history signal should be fabricated when player has 0 bookings");
    }

    // ==========================================
    // P3-18 / P3-19: CASE A vs CASE B VALIDATION & TRUST BOUNDARY
    // ==========================================

    @Test
    void test19_CaseA_SingleInvalidItemDiscarded_RemainingValidKept() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1, facility2));

        // AI returns 1 valid item (FAC-1) and 1 hallucinated item (FAC-FAKE)
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 92, \"reasons\": [\"Great choice\"]},\n" +
                "    {\"facilityId\": \"FAC-FAKE\", \"matchScore\": 99, \"reasons\": [\"Hallucinated\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertNull(response.getFallbackReason());
        // Only FAC-1 remains; FAC-FAKE was safely discarded
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test20_CaseB_AllHallucinatedIds_TriggersFallback() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1, facility2));

        // AI returns ONLY hallucinated IDs
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-FAKE-1\", \"matchScore\": 90, \"reasons\": [\"Fake 1\"]},\n" +
                "    {\"facilityId\": \"FAC-FAKE-2\", \"matchScore\": 85, \"reasons\": [\"Fake 2\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertNotNull(response.getFallbackReason());
        assertTrue(response.getFallbackReason().contains("no valid candidate recommendations"));
        // Deterministically ranked: FAC-2 (rating 4.8) before FAC-1 (rating 4.5)
        assertEquals(2, response.getRecommendations().size());
        assertEquals("FAC-2", response.getRecommendations().get(0).getFacilityId());
        assertEquals("FAC-1", response.getRecommendations().get(1).getFacilityId());
    }

    @Test
    void test21_CaseB_OutOfRangeScore_NoClamping_TriggersFallback() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        // AI returns matchScore of 150 (out of range, must NOT be clamped to 100)
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 150, \"reasons\": [\"Super match\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test22_TrustBoundary_AuthoritativeDbFieldsOverrideAiClaims() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        // AI attempts to invent a fake name, fake price, and fake rating
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"facilityName\": \"AI Hallucinated Name\", \"basePrice\": 10.0, \"rating\": 5.0, \"matchScore\": 90, \"reasons\": [\"Awesome\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        RecommendedTurfDTO rec = response.getRecommendations().get(0);
        // Genuine DB fields enforced
        assertEquals("Downtown Arena", rec.getFacilityName());
        assertEquals(100.0, rec.getBasePrice());
        assertEquals(4.5, rec.getRating());
        assertEquals("Downtown District", rec.getLocation());
        assertEquals("Center City", rec.getLocality());
        assertEquals(20, rec.getCapacity());
    }

    // ==========================================
    // P3-20: DETERMINISTIC FALLBACK UNDER OLLAMA FAILURES
    // ==========================================

    @Test
    void test23_DeterministicFallback_OllamaConnectionFailure() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1, facility2));

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Connection refused: connect"));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertNotNull(response.getFallbackReason());
        assertTrue(response.getFallbackReason().contains("unavailable"));
        // Candidates deterministically ranked by rating descending (FAC-2 rating 4.8 > FAC-1 rating 4.5)
        assertEquals(2, response.getRecommendations().size());
        assertEquals("FAC-2", response.getRecommendations().get(0).getFacilityId());
        assertEquals("FAC-1", response.getRecommendations().get(1).getFacilityId());
    }

    @Test
    void test24_DeterministicFallback_OllamaTimeout() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Read timed out"));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test25_DeterministicFallback_MalformedJson() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("NOT A JSON STRING {{{");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test26_DeterministicFallback_EmptyResponse() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));

        mockOllamaSuccess("");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }

    @Test
    void test27_SecurityAuthorization_PlayerOrAdminAllowed() {
        // Authenticate with PLAYER role
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(facilityRepository.findByCityIgnoreCase("Metropolis")).thenReturn(List.of(facility1));
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"matchScore\": 88, \"reasons\": [\"Good fit\"]}\n" +
                "  ]\n" +
                "}");

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        assertNotNull(response);
        assertEquals(1, response.getRecommendations().size());
        assertEquals("FAC-1", response.getRecommendations().get(0).getFacilityId());
    }
}
