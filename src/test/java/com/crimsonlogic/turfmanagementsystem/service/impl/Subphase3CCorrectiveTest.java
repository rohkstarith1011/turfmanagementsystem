package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaRequest;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.controller.AiRecommendationController;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiSlotRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.RecommendedSlotDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.Sport;
import com.crimsonlogic.turfmanagementsystem.entity.TurfSport;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3CCorrectiveTest {

    @Mock private SlotRepository slotRepository;
    @Mock private FacilityRepository facilityRepository;
    @Mock private SlotBlockRepository slotBlockRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private RestTemplate restTemplate;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;
    private AiSlotRecommendationService slotRecommendationService;

    private Facility facility1;
    private PlayingArea playingArea1;
    private Slot slot1;
    private Slot slot2;
    private Sport sport1;
    private TurfSport turfSport1;
    private CustomUserDetails playerUserDetails;
    private Player player1;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ollamaClient = new OllamaClient("http://localhost:11434", "llama3.2:latest", 5000, restTemplate);

        slotRecommendationService = new AiSlotRecommendationService(
                ollamaClient, objectMapper, slotRepository, facilityRepository,
                slotBlockRepository, bookingRepository, playerRepository);

        // Facility setup
        facility1 = new Facility();
        facility1.setFacilityId("FAC-1");
        facility1.setName("Downtown Arena");
        facility1.setCity("Metropolis");
        facility1.setStatus("ACTIVE");
        facility1.setAvailability(true);
        facility1.setBasePrice(120.0);
        facility1.setRating(4.8);

        // Sport setup
        sport1 = new Sport();
        sport1.setSportId("SPORT-1");
        sport1.setName("Football");

        turfSport1 = new TurfSport("TS-1", facility1, sport1, "ACTIVE");

        // Playing area setup
        playingArea1 = new PlayingArea();
        playingArea1.setPlayingAreaId("PLA-1");
        playingArea1.setName("Pitch Alpha");
        playingArea1.setFacility(facility1);
        playingArea1.setTurfSport(turfSport1);
        playingArea1.setStatus("ACTIVE");

        // Slot 1 setup (18:00 - 19:00, tomorrow)
        slot1 = new Slot();
        slot1.setSlotId("SLOT-1");
        slot1.setPlayingArea(playingArea1);
        slot1.setSlotDate(LocalDate.now().plusDays(1));
        slot1.setStartTime(LocalTime.of(18, 0));
        slot1.setEndTime(LocalTime.of(19, 0));
        slot1.setStatus("ACTIVE");

        // Slot 2 setup (19:00 - 20:00, tomorrow)
        slot2 = new Slot();
        slot2.setSlotId("SLOT-2");
        slot2.setPlayingArea(playingArea1);
        slot2.setSlotDate(LocalDate.now().plusDays(1));
        slot2.setStartTime(LocalTime.of(19, 0));
        slot2.setEndTime(LocalTime.of(20, 0));
        slot2.setStatus("ACTIVE");

        // Default stubs
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(slot1));
        when(slotRepository.findById("SLOT-2")).thenReturn(Optional.of(slot2));
        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                anyString(), any(LocalDate.class), any(LocalTime.class), any(LocalTime.class)))
                .thenReturn(new ArrayList<>());
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(anyString(), anyList())).thenReturn(false);

        // Player & Security context setup
        Role rolePlayer = new Role();
        rolePlayer.setRoleName("ROLE_PLAYER");

        User user = new User();
        user.setUserId("USR-PLAYER-1");
        user.setEmail("player1@test.com");
        user.setPassword("secretHash");
        user.setStatus(UserStatus.ACTIVE);

        com.crimsonlogic.turfmanagementsystem.entity.UserRole urPlayer = new com.crimsonlogic.turfmanagementsystem.entity.UserRole();
        urPlayer.setUser(user);
        urPlayer.setRole(rolePlayer);

        playerUserDetails = new CustomUserDetails(user, List.of(urPlayer));

        player1 = new Player();
        player1.setPlayerId("PLY-1");
        player1.setUser(user);
        player1.setPreferredSports("Football");
        player1.setSkillLevel("Intermediate");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockOllamaSuccess(String jsonResponse) {
        OllamaResponse mockResponse = new OllamaResponse();
        mockResponse.setResponse(jsonResponse);
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockResponse, HttpStatus.OK));
    }

    // ==========================================
    // P3-21: SLOT RECOMMENDATION INPUT VALIDATION
    // ==========================================

    @Test
    void test01_ValidSlotRecommendation_HappyPath() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", LocalDate.now().plusDays(1)))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 95, \"reasons\": [\"Matches evening preference\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));
        req.setPreferredTimeOfDay("Evening");
        req.setDurationHours(1);

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertNull(response.getFallbackReason());
        assertEquals(1, response.getRecommendations().size());

        RecommendedSlotDTO rec = response.getRecommendations().get(0);
        assertEquals("SLOT-1", rec.getSlotId());
        assertEquals(95, rec.getMatchScore());
        assertEquals("Pitch Alpha", rec.getPlayingAreaName());
        assertEquals("18:00", rec.getStartTime());
        assertEquals("19:00", rec.getEndTime());
        assertEquals("FAC-1", rec.getFacilityId());
        assertEquals("Downtown Arena", rec.getFacilityName());
        assertEquals(120.0, rec.getBasePrice());
    }

    @Test
    void test02_InvalidRequest_MissingFacilityId_Rejected() {
        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("   ");
        req.setTargetDate(LocalDate.now().plusDays(1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("Facility ID is required"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test03_InvalidRequest_NonexistentFacility_ThrowsNotFound() {
        when(facilityRepository.findById("FAC-NONEXISTENT")).thenReturn(Optional.empty());

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-NONEXISTENT");
        req.setTargetDate(LocalDate.now().plusDays(1));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("Facility not found"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test04_InvalidRequest_InactiveFacility_ThrowsBadRequest() {
        facility1.setStatus("INACTIVE");
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("inactive or unavailable"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test05_InvalidRequest_PastTargetDate_Rejected() {
        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().minusDays(1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("cannot be in the past"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test06_InvalidRequest_InvalidDuration_Rejected() {
        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));
        req.setDurationHours(0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("Duration hours must be at least 1"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test07_InvalidRequest_InvalidPreferredTime_RejectedBeforeOllama() {
        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));
        req.setPreferredTimeOfDay("asdf");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> slotRecommendationService.recommendSlots(req));
        assertTrue(ex.getMessage().contains("Invalid preferred time"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test08_ValidRequest_SupportedPreferredTimesAndHHmm_Accepted() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", LocalDate.now().plusDays(1)))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 90, \"reasons\": [\"Good fit\"]}\n" +
                "  ]\n" +
                "}");

        List<String> validTimeValues = List.of("Morning", "Afternoon", "Evening", "Night", "Any", "18:00", "09:30", "9:00");
        for (String validTime : validTimeValues) {
            SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
            req.setFacilityId("FAC-1");
            req.setTargetDate(LocalDate.now().plusDays(1));
            req.setPreferredTimeOfDay(validTime);

            assertDoesNotThrow(() -> slotRecommendationService.recommendSlots(req),
                    "Expected valid time '" + validTime + "' to be accepted without validation exception");
        }
    }

    // ==========================================
    // P3-22 & P3-23: DETERMINISTIC CANDIDATES & REAL OCCUPANCY
    // ==========================================

    @Test
    void test09_DeterministicCandidateRetrieval_FacilityAndDateEnforced() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", tomorrow))
                .thenReturn(List.of(slot1, slot2));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 92, \"reasons\": [\"Great\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(tomorrow);

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        verify(slotRepository).findAvailableSlotsByFacilityAndDate("FAC-1", tomorrow);
        assertNotNull(response);
    }

    @Test
    void test10_CandidateFiltering_InactivePlayingAreaExcluded() {
        playingArea1.setStatus("INACTIVE");
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", LocalDate.now().plusDays(1)))
                .thenReturn(List.of(slot1));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test11_RealAvailability_InactiveOrUnavailableSlotStatusExcluded() {
        slot1.setStatus("MAINTENANCE");
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", LocalDate.now().plusDays(1)))
                .thenReturn(List.of(slot1));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test12_RealAvailability_ActiveSlotBlock_Excluded() {
        SlotBlock block = new SlotBlock();
        block.setStatus("ACTIVE");
        block.setBlockDate(slot1.getSlotDate());
        block.setStartTime(LocalTime.of(17, 30));
        block.setEndTime(LocalTime.of(19, 30));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PLA-1"), eq(slot1.getSlotDate()), eq(slot1.getEndTime()), eq(slot1.getStartTime())))
                .thenReturn(List.of(block));

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test13_RealAvailability_InactiveSlotBlock_DoesNotExclude() {
        SlotBlock block = new SlotBlock();
        block.setStatus("INACTIVE"); // Inactive block does not occupy slot
        block.setBlockDate(slot1.getSlotDate());
        block.setStartTime(LocalTime.of(17, 30));
        block.setEndTime(LocalTime.of(19, 30));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PLA-1"), eq(slot1.getSlotDate()), eq(slot1.getEndTime()), eq(slot1.getStartTime())))
                .thenReturn(List.of(block));

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 88, \"reasons\": [\"Slot available\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test14_RealAvailability_ActiveBookingOverlap_Excluded() {
        // Slot has an active CONFIRMED booking
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("SLOT-1"),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED))))
                .thenReturn(true);

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void test15_RealAvailability_CompletedCancelledNoShowBooking_DoesNotExclude() {
        // Terminal bookings (COMPLETED, CANCELLED, NO_SHOW) do NOT occupy slot
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("SLOT-1"),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED))))
                .thenReturn(false);

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 90, \"reasons\": [\"Free and bookable\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test16_RealAvailability_DurationAndPreferredTimeCompatibility() {
        // slot1 is 18:00 - 19:00 (1 hour, evening)
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        // 1. Requesting duration 2 hours when slot is only 1 hour -> excluded
        SlotRecommendationRequestDTO reqDuration = new SlotRecommendationRequestDTO();
        reqDuration.setFacilityId("FAC-1");
        reqDuration.setTargetDate(slot1.getSlotDate());
        reqDuration.setDurationHours(2);

        AiSlotRecommendationResponseDTO respDuration = slotRecommendationService.recommendSlots(reqDuration);
        assertTrue(respDuration.getRecommendations().isEmpty());

        // 2. Requesting Morning time when slot is in the evening -> excluded
        SlotRecommendationRequestDTO reqTime = new SlotRecommendationRequestDTO();
        reqTime.setFacilityId("FAC-1");
        reqTime.setTargetDate(slot1.getSlotDate());
        reqTime.setPreferredTimeOfDay("Morning");

        AiSlotRecommendationResponseDTO respTime = slotRecommendationService.recommendSlots(reqTime);
        assertTrue(respTime.getRecommendations().isEmpty());
    }

    // ==========================================
    // P3-24: SLOT CONTEXT ENRICHMENT & DATA MINIMIZATION
    // ==========================================

    @Test
    void test17_PromptContext_EnrichedFieldsPresent() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(playerRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(Optional.of(player1));
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 94, \"reasons\": [\"Perfect evening football slot\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        slotRecommendationService.recommendSlots(req);

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertTrue(prompt.contains("Downtown Arena"));
        assertTrue(prompt.contains("SLOT-1"));
        assertTrue(prompt.contains("Pitch Alpha"));
        assertTrue(prompt.contains("Football"));
        assertTrue(prompt.contains("18:00"));
        assertTrue(prompt.contains("19:00"));
        assertTrue(prompt.contains("durationMinutes"));
        assertTrue(prompt.contains("basePrice"));
        assertTrue(prompt.contains("Intermediate"));
    }

    @Test
    void test18_PromptDataMinimization_NoSecretsOrPii() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(playerUserDetails, null, playerUserDetails.getAuthorities()));

        when(playerRepository.findByUserUserId("USR-PLAYER-1")).thenReturn(Optional.of(player1));
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 90, \"reasons\": [\"Great slot\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        slotRecommendationService.recommendSlots(req);

        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertFalse(prompt.contains("secretHash"));
        assertFalse(prompt.contains("player1@test.com"));
        assertFalse(prompt.contains("Bearer"));
        assertFalse(prompt.contains("password"));
        assertFalse(prompt.contains("USR-PLAYER-1"));
    }

    // ==========================================
    // P3-25 & P3-26: AI RANKING, CASE A/B VALIDATION, TRUST BOUNDARY
    // ==========================================

    @Test
    void test19_ValidAiRanking_SortedByMatchScore() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1, slot2));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-2\", \"matchScore\": 98, \"reasons\": [\"Top prime time\"]},\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 85, \"reasons\": [\"Good alternate\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertEquals(2, response.getRecommendations().size());
        assertEquals("SLOT-2", response.getRecommendations().get(0).getSlotId());
        assertEquals(98, response.getRecommendations().get(0).getMatchScore());
        assertEquals("SLOT-1", response.getRecommendations().get(1).getSlotId());
        assertEquals(85, response.getRecommendations().get(1).getMatchScore());
    }

    @Test
    void test20_CaseA_SingleInvalidItemDiscarded_RemainingValidKept() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1, slot2));

        // AI returns 1 valid item (SLOT-1) and 1 item with invalid score (>100) or fake ID
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 90, \"reasons\": [\"Good slot\"]},\n" +
                "    {\"slotId\": \"SLOT-2\", \"matchScore\": 150, \"reasons\": [\"Out of bounds score\"]},\n" +
                "    {\"slotId\": \"SLOT-FAKE\", \"matchScore\": 95, \"reasons\": [\"Hallucinated slot ID\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        // Case A: Only SLOT-1 survives, invalid score not clamped, hallucinated ID discarded
        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test21_CaseB_AllHallucinatedIds_TriggersFallback() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-FAKE-1\", \"matchScore\": 95, \"reasons\": [\"Fake\"]},\n" +
                "    {\"slotId\": \"SLOT-FAKE-2\", \"matchScore\": 90, \"reasons\": [\"Fake\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        // Case B: Zero valid items remain -> triggers deterministic fallback
        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertNotNull(response.getFallbackReason());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test22_CaseB_OutOfRangeScore_NoClamping_TriggersFallback() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        // Score 120 is out of bounds (1..100); must not be clamped to 100
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 120, \"reasons\": [\"Super match\"]}\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertNull(response.getRecommendations().get(0).getMatchScore(), "Fallback items have null matchScore");
    }

    @Test
    void test23_TrustBoundary_AuthoritativeDbFieldsOverrideAiClaims() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        // AI attempts to claim false playing area, start time, end time, and price
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\n" +
                "      \"slotId\": \"SLOT-1\",\n" +
                "      \"matchScore\": 90,\n" +
                "      \"reasons\": [\"Great slot\"],\n" +
                "      \"playingAreaName\": \"Hacked Area\",\n" +
                "      \"startTime\": \"02:00\",\n" +
                "      \"endTime\": \"03:00\",\n" +
                "      \"basePrice\": 5.0\n" +
                "    }\n" +
                "  ]\n" +
                "}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        RecommendedSlotDTO rec = response.getRecommendations().get(0);
        assertEquals("Pitch Alpha", rec.getPlayingAreaName(), "Authoritative DB playingAreaName must override AI claim");
        assertEquals("18:00", rec.getStartTime(), "Authoritative DB startTime must override AI claim");
        assertEquals("19:00", rec.getEndTime(), "Authoritative DB endTime must override AI claim");
        assertEquals(120.0, rec.getBasePrice(), "Authoritative DB basePrice must override AI claim");
    }

    // ==========================================
    // P3-28: DETERMINISTIC FALLBACK RESILIENCE
    // ==========================================

    @Test
    void test24_DeterministicFallback_OllamaConnectionFailure() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Connection refused: connect"));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getFallbackReason().contains("Connection refused"));
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test25_DeterministicFallback_OllamaTimeout() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Read timed out"));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getFallbackReason().contains("Read timed out"));
        assertEquals(1, response.getRecommendations().size());
    }

    @Test
    void test26_DeterministicFallback_MalformedJson() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("NOT VALID JSON");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
    }

    @Test
    void test27_DeterministicFallback_EmptyResponse() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\"recommendations\": []}");

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
    }

    // ==========================================
    // P3-27: CRITICAL FINAL AUTHORITATIVE AVAILABILITY RE-CHECK
    // ==========================================

    @Test
    void test28_FinalAvailabilityReCheck_SlotBecomesUnavailable_Rejected() {
        // Step 1: Initial candidate query -> SLOT-1 is available
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        // Step 2: AI returns SLOT-1 as top recommendation
        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 96, \"reasons\": [\"Top evening choice\"]}\n" +
                "  ]\n" +
                "}");

        // Step 3: Simulate concurrent booking occupancy occurring while AI was processing
        // First call during candidate retrieval returns false (available); subsequent calls return true (occupied)
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(
                eq("SLOT-1"),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.RESCHEDULED))))
                .thenReturn(false, true, true);

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        // Step 4: Verification — P3-27 fresh final re-check detected SLOT-1 is occupied!
        // SLOT-1 is rejected. Since no other slot was candidate, fallback re-evaluates and returns 0 available slots.
        assertNotNull(response);
        assertTrue(response.getRecommendations().isEmpty(), "Slot that became unavailable must NOT be returned");
        assertTrue(response.getIsFallback());
        assertTrue(response.getFallbackReason().contains("failed final authoritative availability re-check"));
    }

    @Test
    void test28b_FinalAvailabilityReCheck_FreshStateNoLongerSatisfiesDuration_Rejected() {
        // Initial candidate query: 2-hour slot (18:00 - 20:00)
        Slot initialSlot = new Slot();
        initialSlot.setSlotId("SLOT-1");
        initialSlot.setPlayingArea(playingArea1);
        initialSlot.setSlotDate(slot1.getSlotDate());
        initialSlot.setStartTime(LocalTime.of(18, 0));
        initialSlot.setEndTime(LocalTime.of(20, 0)); // 2 hours
        initialSlot.setStatus("ACTIVE");

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(initialSlot));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 95, \"reasons\": [\"Fits 2h request\"]}\n" +
                "  ]\n" +
                "}");

        // Fresh DB lookup returns slot updated to only 1 hour (18:00 - 19:00)
        Slot modifiedSlot = new Slot();
        modifiedSlot.setSlotId("SLOT-1");
        modifiedSlot.setPlayingArea(playingArea1);
        modifiedSlot.setSlotDate(slot1.getSlotDate());
        modifiedSlot.setStartTime(LocalTime.of(18, 0));
        modifiedSlot.setEndTime(LocalTime.of(19, 0)); // Changed to 1 hour
        modifiedSlot.setStatus("ACTIVE");

        when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(modifiedSlot));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());
        req.setDurationHours(2);

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getRecommendations().isEmpty(),
                "Final re-check must reject slot whose fresh duration no longer satisfies requested duration");
    }

    @Test
    void test28c_FinalAvailabilityReCheck_FreshStateNoLongerSatisfiesPreferredTime_Rejected() {
        // Initial candidate query: evening slot (18:00 - 19:00)
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 95, \"reasons\": [\"Fits evening request\"]}\n" +
                "  ]\n" +
                "}");

        // Fresh DB lookup returns slot whose schedule was moved to Morning (08:00 - 09:00)
        Slot morningSlot = new Slot();
        morningSlot.setSlotId("SLOT-1");
        morningSlot.setPlayingArea(playingArea1);
        morningSlot.setSlotDate(slot1.getSlotDate());
        morningSlot.setStartTime(LocalTime.of(8, 0));
        morningSlot.setEndTime(LocalTime.of(9, 0));
        morningSlot.setStatus("ACTIVE");

        when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(morningSlot));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());
        req.setPreferredTimeOfDay("Evening");

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getRecommendations().isEmpty(),
                "Final re-check must reject slot whose fresh timing no longer satisfies requested preferred time");
    }

    @Test
    void test29_FinalAvailabilityReCheck_StillAvailable_Accepted() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 90, \"reasons\": [\"Good fit\"]}\n" +
                "  ]\n" +
                "}");

        // Final check confirms still available
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-1"), anyList())).thenReturn(false);

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
    }

    @Test
    void test30_FinalAvailabilityReCheck_FirstCandidateUnavailable_SecondAccepted() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1, slot2));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 98, \"reasons\": [\"Rank 1\"]},\n" +
                "    {\"slotId\": \"SLOT-2\", \"matchScore\": 92, \"reasons\": [\"Rank 2\"]}\n" +
                "  ]\n" +
                "}");

        // SLOT-1 was available initially, becomes occupied before final check
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-1"), anyList())).thenReturn(false, true, true);
        // SLOT-2 remains free
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-2"), anyList())).thenReturn(false);

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertFalse(response.getIsFallback());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-2", response.getRecommendations().get(0).getSlotId(),
                "SLOT-1 must be discarded and next available candidate SLOT-2 must be accepted");
    }

    @Test
    void test31_FinalAvailabilityReCheck_AllCandidatesUnavailable_TriggersSafeFallback() {
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1, slot2));

        mockOllamaSuccess("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 95, \"reasons\": [\"Prime\"]},\n" +
                "    {\"slotId\": \"SLOT-2\", \"matchScore\": 90, \"reasons\": [\"Alternate\"]}\n" +
                "  ]\n" +
                "}");

        // Both slots were candidates initially, then become occupied before final response
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-1"), anyList())).thenReturn(false, true, true);
        when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-2"), anyList())).thenReturn(false, true, true);

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getRecommendations().isEmpty(), "No unavailable slots may ever be returned");
    }

    @Test
    void test32_DeterministicFallback_NeverReturnsUnavailableSlot() {
        // SLOT-1 was a candidate initially
        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", slot1.getSlotDate()))
                .thenReturn(List.of(slot1));

        // Ollama fails
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Service unreachable"));

        // During fallback re-check, SLOT-1 is found to be blocked
        SlotBlock block = new SlotBlock();
        block.setStatus("ACTIVE");
        block.setBlockDate(slot1.getSlotDate());
        block.setStartTime(LocalTime.of(17, 30));
        block.setEndTime(LocalTime.of(19, 30));

        when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("PLA-1"), eq(slot1.getSlotDate()), eq(slot1.getEndTime()), eq(slot1.getStartTime())))
                .thenReturn(Collections.emptyList(), List.of(block), List.of(block));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(slot1.getSlotDate());

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        assertNotNull(response);
        assertTrue(response.getIsFallback());
        assertTrue(response.getRecommendations().isEmpty(),
                "Deterministic fallback must strictly re-verify slots and NEVER return an unavailable slot");
    }

    // ==========================================
    // SECURITY AUTHORIZATION
    // ==========================================

    @Test
    void test33_SecurityAuthorization_PlayerOrAdminAllowed() throws NoSuchMethodException {
        Method method = AiRecommendationController.class.getMethod("recommendSlots", SlotRecommendationRequestDTO.class);
        PreAuthorize preAuth = method.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuth, "Controller endpoint must have @PreAuthorize");
        assertTrue(preAuth.value().contains("PLAYER"));
        assertTrue(preAuth.value().contains("ADMIN"));
    }
}
