package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.controller.AiRecommendationController;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingApprovalRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingSimulationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiPricingSimulationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.crimsonlogic.turfmanagementsystem.config.PricingBoundaryPolicy;
import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3ECorrectiveTest {

    @Mock private RestTemplate restTemplate;
    @Mock private FacilityRepository facilityRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;
    private PricingBoundaryPolicy pricingBoundaryPolicy;
    private AiDynamicPricingService dynamicPricingService;
    private AiRecommendationController aiController;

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

        dynamicPricingService = new AiDynamicPricingService(
                ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository, auditLogRepository,
                pricingBoundaryPolicy);

        aiController = new AiRecommendationController(
                null, null, null, dynamicPricingService);

        // Security roles
        Role roleOwner = new Role();
        roleOwner.setRoleName("ROLE_OWNER");

        Role roleManager = new Role();
        roleManager.setRoleName("ROLE_MANAGER");

        Role roleAdmin = new Role();
        roleAdmin.setRoleName("ROLE_ADMIN");

        Role rolePlayer = new Role();
        rolePlayer.setRoleName("ROLE_PLAYER");

        // Users
        User uOwner1 = new User();
        uOwner1.setUserId("USR-OWNER-1");
        uOwner1.setEmail("owner1@test.com");
        uOwner1.setStatus(UserStatus.ACTIVE);
        UserRole urOwner1 = new UserRole();
        urOwner1.setUser(uOwner1);
        urOwner1.setRole(roleOwner);
        urOwner1.setStatus(UserStatus.ACTIVE);
        ownerUser1 = new CustomUserDetails(uOwner1, List.of(urOwner1));

        User uOwner2 = new User();
        uOwner2.setUserId("USR-OWNER-2");
        uOwner2.setEmail("owner2@test.com");
        uOwner2.setStatus(UserStatus.ACTIVE);
        UserRole urOwner2 = new UserRole();
        urOwner2.setUser(uOwner2);
        urOwner2.setRole(roleOwner);
        urOwner2.setStatus(UserStatus.ACTIVE);
        ownerUser2 = new CustomUserDetails(uOwner2, List.of(urOwner2));

        User uManager1 = new User();
        uManager1.setUserId("USR-MGR-1");
        uManager1.setEmail("manager1@test.com");
        uManager1.setStatus(UserStatus.ACTIVE);
        UserRole urManager1 = new UserRole();
        urManager1.setUser(uManager1);
        urManager1.setRole(roleManager);
        urManager1.setStatus(UserStatus.ACTIVE);
        managerUser1 = new CustomUserDetails(uManager1, List.of(urManager1));

        User uAdmin = new User();
        uAdmin.setUserId("USR-ADMIN");
        uAdmin.setEmail("admin@test.com");
        uAdmin.setStatus(UserStatus.ACTIVE);
        UserRole urAdmin = new UserRole();
        urAdmin.setUser(uAdmin);
        urAdmin.setRole(roleAdmin);
        urAdmin.setStatus(UserStatus.ACTIVE);
        adminUser = new CustomUserDetails(uAdmin, List.of(urAdmin));

        User uPlayer = new User();
        uPlayer.setUserId("USR-PLAYER-1");
        uPlayer.setEmail("player@test.com");
        uPlayer.setStatus(UserStatus.ACTIVE);
        UserRole urPlayer = new UserRole();
        urPlayer.setUser(uPlayer);
        urPlayer.setRole(rolePlayer);
        urPlayer.setStatus(UserStatus.ACTIVE);
        playerUser = new CustomUserDetails(uPlayer, List.of(urPlayer));

        turfOwner1 = new TurfOwner();
        turfOwner1.setTurfOwnerId("OWN-1");
        turfOwner1.setUser(uOwner1);

        turfOwner2 = new TurfOwner();
        turfOwner2.setTurfOwnerId("OWN-2");
        turfOwner2.setUser(uOwner2);

        turfManager1 = new TurfManager();
        turfManager1.setTurfManagerId("MGR-1");
        turfManager1.setUser(uManager1);

        facility1 = new Facility();
        facility1.setFacilityId("FAC-1");
        facility1.setName("Downtown Turf Arena");
        facility1.setCity("Metropolis");
        facility1.setStatus("ACTIVE");
        facility1.setAvailability(true);
        facility1.setBasePrice(120.0);
        facility1.setRating(4.5);
        facility1.setCapacity(20);
        facility1.setOpeningTime(LocalTime.of(6, 0));
        facility1.setClosingTime(LocalTime.of(23, 0));
        facility1.setOwner(turfOwner1);
        facility1.setManager(turfManager1);

        facility2 = new Facility();
        facility2.setFacilityId("FAC-2");
        facility2.setName("Uptown Sports Complex");
        facility2.setCity("Metropolis");
        facility2.setStatus("ACTIVE");
        facility2.setAvailability(true);
        facility2.setBasePrice(150.0);
        facility2.setRating(4.8);
        facility2.setCapacity(25);
        facility2.setOpeningTime(LocalTime.of(7, 0));
        facility2.setClosingTime(LocalTime.of(22, 0));
        facility2.setOwner(turfOwner2);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setSecurityContext(CustomUserDetails userDetails) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void mockAiResponse(String jsonContent) {
        OllamaResponse mockResp = new OllamaResponse();
        mockResp.setModel("llama3.2:latest");
        mockResp.setResponse(jsonContent);
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockResp, HttpStatus.OK));
    }

    // =========================================================================
    // 1. P3-38: Pricing Simulation Inputs & Scope Validation
    // =========================================================================

    @Test
    void test01_Simulate_NullRequest_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(null));
    }

    @Test
    void test02_Simulate_BlankFacilityId_ThrowsBadRequest() {
        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("   ");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test03_Simulate_NonExistentFacility_ThrowsResourceNotFound() {
        setSecurityContext(adminUser);
        when(facilityRepository.findById("FAC-NONEXIST")).thenReturn(Optional.empty());

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-NONEXIST");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(ResourceNotFoundException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test04_Simulate_InactiveFacility_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        Facility inactive = new Facility();
        inactive.setFacilityId("FAC-INACTIVE");
        inactive.setStatus("INACTIVE");
        inactive.setAvailability(true);
        inactive.setOwner(turfOwner1);
        when(facilityRepository.findById("FAC-INACTIVE")).thenReturn(Optional.of(inactive));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-INACTIVE");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("not active"));
    }

    @Test
    void test05_Simulate_UnavailableFacility_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        Facility unavailable = new Facility();
        unavailable.setFacilityId("FAC-UNAVAILABLE");
        unavailable.setStatus("ACTIVE");
        unavailable.setAvailability(false);
        unavailable.setOwner(turfOwner1);
        when(facilityRepository.findById("FAC-UNAVAILABLE")).thenReturn(Optional.of(unavailable));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-UNAVAILABLE");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("unavailable"));
    }

    @Test
    void test06_Simulate_NullMinMaxPrice_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(null);
        req.setMaximumPrice(150.0);
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));

        req.setMinimumPrice(100.0);
        req.setMaximumPrice(null);
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test07_Simulate_NegativeMinPrice_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(-10.0);
        req.setMaximumPrice(150.0);
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test08_Simulate_NegativeMaxPrice_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(-5.0);
        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test09_Simulate_MinGreaterThanMax_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(200.0);
        req.setMaximumPrice(100.0);
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("Minimum price cannot be greater than maximum price"));
    }

    @Test
    void test10_Simulate_CrossOwner_AccessDenied() {
        setSecurityContext(ownerUser2); // Owner 2 attempting to simulate Owner 1's facility
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test11_Simulate_UnrelatedPlayerOrCoach_AccessDenied() {
        setSecurityContext(playerUser);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test12_Simulate_Unauthenticated_AccessDenied() {
        SecurityContextHolder.clearContext();
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test13_Simulate_AdminRole_Allowed() {
        setSecurityContext(adminUser);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);

        mockAiResponse("{\"recommendedPrice\":130.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Good demand\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertDoesNotThrow(() -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test14_Simulate_OwnerRole_Allowed() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);

        mockAiResponse("{\"recommendedPrice\":135.0,\"demandLevel\":\"HIGH\",\"factors\":[\"High occupancy\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertDoesNotThrow(() -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test15_Simulate_ManagerRole_Allowed() {
        setSecurityContext(managerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);

        mockAiResponse("{\"recommendedPrice\":125.0,\"demandLevel\":\"MEDIUM\",\"factors\":[\"Stable demand\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertDoesNotThrow(() -> dynamicPricingService.simulatePricing(req));
    }

    // =========================================================================
    // 2. P3-39: Authoritative Business Inputs & Facility Isolation
    // =========================================================================

    @Test
    void test16_BusinessInputs_AuthoritativeDatabaseDataCollected() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any(LocalDate.class))).thenReturn(16L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(240L); // 240 / 30 = 8.0 daily avg -> 8 / 16 = 50.0% occupancy

        mockAiResponse("{\"recommendedPrice\":130.0,\"demandLevel\":\"MEDIUM\",\"factors\":[\"50% occupancy\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(160.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);

        // Verify prompt captured the real backend occupancy
        @SuppressWarnings("unchecked")
        ArgumentCaptor<HttpEntity<com.crimsonlogic.turfmanagementsystem.ai.OllamaRequest>> entityCaptor =
                ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), entityCaptor.capture(), eq(OllamaResponse.class));
        String prompt = entityCaptor.getValue().getBody().getPrompt();
        assertTrue(prompt.contains("Recent Occupancy Average: 50.0%"), "Prompt should contain calculated 50.0% occupancy");
        assertTrue(prompt.contains("Current Base Price: 120.0"), "Prompt should contain genuine base price");
    }

    @Test
    void test17_BusinessInputs_FacilityIsolation_NoContaminationFromOtherFacilities() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":125.0,\"demandLevel\":\"LOW\",\"factors\":[\"Isolated\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        dynamicPricingService.simulatePricing(req);

        // Verify queries were strictly isolated to FAC-1
        verify(slotRepository).countActiveSlotsByFacilityAndDate(eq("FAC-1"), any());
        verify(slotRepository, never()).countActiveSlotsByFacilityAndDate(eq("FAC-2"), any());
        verify(bookingRepository).countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any());
        verify(bookingRepository, never()).countBookingsByFacilityAndBookingDateBetween(eq("FAC-2"), any(), any());
    }

    @Test
    void test18_BusinessInputs_TargetDateSupportedAndCalculated() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        LocalDate futureTarget = LocalDate.now().plusDays(5);
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), eq(futureTarget))).thenReturn(20L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(150L);

        mockAiResponse("{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Future peak\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(futureTarget);
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(160.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);
        verify(slotRepository).countActiveSlotsByFacilityAndDate(eq("FAC-1"), eq(futureTarget));
    }

    @Test
    void test19_BusinessInputs_PastTargetDate_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().minusDays(1)); // Past date
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(160.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("cannot be in the past"));
    }

    // =========================================================================
    // 3. P3-40 & P3-41: Pricing Bounds & AI Recommendation Advisory
    // =========================================================================

    @Test
    void test20_Bounds_ValidWithinBounds_Accepted() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":145.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Within bounds\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);
        assertEquals(145.0, response.getRecommendedPrice());
        assertEquals(120.0, response.getBasePrice());
    }

    @Test
    void test21_Bounds_AiCannotExpandBounds() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // AI attempts to recommend 200.0 when maximum is 150.0
        mockAiResponse("{\"recommendedPrice\":200.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Super surge\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiIntegrationException ex = assertThrows(AiIntegrationException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("out of the required bounds"));
    }

    @Test
    void test22_AiRecommendation_PreservesGenuineBasePrice() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        // Ollama sends back a hallucinated basePrice of 999.0
        mockAiResponse("{\"basePrice\":999.0,\"recommendedPrice\":135.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Valid\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);
        assertEquals(120.0, response.getBasePrice(), "Base price must reflect genuine database price (120.0), not AI hallucination");
    }

    @Test
    void test23_AiRecommendation_ReturnsDemandLevelAndFactors() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":130.0,\"demandLevel\":\"HIGH\",\"factors\":[\"High weekend demand\",\"Good weather\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);
        assertEquals("HIGH", response.getDemandLevel());
        assertNotNull(response.getFactors());
        assertEquals(2, response.getFactors().size());
        assertTrue(response.getFactors().contains("High weekend demand"));
    }

    // =========================================================================
    // 4. P3-42: Strict Output Validation (Zero Silent Clamping)
    // =========================================================================

    @Test
    void test24_OutputValidation_PriceBelowMinimum_ThrowsAiIntegrationException_NoClamping() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // AI recommends 80.0 when min is 100.0 -> must fail, NEVER clamp to 100.0
        mockAiResponse("{\"recommendedPrice\":80.0,\"demandLevel\":\"LOW\",\"factors\":[\"Low occupancy\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiIntegrationException ex = assertThrows(AiIntegrationException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("out of the required bounds"));
    }

    @Test
    void test25_OutputValidation_PriceAboveMaximum_ThrowsAiIntegrationException_NoClamping() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // AI recommends 180.0 when max is 150.0 -> must fail, NEVER clamp to 150.0
        mockAiResponse("{\"recommendedPrice\":180.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Peak demand\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiIntegrationException ex = assertThrows(AiIntegrationException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("out of the required bounds"));
    }

    @Test
    void test26_OutputValidation_NullPrice_ThrowsAiIntegrationException() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        mockAiResponse("{\"recommendedPrice\":null,\"demandLevel\":\"HIGH\",\"factors\":[\"Missing price\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test27_OutputValidation_NegativePrice_ThrowsAiIntegrationException() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        mockAiResponse("{\"recommendedPrice\":-50.0,\"demandLevel\":\"LOW\",\"factors\":[\"Negative price\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(0.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test28_OutputValidation_NonNumericOrMalformedJson_ThrowsAiIntegrationException() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        mockAiResponse("{\"recommendedPrice\":\"ONE_HUNDRED\",\"demandLevel\":\"HIGH\"}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(50.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    // =========================================================================
    // 5. P3-43: Pricing Simulation Purity Guarantee
    // =========================================================================

    @Test
    void test29_SimulationPurity_FacilityPriceNeverMutated() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Simulation\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);
        assertNotNull(response);

        // The live facility entity in memory MUST retain its original base price
        assertEquals(120.0, facility1.getBasePrice(), "Live facility price must remain 120.0");
    }

    @Test
    void test30_SimulationPurity_FacilityRepositoryNeverSaved() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Simulation\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        dynamicPricingService.simulatePricing(req);

        // verify repository save is NEVER invoked
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test31_SimulationPurity_AuditLogRepositoryNeverSaved() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Simulation\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        dynamicPricingService.simulatePricing(req);

        // verify audit log is NEVER created for simulations
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // =========================================================================
    // 6. P3-44: Approval Authorization Matrix
    // =========================================================================

    @Test
    void test32_Approve_OwnerRole_Allowed() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(130.0);

        assertDoesNotThrow(() -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository).save(facility1);
    }

    @Test
    void test33_Approve_ManagerRole_Allowed() {
        setSecurityContext(managerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(135.0);

        assertDoesNotThrow(() -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository).save(facility1);
    }

    @Test
    void test34_Approve_AdminRole_Allowed() {
        setSecurityContext(adminUser);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(140.0);

        assertDoesNotThrow(() -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository).save(facility1);
    }

    @Test
    void test35_Approve_CrossOwner_AccessDenied() {
        setSecurityContext(ownerUser2); // Owner 2 trying to approve Owner 1's facility
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(130.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test36_Approve_PlayerOrCoach_AccessDenied() {
        setSecurityContext(playerUser);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(130.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test37_Approve_Unauthenticated_AccessDenied() {
        SecurityContextHolder.clearContext();
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(130.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    // =========================================================================
    // 7. P3-45: Approval Bounds Revalidation & Direct Bypass Protection
    // =========================================================================

    @Test
    void test38_Approve_PriceBelowMinBound_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        req.setApprovedPrice(90.0); // Below min 100.0

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(req));
        assertTrue(ex.getMessage().contains("below minimum allowed price"));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test39_Approve_PriceAboveMaxBound_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        req.setApprovedPrice(160.0); // Above max 150.0

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(req));
        assertTrue(ex.getMessage().contains("exceeds maximum allowed price"));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test40_Approve_DirectBypassSubmission_NegativeOrZeroPrice_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO reqZero = new PricingApprovalRequestDTO();
        reqZero.setFacilityId("FAC-1");
        reqZero.setApprovedPrice(0.0);

        assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(reqZero));

        PricingApprovalRequestDTO reqNeg = new PricingApprovalRequestDTO();
        reqNeg.setFacilityId("FAC-1");
        reqNeg.setApprovedPrice(-25.0);

        assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(reqNeg));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test41_Approve_ExceedsAuthoritativeConfiguredCeiling_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Authoritative ceiling is 1000.0.
        // Direct submission of 1500.0 without bounds must be rejected by authoritative configured rule!
        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(1500.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(req));
        assertTrue(ex.getMessage().contains("exceeds authoritative maximum allowed price"));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test42_Approve_ViolatesAuthoritativeConfiguredFloor_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Authoritative floor is 50.0.
        // Direct submission of 25.0 without bounds must be rejected by authoritative configured rule!
        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(25.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(req));
        assertTrue(ex.getMessage().contains("below authoritative minimum allowed price"));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test42a_Regression_CallerCannotExpandAuthoritativeBounds_ApprovalRejected() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Authoritative bounds: A..B = 50.0..1000.0
        // Caller submits wider bounds: 20.0..2000.0
        // Approved price is 1500.0 (inside caller bounds, but outside authoritative A..B)
        PricingApprovalRequestDTO reqHigh = new PricingApprovalRequestDTO();
        reqHigh.setFacilityId("FAC-1");
        reqHigh.setMinimumPrice(20.0);
        reqHigh.setMaximumPrice(2000.0);
        reqHigh.setApprovedPrice(1500.0);

        BadRequestException exHigh = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(reqHigh));
        assertTrue(exHigh.getMessage().contains("exceeds authoritative maximum allowed price"));

        // Caller submits wider bounds: 20.0..2000.0
        // Approved price is 30.0 (inside caller bounds, but below authoritative A=50.0)
        PricingApprovalRequestDTO reqLow = new PricingApprovalRequestDTO();
        reqLow.setFacilityId("FAC-1");
        reqLow.setMinimumPrice(20.0);
        reqLow.setMaximumPrice(2000.0);
        reqLow.setApprovedPrice(30.0);

        BadRequestException exLow = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(reqLow));
        assertTrue(exLow.getMessage().contains("below authoritative minimum allowed price"));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test42b_Regression_ApprovalReloadsCurrentBounds_RatherThanStaleSimulationBounds() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Stale simulation occurred when authoritative max was 1000.0
        // Now authoritative policy updates live bounds to [50.0, 500.0]
        pricingBoundaryPolicy.updateAuthoritativeBounds(50.0, 500.0);

        // Caller submits approval for 600.0 (which would have passed under stale 1000.0 ceiling)
        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(600.0);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> dynamicPricingService.approvePricing(req));
        assertTrue(ex.getMessage().contains("exceeds authoritative maximum allowed price 500.0"),
                "Approval must reload and enforce CURRENT authoritative ceiling (500.0)");
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test42c_Regression_AiCannotExpandAuthoritativeBounds_RejectedNeverClamped() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Authoritative bounds: [50.0, 1000.0]
        // Caller tries to submit wider bounds in simulation: [20.0, 2000.0]
        // Effective backend bounds are constrained to [50.0, 1000.0]
        // AI recommends 1500.0 (which is within caller's 20..2000, but outside authoritative 50..1000)
        mockAiResponse("{\"recommendedPrice\":1500.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Super surge\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(20.0);
        req.setMaximumPrice(2000.0);

        AiIntegrationException ex = assertThrows(AiIntegrationException.class,
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("out of the required bounds"),
                "AI output must be rejected when outside authoritative bounds; never clamped to 1000.0");
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    @Test
    void test42d_Regression_AuthoritativeTimeDimensionsIncorporatedInPrompt() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":135.0,\"demandLevel\":\"MEDIUM\",\"factors\":[\"Time factored\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        LocalDate testDate = LocalDate.now().plusDays(2);
        req.setTargetDate(testDate);
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        dynamicPricingService.simulatePricing(req);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<HttpEntity<com.crimsonlogic.turfmanagementsystem.ai.OllamaRequest>> entityCaptor =
                ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), entityCaptor.capture(), eq(OllamaResponse.class));
        String prompt = entityCaptor.getValue().getBody().getPrompt();

        // Real authoritative time dimensions must be present
        assertTrue(prompt.contains("Operating Hours: 06:00 to 23:00"), "Prompt must contain facility operating hours");
        assertTrue(prompt.contains("Target Date: " + testDate + " (" + testDate.getDayOfWeek().name() + ")"),
                "Prompt must contain target date and day of week");
        assertTrue(prompt.contains("Active Slots on Target Date: 10"), "Prompt must contain real slot count");
        assertFalse(prompt.contains("weather"), "Prompt must not fabricate weather");
        assertFalse(prompt.contains("season"), "Prompt must not fabricate seasons");
    }

    // =========================================================================
    // 8. P3-46: Price Application (State Persistence)
    // =========================================================================

    @Test
    void test43_Approve_ValidBoundedPrice_SuccessfullyUpdatesLiveFacility() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        req.setApprovedPrice(140.0);

        dynamicPricingService.approvePricing(req);

        assertEquals(140.0, facility1.getBasePrice());
        verify(facilityRepository).save(facility1);
    }

    @Test
    void test44_Approve_OnlyTargetFacilityUpdated_OtherFacilitiesUntouched() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(130.0);

        dynamicPricingService.approvePricing(req);

        // Facility 1 updated
        assertEquals(130.0, facility1.getBasePrice());
        // Facility 2 untouched
        assertEquals(150.0, facility2.getBasePrice());
        verify(facilityRepository, never()).save(facility2);
    }

    @Test
    void test45_Approve_InactiveFacility_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        Facility inactive = new Facility();
        inactive.setFacilityId("FAC-INACTIVE");
        inactive.setStatus("INACTIVE");
        inactive.setAvailability(true);
        inactive.setOwner(turfOwner1);
        when(facilityRepository.findById("FAC-INACTIVE")).thenReturn(Optional.of(inactive));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-INACTIVE");
        req.setApprovedPrice(130.0);

        assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(req));
        verify(facilityRepository, never()).save(any(Facility.class));
    }

    // =========================================================================
    // 9. P3-47: Pricing Audit Logging
    // =========================================================================

    @Test
    void test46_Audit_AuditLogPersistedWithFullProvenance() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(138.0);

        dynamicPricingService.approvePricing(req);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());

        AuditLog savedLog = auditCaptor.getValue();
        assertNotNull(savedLog);
        assertEquals("PRICE_APPROVAL", savedLog.getAction());
        assertEquals("FACILITY", savedLog.getEntityType());
        assertEquals("FAC-1", savedLog.getEntityId());
        assertEquals("120.0", savedLog.getOldValue());
        assertEquals("138.0", savedLog.getNewValue());
        assertNotNull(savedLog.getPerformedBy());
        assertEquals("USR-OWNER-1", savedLog.getPerformedBy().getUserId());
        assertNotNull(savedLog.getTimestamp());
    }

    @Test
    void test47_Audit_FailedApproval_NoAuditLogCreated() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // Invalid approval request (out of bounds)
        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        req.setApprovedPrice(180.0);

        assertThrows(BadRequestException.class, () -> dynamicPricingService.approvePricing(req));

        // No audit log must be saved on failure
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // =========================================================================
    // 10. P3-48: AI Pricing Failure Safety
    // =========================================================================

    @Test
    void test48_AiFailure_ConnectionRefused_ThrowsAiIntegration_LivePriceUntouched() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        when(restTemplate.postForEntity(anyString(), any(), any()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));

        // Live price completely untouched
        assertEquals(120.0, facility1.getBasePrice());
        verify(facilityRepository, never()).save(any(Facility.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    @Test
    void test49_AiFailure_Timeout_ThrowsAiIntegration_LivePriceUntouched() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        when(restTemplate.postForEntity(anyString(), any(), any()))
                .thenThrow(new ResourceAccessException("Read timed out", new SocketTimeoutException("timeout")));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));

        assertEquals(120.0, facility1.getBasePrice());
        verify(facilityRepository, never()).save(any(Facility.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    @Test
    void test50_AiFailure_Http500Error_ThrowsAiIntegration_LivePriceUntouched() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        when(restTemplate.postForEntity(anyString(), any(), any()))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Server Error"));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));

        assertEquals(120.0, facility1.getBasePrice());
        verify(facilityRepository, never()).save(any(Facility.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    @Test
    void test51_AiFailure_EmptyResponse_ThrowsAiIntegration_LivePriceUntouched() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(req));

        assertEquals(120.0, facility1.getBasePrice());
        verify(facilityRepository, never()).save(any(Facility.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // =========================================================================
    // 11. Controller Layer Integration (End-to-End Flow)
    // =========================================================================

    @Test
    void test52_Controller_SimulatePricing_Returns200Ok() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(30L);

        mockAiResponse("{\"recommendedPrice\":142.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Weekend surge\"]}");

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        ResponseEntity<AiPricingSimulationResponseDTO> responseEntity = aiController.simulatePricing(req);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals(142.0, responseEntity.getBody().getRecommendedPrice());
        assertEquals(120.0, responseEntity.getBody().getBasePrice());
    }

    @Test
    void test53_Controller_ApprovePricing_Returns200Ok() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);
        req.setApprovedPrice(142.0);

        ResponseEntity<String> responseEntity = aiController.approvePricing(req);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().contains("Pricing updated and audit log recorded"));
        assertEquals(142.0, facility1.getBasePrice());
        verify(facilityRepository).save(facility1);
        verify(auditLogRepository).save(any(AuditLog.class));
    }
}
