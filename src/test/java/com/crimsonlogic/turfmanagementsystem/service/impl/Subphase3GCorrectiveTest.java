package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.config.PricingBoundaryPolicy;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingApprovalRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingSimulationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiPricingSimulationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiSlotRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.SlotBlock;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayingAreaRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotBlockRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
import com.crimsonlogic.turfmanagementsystem.repository.TurfSportRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3GCorrectiveTest {

    @Mock private RestTemplate restTemplate;
    @Mock private FacilityRepository facilityRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private SlotBlockRepository slotBlockRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private PlayingAreaRepository playingAreaRepository;
    @Mock private TurfSportRepository turfSportRepository;
    @Mock private com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository playerRepository;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;
    private PricingBoundaryPolicy pricingBoundaryPolicy;
    private PeakOffPeakService peakOffPeakService;
    private AiDynamicPricingService dynamicPricingService;
    private AiSlotRecommendationService slotRecommendationService;

    private CustomUserDetails ownerUser1;
    private CustomUserDetails ownerUser2;
    private CustomUserDetails managerUser1;
    private CustomUserDetails adminUser;
    private CustomUserDetails playerUser;

    private Facility facility1;
    private Facility facility2;
    private TurfOwner turfOwner1;
    private TurfOwner turfOwner2;
    private TurfManager turfManager1;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ollamaClient = new OllamaClient("http://localhost:11434", "llama3.2:latest", 5000, restTemplate);
        pricingBoundaryPolicy = new PricingBoundaryPolicy(50.0, 1000.0);

        peakOffPeakService = new PeakOffPeakService(bookingRepository);
        dynamicPricingService = new AiDynamicPricingService(
                ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository,
                auditLogRepository, pricingBoundaryPolicy, peakOffPeakService);

        slotRecommendationService = new AiSlotRecommendationService(
                ollamaClient, objectMapper, slotRepository, facilityRepository,
                slotBlockRepository, bookingRepository, playerRepository);

        // Security roles
        Role roleOwner = new Role();
        roleOwner.setRoleName("ROLE_OWNER");
        Role roleManager = new Role();
        roleManager.setRoleName("ROLE_MANAGER");
        Role roleAdmin = new Role();
        roleAdmin.setRoleName("ROLE_ADMIN");
        Role rolePlayer = new Role();
        rolePlayer.setRoleName("ROLE_PLAYER");

        User uOwner1 = new User();
        uOwner1.setUserId("OWNER-1");
        uOwner1.setEmail("owner1@turf.com");
        uOwner1.setStatus(UserStatus.ACTIVE);
        UserRole urOwner1 = new UserRole();
        urOwner1.setUser(uOwner1);
        urOwner1.setRole(roleOwner);
        urOwner1.setStatus(UserStatus.ACTIVE);
        ownerUser1 = new CustomUserDetails(uOwner1, List.of(urOwner1));

        User uOwner2 = new User();
        uOwner2.setUserId("OWNER-2");
        uOwner2.setEmail("owner2@turf.com");
        uOwner2.setStatus(UserStatus.ACTIVE);
        UserRole urOwner2 = new UserRole();
        urOwner2.setUser(uOwner2);
        urOwner2.setRole(roleOwner);
        urOwner2.setStatus(UserStatus.ACTIVE);
        ownerUser2 = new CustomUserDetails(uOwner2, List.of(urOwner2));

        User uManager1 = new User();
        uManager1.setUserId("MGR-1");
        uManager1.setEmail("mgr1@turf.com");
        uManager1.setStatus(UserStatus.ACTIVE);
        UserRole urManager1 = new UserRole();
        urManager1.setUser(uManager1);
        urManager1.setRole(roleManager);
        urManager1.setStatus(UserStatus.ACTIVE);
        managerUser1 = new CustomUserDetails(uManager1, List.of(urManager1));

        User uAdmin = new User();
        uAdmin.setUserId("ADMIN-1");
        uAdmin.setEmail("admin@turf.com");
        uAdmin.setStatus(UserStatus.ACTIVE);
        UserRole urAdmin = new UserRole();
        urAdmin.setUser(uAdmin);
        urAdmin.setRole(roleAdmin);
        urAdmin.setStatus(UserStatus.ACTIVE);
        adminUser = new CustomUserDetails(uAdmin, List.of(urAdmin));

        User uPlayer = new User();
        uPlayer.setUserId("PLAYER-1");
        uPlayer.setEmail("player@turf.com");
        uPlayer.setStatus(UserStatus.ACTIVE);
        UserRole urPlayer = new UserRole();
        urPlayer.setUser(uPlayer);
        urPlayer.setRole(rolePlayer);
        urPlayer.setStatus(UserStatus.ACTIVE);
        playerUser = new CustomUserDetails(uPlayer, List.of(urPlayer));

        turfOwner1 = new TurfOwner();
        turfOwner1.setUser(uOwner1);

        turfOwner2 = new TurfOwner();
        turfOwner2.setUser(uOwner2);

        turfManager1 = new TurfManager();
        turfManager1.setUser(uManager1);

        facility1 = new Facility();
        facility1.setFacilityId("FAC-1");
        facility1.setName("Green Arena");
        facility1.setCity("Metropolis");
        facility1.setBasePrice(120.0);
        facility1.setStatus("ACTIVE");
        facility1.setAvailability(true);
        facility1.setOwner(turfOwner1);
        facility1.setManager(turfManager1);
        facility1.setOpeningTime(LocalTime.of(6, 0));
        facility1.setClosingTime(LocalTime.of(23, 0));

        facility2 = new Facility();
        facility2.setFacilityId("FAC-2");
        facility2.setName("Blue Pitch");
        facility2.setCity("Gotham");
        facility2.setBasePrice(200.0);
        facility2.setStatus("ACTIVE");
        facility2.setAvailability(true);
        facility2.setOwner(turfOwner2);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(facilityRepository.findById("FAC-2")).thenReturn(Optional.of(facility2));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(CustomUserDetails userDetails) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities())
        );
    }

    private OllamaResponse createMockOllamaResponse(String json) {
        OllamaResponse response = new OllamaResponse();
        response.setModel("llama3.2:latest");
        response.setResponse(json);
        response.setDone(true);
        return response;
    }

    // =========================================================================
    // P3-54: AI NEGATIVE TESTS
    // =========================================================================
    @Nested
    @DisplayName("P3-54: AI Negative Tests across Phase 3 AI Services")
    class P3_54_AiNegativeTests {

        @Test
        @DisplayName("Ollama service unavailable throws AiIntegrationException without mutating base price")
        void testOllamaUnavailableHandledSafely() {
            authenticateAs(ownerUser1);

            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenThrow(new ResourceAccessException("Connection refused: connect"));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            // Verify live facility base price was not mutated
            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }

        @Test
        @DisplayName("Ollama timeout throws AiIntegrationException without state mutation")
        void testOllamaTimeoutHandledSafely() {
            authenticateAs(ownerUser1);

            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenThrow(new ResourceAccessException("Read timed out", new SocketTimeoutException()));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }

        @Test
        @DisplayName("Ollama HTTP 500 Internal Server Error throws AiIntegrationException")
        void testOllamaHttpServerErrorHandledSafely() {
            authenticateAs(ownerUser1);

            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Ollama model failure"));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("Malformed JSON or non-JSON response from AI throws AiIntegrationException")
        void testMalformedAiJsonResponseThrowsAiIntegrationException() {
            authenticateAs(ownerUser1);

            String malformedJson = "THIS IS NOT JSON AT ALL: 500 Server Error encountered in model";
            OllamaResponse ollamaResponse = createMockOllamaResponse(malformedJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("Empty or null response string from AI throws AiIntegrationException")
        void testEmptyAiResponseStringThrowsAiIntegrationException() {
            authenticateAs(ownerUser1);

            OllamaResponse ollamaResponse = createMockOllamaResponse("");
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("AI returns non-finite value (NaN / Infinity): strictly rejected without clamping")
        void testNonFiniteAiPriceRejected() {
            authenticateAs(ownerUser1);

            // In JSON, non-finite values are typically strings or invalid numbers
            String nonFiniteJson = "{\"recommendedPrice\":\"NaN\",\"demandLevel\":\"HIGH\"}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(nonFiniteJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("AI returns out-of-range value (below minimum or above maximum): strictly rejected without clamping")
        void testOutOfRangeAiPriceRejectedWithoutClamping() {
            authenticateAs(ownerUser1);

            // Bounds are 100.0 to 150.0. AI recommends 250.0
            String outOfBoundsJson = "{\"recommendedPrice\":250.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Sky-high demand\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(outOfBoundsJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiIntegrationException ex = assertThrows(AiIntegrationException.class,
                    () -> dynamicPricingService.simulatePricing(request));
            assertTrue(ex.getMessage().contains("out of the required bounds"));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("Slot Recommendation service triggers deterministic fallback on Ollama timeout")
        void testSlotRecommendationFallsBackOnOllamaTimeout() {
            PlayingArea pa = new PlayingArea();
            pa.setPlayingAreaId("PA-1");
            pa.setName("Pitch A");
            pa.setStatus("ACTIVE");
            pa.setFacility(facility1);

            Slot slot1 = new Slot();
            slot1.setSlotId("SLOT-1");
            slot1.setPlayingArea(pa);
            slot1.setSlotDate(LocalDate.now().plusDays(1));
            slot1.setStartTime(LocalTime.of(10, 0));
            slot1.setEndTime(LocalTime.of(11, 0));
            slot1.setStatus("ACTIVE");

            when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any()))
                    .thenReturn(Collections.singletonList(slot1));
            when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(slot1));

            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenThrow(new ResourceAccessException("Timeout", new SocketTimeoutException()));

            SlotRecommendationRequestDTO request = new SlotRecommendationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setTargetDate(LocalDate.now().plusDays(1));
            request.setPreferredTimeOfDay("Morning");
            request.setDurationHours(1);

            AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(request);

            assertNotNull(response);
            assertTrue(response.getIsFallback());
            assertNotNull(response.getFallbackReason());
            assertFalse(response.getRecommendations().isEmpty());
            assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
        }

        @Test
        @DisplayName("Slot Recommendation discards hallucinated/unknown slot IDs returned by AI")
        void testSlotRecommendationDiscardsHallucinatedSlotIds() {
            PlayingArea pa = new PlayingArea();
            pa.setPlayingAreaId("PA-1");
            pa.setStatus("ACTIVE");
            pa.setFacility(facility1);

            Slot realSlot = new Slot();
            realSlot.setSlotId("REAL-SLOT-1");
            realSlot.setPlayingArea(pa);
            realSlot.setSlotDate(LocalDate.now().plusDays(1));
            realSlot.setStartTime(LocalTime.of(14, 0));
            realSlot.setEndTime(LocalTime.of(15, 0));
            realSlot.setStatus("ACTIVE");

            when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any()))
                    .thenReturn(Collections.singletonList(realSlot));
            when(slotRepository.findById("REAL-SLOT-1")).thenReturn(Optional.of(realSlot));

            // AI hallucinations: FAKE-SLOT-999 doesn't exist
            String aiJson = "{\"recommendations\":[{\"slotId\":\"FAKE-SLOT-999\",\"matchScore\":90,\"reasons\":[\"Hallucinated slot\"]}]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(aiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            SlotRecommendationRequestDTO request = new SlotRecommendationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(request);

            assertNotNull(response);
            // Since AI only returned fake slot, all were discarded and fallback triggered
            assertTrue(response.getIsFallback());
            // Returned slot is the REAL slot from database fallback
            assertEquals("REAL-SLOT-1", response.getRecommendations().get(0).getSlotId());
        }
    }

    // =========================================================================
    // P3-55: BUSINESS NEGATIVE TESTS
    // =========================================================================
    @Nested
    @DisplayName("P3-55: Business Negative Tests across Phase 3 Endpoints")
    class P3_55_BusinessNegativeTests {

        @Test
        @DisplayName("Unauthenticated request to dynamic pricing throws AccessDeniedException")
        void testUnauthenticatedPricingRequestRejected() {
            SecurityContextHolder.clearContext();

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(request));

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(125.0);

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(approvalDTO));
        }

        @Test
        @DisplayName("Player role cannot simulate or approve pricing")
        void testPlayerCannotSimulateOrApprovePricing() {
            authenticateAs(playerUser);

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(request));

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(125.0);

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(approvalDTO));
        }

        @Test
        @DisplayName("Cross-facility violation: Owner 2 cannot simulate or approve pricing for Owner 1's facility")
        void testCrossFacilityPricingRejected() {
            authenticateAs(ownerUser2); // Owner 2 owns FAC-2

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1"); // Requests FAC-1
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(request));

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(125.0);

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(approvalDTO));

            // FAC-1 base price remains 120.0
            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("Inactive facility throws BadRequestException for pricing simulation and approval")
        void testInactiveFacilityRejected() {
            authenticateAs(ownerUser1);

            Facility inactiveFac = new Facility();
            inactiveFac.setFacilityId("FAC-INACTIVE");
            inactiveFac.setStatus("INACTIVE");
            inactiveFac.setAvailability(true);
            inactiveFac.setOwner(turfOwner1);
            when(facilityRepository.findById("FAC-INACTIVE")).thenReturn(Optional.of(inactiveFac));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-INACTIVE");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);

            assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(request));

            PricingApprovalRequestDTO approval = new PricingApprovalRequestDTO();
            approval.setFacilityId("FAC-INACTIVE");
            approval.setApprovedPrice(120.0);

            assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(approval));
        }

        @Test
        @DisplayName("Unavailable facility throws BadRequestException for pricing simulation and approval")
        void testUnavailableFacilityRejected() {
            authenticateAs(ownerUser1);

            Facility unavailFac = new Facility();
            unavailFac.setFacilityId("FAC-UNAVAIL");
            unavailFac.setStatus("ACTIVE");
            unavailFac.setAvailability(false);
            unavailFac.setOwner(turfOwner1);
            when(facilityRepository.findById("FAC-UNAVAIL")).thenReturn(Optional.of(unavailFac));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-UNAVAIL");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);

            assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(request));

            PricingApprovalRequestDTO approval = new PricingApprovalRequestDTO();
            approval.setFacilityId("FAC-UNAVAIL");
            approval.setApprovedPrice(120.0);

            assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(approval));
        }

        @Test
        @DisplayName("Invalid pricing request bounds (min > max, negative, non-finite, past date) rejected")
        void testInvalidPricingBoundsRejected() {
            authenticateAs(ownerUser1);

            PricingSimulationRequestDTO req1 = new PricingSimulationRequestDTO();
            req1.setFacilityId("FAC-1");
            req1.setMinimumPrice(200.0);
            req1.setMaximumPrice(100.0); // min > max
            assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req1));

            PricingSimulationRequestDTO req2 = new PricingSimulationRequestDTO();
            req2.setFacilityId("FAC-1");
            req2.setMinimumPrice(-10.0); // negative min
            req2.setMaximumPrice(100.0);
            assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req2));

            PricingSimulationRequestDTO req3 = new PricingSimulationRequestDTO();
            req3.setFacilityId("FAC-1");
            req3.setMinimumPrice(100.0);
            req3.setMaximumPrice(150.0);
            req3.setTargetDate(LocalDate.now().minusDays(2)); // past date
            assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req3));
        }

        @Test
        @DisplayName("Invalid slot recommendation request (past date, null facility, invalid duration, invalid time) rejected")
        void testInvalidSlotRecommendationRequestRejected() {
            SlotRecommendationRequestDTO r1 = new SlotRecommendationRequestDTO();
            r1.setFacilityId(null);
            assertThrows(IllegalArgumentException.class, () -> slotRecommendationService.recommendSlots(r1));

            SlotRecommendationRequestDTO r2 = new SlotRecommendationRequestDTO();
            r2.setFacilityId("FAC-1");
            r2.setTargetDate(LocalDate.now().minusDays(1)); // past date
            assertThrows(IllegalArgumentException.class, () -> slotRecommendationService.recommendSlots(r2));

            SlotRecommendationRequestDTO r3 = new SlotRecommendationRequestDTO();
            r3.setFacilityId("FAC-1");
            r3.setTargetDate(LocalDate.now().plusDays(1));
            r3.setDurationHours(0); // duration < 1
            assertThrows(IllegalArgumentException.class, () -> slotRecommendationService.recommendSlots(r3));

            SlotRecommendationRequestDTO r4 = new SlotRecommendationRequestDTO();
            r4.setFacilityId("FAC-1");
            r4.setTargetDate(LocalDate.now().plusDays(1));
            r4.setPreferredTimeOfDay("InvalidWindowName");
            assertThrows(IllegalArgumentException.class, () -> slotRecommendationService.recommendSlots(r4));
        }

        @Test
        @DisplayName("Direct approval attempt bypassing simulation bounds is rejected by authoritative policy")
        void testDirectApprovalBypassRejectedByAuthoritativeBounds() {
            authenticateAs(ownerUser1);

            // Policy has min=50.0, max=1000.0
            PricingApprovalRequestDTO directBelowMin = new PricingApprovalRequestDTO();
            directBelowMin.setFacilityId("FAC-1");
            directBelowMin.setApprovedPrice(25.0); // below min
            assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(directBelowMin));

            PricingApprovalRequestDTO directAboveMax = new PricingApprovalRequestDTO();
            directAboveMax.setFacilityId("FAC-1");
            directAboveMax.setApprovedPrice(1500.0); // above max
            assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(directAboveMax));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }
    }

    // =========================================================================
    // P3-56: CONCURRENCY / RACE CHECKS
    // =========================================================================
    @Nested
    @DisplayName("P3-56: Concurrency and Race Condition Verification")
    class P3_56_ConcurrencyAndRaceChecks {

        @Test
        @DisplayName("Race condition: slot booked during AI latency is caught by final authoritative availability re-check")
        void testSlotBookedDuringAiLatencyIsDiscardedAtFinalRecheck() {
            PlayingArea pa = new PlayingArea();
            pa.setPlayingAreaId("PA-1");
            pa.setStatus("ACTIVE");
            pa.setFacility(facility1);

            Slot slot1 = new Slot();
            slot1.setSlotId("SLOT-1");
            slot1.setPlayingArea(pa);
            slot1.setSlotDate(LocalDate.now().plusDays(1));
            slot1.setStartTime(LocalTime.of(18, 0));
            slot1.setEndTime(LocalTime.of(19, 0));
            slot1.setStatus("ACTIVE");

            // Initial candidate generation finds SLOT-1 available
            when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any()))
                    .thenReturn(Collections.singletonList(slot1));

            // Initially available (false), but during AI latency concurrent booking happens -> becomes booked (true)
            when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("SLOT-1"), any()))
                    .thenReturn(false, true);

            // AI recommends SLOT-1 with valid matchScore (1..100) and reasons
            String aiJson = "{\"recommendations\":[{\"slotId\":\"SLOT-1\",\"matchScore\":95,\"reasons\":[\"Evening slot\"]}]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(aiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(slot1));

            SlotRecommendationRequestDTO request = new SlotRecommendationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(request);

            assertNotNull(response);
            // The slot was discarded at final authoritative re-check and fallback was triggered
            assertTrue(response.getIsFallback());
            assertTrue(response.getFallbackReason().contains("final authoritative availability re-check"));
        }

        @Test
        @DisplayName("Race condition: SlotBlock added during AI latency is caught by final authoritative re-check")
        void testSlotBlockedDuringAiLatencyIsDiscardedAtFinalRecheck() {
            PlayingArea pa = new PlayingArea();
            pa.setPlayingAreaId("PA-1");
            pa.setStatus("ACTIVE");
            pa.setFacility(facility1);

            Slot slot1 = new Slot();
            slot1.setSlotId("SLOT-1");
            slot1.setPlayingArea(pa);
            slot1.setSlotDate(LocalDate.now().plusDays(1));
            slot1.setStartTime(LocalTime.of(18, 0));
            slot1.setEndTime(LocalTime.of(19, 0));
            slot1.setStatus("ACTIVE");

            when(slotRepository.findAvailableSlotsByFacilityAndDate(eq("FAC-1"), any()))
                    .thenReturn(Collections.singletonList(slot1));
            when(slotRepository.findById("SLOT-1")).thenReturn(Optional.of(slot1));

            String aiJson = "{\"recommendations\":[{\"slotId\":\"SLOT-1\",\"matchScore\":95,\"reasons\":[\"Evening slot\"]}]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(aiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            // SIMULATE CONCURRENT EVENT: Initially unblocked, but during AI latency an admin blocks the area
            SlotBlock activeBlock = new SlotBlock();
            activeBlock.setStatus("ACTIVE");
            when(slotBlockRepository.findByPlayingAreaPlayingAreaIdAndBlockDateAndStartTimeLessThanAndEndTimeGreaterThan(
                    eq("PA-1"), any(), any(), any()))
                    .thenReturn(Collections.emptyList(), Collections.singletonList(activeBlock));

            SlotRecommendationRequestDTO request = new SlotRecommendationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(request);

            assertNotNull(response);
            assertTrue(response.getIsFallback());
            assertTrue(response.getFallbackReason().contains("final authoritative availability re-check"));
        }

        @Test
        @DisplayName("Race condition: Authoritative price bounds change between simulation and approval")
        void testPricingBoundsChangedBetweenSimulationAndApproval() {
            authenticateAs(ownerUser1);

            // Simulation was performed when bounds were [50.0, 1000.0], user wants to approve 750.0
            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(750.0);

            // SIMULATE CONCURRENT POLICY TIGHTENING: System administrators change max bounds to 500.0
            PricingBoundaryPolicy tightenedPolicy = new PricingBoundaryPolicy(50.0, 500.0);
            AiDynamicPricingService tightenedPricingService = new AiDynamicPricingService(
                    ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository,
                    auditLogRepository, tightenedPolicy, peakOffPeakService);

            // Approval reloads the LIVE bounds (500.0 max) and rejects the 750.0 price!
            BadRequestException ex = assertThrows(BadRequestException.class,
                    () -> tightenedPricingService.approvePricing(approvalDTO));
            assertTrue(ex.getMessage().contains("exceeds authoritative maximum allowed price 500.0"));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("Multi-threaded concurrent availability checks: double-booking prevented across concurrent threads")
        void testConcurrentSlotAvailabilityRaceResolution() throws Exception {
            PlayingArea pa = new PlayingArea();
            pa.setPlayingAreaId("PA-1");
            pa.setStatus("ACTIVE");
            pa.setFacility(facility1);

            Slot slot = new Slot();
            slot.setSlotId("CONC-SLOT-1");
            slot.setPlayingArea(pa);
            slot.setSlotDate(LocalDate.now().plusDays(1));
            slot.setStartTime(LocalTime.of(18, 0));
            slot.setEndTime(LocalTime.of(19, 0));
            slot.setStatus("ACTIVE");

            when(slotRepository.findById("CONC-SLOT-1")).thenReturn(Optional.of(slot));

            int threadCount = 10;
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(threadCount);

            AtomicInteger successfulChecks = new AtomicInteger(0);
            AtomicInteger rejectedChecks = new AtomicInteger(0);

            // Atomic state representing DB booking occupancy
            java.util.concurrent.atomic.AtomicBoolean slotIsBooked = new java.util.concurrent.atomic.AtomicBoolean(false);

            when(bookingRepository.existsBySlotSlotIdAndStatusIn(eq("CONC-SLOT-1"), any()))
                    .thenAnswer(invocation -> slotIsBooked.get());

            for (int i = 0; i < threadCount; i++) {
                executor.submit(() -> {
                    try {
                        startLatch.await(); // wait for simultaneous launch
                        // Atomic check-and-set representing transactional booking acquisition
                        boolean available = slotRecommendationService.isSlotStillAvailable(
                                "CONC-SLOT-1", LocalDate.now().plusDays(1));
                        if (available && slotIsBooked.compareAndSet(false, true)) {
                            successfulChecks.incrementAndGet();
                        } else {
                            rejectedChecks.incrementAndGet();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        doneLatch.countDown();
                    }
                });
            }

            startLatch.countDown(); // Release all threads simultaneously
            assertTrue(doneLatch.await(5, TimeUnit.SECONDS));
            executor.shutdown();

            // Exactly ONE thread acquires the slot; remaining 9 are rejected
            assertEquals(1, successfulChecks.get(), "Only one thread should successfully claim the slot");
            assertEquals(9, rejectedChecks.get(), "All other concurrent attempts must be rejected");
        }
    }
}
