package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.BaseAiService;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaRequest;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.controller.AiRecommendationController;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.DemandForecastRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingApprovalRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingSimulationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.SlotRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.TurfRecommendationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiDemandForecastResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiPricingSimulationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiSlotRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiTurfRecommendationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.exception.GlobalExceptionHandler;
import com.crimsonlogic.turfmanagementsystem.exception.ResourceNotFoundException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.ReviewRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3ACorrectiveTest {

    @Mock private RestTemplate restTemplate;
    @Mock private FacilityRepository facilityRepository;
    @Mock private TurfSportRepository turfSportRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;

    private AiTurfRecommendationService turfRecommendationService;
    private AiSlotRecommendationService slotRecommendationService;
    private AiDemandForecastService demandForecastService;
    private AiDynamicPricingService dynamicPricingService;

    private GlobalExceptionHandler globalExceptionHandler;

    // Security principals
    private CustomUserDetails playerUser;
    private CustomUserDetails ownerUser1;
    private CustomUserDetails ownerUser2;
    private CustomUserDetails managerUser1;
    private CustomUserDetails adminUser;

    private Facility facility1;
    private TurfOwner turfOwner1;
    private TurfOwner turfOwner2;
    private TurfManager turfManager1;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ollamaClient = new OllamaClient("http://localhost:11434", "llama3.2:latest", 5000, restTemplate);

        turfRecommendationService = new AiTurfRecommendationService(
                ollamaClient, objectMapper, facilityRepository, turfSportRepository, reviewRepository);

        slotRecommendationService = new AiSlotRecommendationService(
                ollamaClient, objectMapper, slotRepository, facilityRepository);

        demandForecastService = new AiDemandForecastService(
                ollamaClient, objectMapper, bookingRepository, slotRepository, facilityRepository);

        dynamicPricingService = new AiDynamicPricingService(
                ollamaClient, objectMapper, facilityRepository, bookingRepository, slotRepository, auditLogRepository);

        globalExceptionHandler = new GlobalExceptionHandler();

        // Setup Roles
        Role rolePlayer = new Role();
        rolePlayer.setRoleName("ROLE_PLAYER");

        Role roleOwner = new Role();
        roleOwner.setRoleName("ROLE_OWNER");

        Role roleManager = new Role();
        roleManager.setRoleName("ROLE_MANAGER");

        Role roleAdmin = new Role();
        roleAdmin.setRoleName("ROLE_ADMIN");

        // Setup users
        User uPlayer = new User();
        uPlayer.setUserId("USR-PLAYER-1");
        uPlayer.setEmail("player@test.com");
        uPlayer.setStatus(UserStatus.ACTIVE);
        UserRole urPlayer = new UserRole();
        urPlayer.setUser(uPlayer);
        urPlayer.setRole(rolePlayer);
        urPlayer.setStatus(UserStatus.ACTIVE);
        playerUser = new CustomUserDetails(uPlayer, List.of(urPlayer));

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
        facility1.setName("Downtown Arena");
        facility1.setCity("Metropolis");
        facility1.setStatus("ACTIVE");
        facility1.setAvailability(true);
        facility1.setBasePrice(120.0);
        facility1.setRating(4.8);
        facility1.setCapacity(20);
        facility1.setOwner(turfOwner1);
        facility1.setManager(turfManager1);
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

    // =========================================================================
    // 1. Ollama Transport Robustness & Configuration (P3-03, P3-04)
    // =========================================================================

    @Test
    void test1_OllamaClient_SuccessfulResponseExtraction() {
        OllamaResponse mockResponse = new OllamaResponse();
        mockResponse.setModel("llama3.2:latest");
        mockResponse.setResponse("{\"recommendations\":[]}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockResponse, HttpStatus.OK));

        String result = ollamaClient.generate("Hello Ollama");
        assertEquals("{\"recommendations\":[]}", result);
    }

    @Test
    void test2_OllamaClient_ConnectionRefused_ThrowsAiIntegrationException() {
        ConnectException connectException = new ConnectException("Connection refused");
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("I/O error on POST request", connectException));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> ollamaClient.generate("Test prompt"));
        assertTrue(ex.getMessage().contains("Could not connect to Ollama service"));
    }

    @Test
    void test3_OllamaClient_Timeout_ThrowsAiIntegrationException() {
        SocketTimeoutException timeoutException = new SocketTimeoutException("Read timed out");
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new ResourceAccessException("Read timed out", timeoutException));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> ollamaClient.generate("Test prompt"));
        assertTrue(ex.getMessage().contains("timed out"));
    }

    @Test
    void test4_OllamaClient_HttpError_ThrowsAiIntegrationException() {
        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Server Error"));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> ollamaClient.generate("Test prompt"));
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void test5_OllamaClient_EmptyResponseBody_ThrowsAiIntegrationException() {
        OllamaResponse emptyResponse = new OllamaResponse();
        emptyResponse.setResponse("   "); // blank content

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(emptyResponse, HttpStatus.OK));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> ollamaClient.generate("Test prompt"));
        assertTrue(ex.getMessage().contains("empty response content"));
    }

    @Test
    void test6_OllamaClient_NonSuccessHttpStatus_ThrowsAiIntegrationException() {
        OllamaResponse responseBody = new OllamaResponse();
        responseBody.setResponse("OK");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(responseBody, HttpStatus.BAD_GATEWAY));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> ollamaClient.generate("Test prompt"));
        assertTrue(ex.getMessage().contains("non-success status"));
    }

    @Test
    void test7_OllamaClient_ConfigurablePropertiesAndGetters() {
        OllamaClient client = new OllamaClient("http://custom-host:11434", "custom-model:v1", 45000, restTemplate);
        assertEquals("http://custom-host:11434", client.getBaseUrl());
        assertEquals("custom-model:v1", client.getModel());
        assertEquals(45000L, client.getTimeoutMillis());
        assertNotNull(client.getRestTemplate());
    }

    // =========================================================================
    // 2. Malformed / Unexpected AI Response Handling (P3-05)
    // =========================================================================

    private static class ConcreteTestAiService extends BaseAiService {
        public ConcreteTestAiService(OllamaClient ollamaClient, ObjectMapper objectMapper) {
            super(ollamaClient, objectMapper);
        }
        public <T> T testExecutePrompt(String prompt, Class<T> clazz) {
            return executePrompt(prompt, clazz);
        }
        public String testCleanJson(String raw) {
            return cleanJsonResponse(raw);
        }
    }

    @Test
    void test8_BaseAiService_CleanJsonResponse_MarkdownFencesAndPreamble() {
        ConcreteTestAiService testService = new ConcreteTestAiService(ollamaClient, objectMapper);

        // Case 1: Markdown code block with preamble and postamble
        String input1 = "Here is your JSON response:\n```json\n{\"demandLevel\":\"HIGH\"}\n```\nHope that helps!";
        assertEquals("{\"demandLevel\":\"HIGH\"}", testService.testCleanJson(input1));

        // Case 2: Generic code fence ```
        String input2 = "```\n{\"key\":\"value\"}\n```";
        assertEquals("{\"key\":\"value\"}", testService.testCleanJson(input2));

        // Case 3: Raw JSON object without code fence
        String input3 = "Explanation text before: {\"key\":\"value\"} explanation after";
        assertEquals("{\"key\":\"value\"}", testService.testCleanJson(input3));

        // Case 4: Raw JSON array
        String input4 = "Here is the array: [{\"id\":1},{\"id\":2}] done.";
        assertEquals("[{\"id\":1},{\"id\":2}]", testService.testCleanJson(input4));

        // Case 5: Null / Empty
        assertEquals("", testService.testCleanJson(null));
        assertEquals("", testService.testCleanJson("   "));
    }

    @Test
    void test9_BaseAiService_MalformedJson_ThrowsAiIntegrationException() {
        ConcreteTestAiService testService = new ConcreteTestAiService(ollamaClient, objectMapper);

        OllamaResponse brokenResponse = new OllamaResponse();
        brokenResponse.setResponse("```json\n{\"demandLevel\": \"HIGH\", incomplete JSON...");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(brokenResponse, HttpStatus.OK));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> testService.testExecutePrompt("Generate demand", AiDemandForecastResponseDTO.class));
        assertTrue(ex.getMessage().contains("Failed to parse AI response into structured format"));
    }

    @Test
    void test10_BaseAiService_EmptyOutput_ThrowsAiIntegrationException() {
        ConcreteTestAiService testService = new ConcreteTestAiService(ollamaClient, objectMapper);

        OllamaResponse emptyResponse = new OllamaResponse();
        emptyResponse.setResponse("There is no json here at all");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(emptyResponse, HttpStatus.OK));

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> testService.testExecutePrompt("Generate demand", AiDemandForecastResponseDTO.class));
        assertTrue(ex.getMessage().contains("Failed to parse AI response"));
    }

    // =========================================================================
    // 3. Structured Contracts, Data Minimization & Trust Boundary (P3-06, P3-07, P3-08)
    // =========================================================================

    @Test
    void test11_TurfRecommendation_DeterministicFilteringAndDataMinimization() {
        Facility inactiveFac = new Facility();
        inactiveFac.setFacilityId("FAC-INACTIVE");
        inactiveFac.setName("Closed Turf");
        inactiveFac.setCity("Metropolis");
        inactiveFac.setStatus("INACTIVE");
        inactiveFac.setAvailability(false);

        Facility overBudgetFac = new Facility();
        overBudgetFac.setFacilityId("FAC-EXPENSIVE");
        overBudgetFac.setName("Luxury Arena");
        overBudgetFac.setCity("Metropolis");
        overBudgetFac.setStatus("ACTIVE");
        overBudgetFac.setAvailability(true);
        overBudgetFac.setBasePrice(500.0); // budget is 200

        when(facilityRepository.findByCityIgnoreCase("Metropolis"))
                .thenReturn(List.of(facility1, inactiveFac, overBudgetFac));
        when(turfSportRepository.existsByFacilityFacilityIdAndSportSportId("FAC-1", "SPORT-FOOTBALL"))
                .thenReturn(true);

        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-1\", \"facilityName\": \"AI Renamed\", \"matchScore\": 98, \"reasons\": [\"Great location\"]}\n" +
                "  ]\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");
        req.setSportId("SPORT-FOOTBALL");
        req.setMaxBudget(200.0);
        req.setPreferredTime("Evening");
        req.setGroupSize(10);

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        // Verify prompt captured by restTemplate did not contain credentials, tokens, or inactive candidates
        ArgumentCaptor<HttpEntity<OllamaRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("/api/generate"), captor.capture(), eq(OllamaResponse.class));
        String prompt = captor.getValue().getBody().getPrompt();

        assertTrue(prompt.contains("Downtown Arena"));
        assertFalse(prompt.contains("FAC-INACTIVE"));
        assertFalse(prompt.contains("FAC-EXPENSIVE"));
        assertFalse(prompt.contains("password"));
        assertFalse(prompt.contains("jwt"));
        assertFalse(prompt.contains("token"));

        // Trust Boundary: AI gave "AI Renamed", but genuine DB name "Downtown Arena" and price 120.0 were enforced
        assertNotNull(response.getRecommendations());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("Downtown Arena", response.getRecommendations().get(0).getFacilityName());
        assertEquals(120.0, response.getRecommendations().get(0).getBasePrice());
    }

    @Test
    void test12_TurfRecommendation_TrustBoundary_HallucinatedIdDiscarded() {
        when(facilityRepository.findByCityIgnoreCase("Metropolis"))
                .thenReturn(List.of(facility1));

        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"facilityId\": \"FAC-HALLUCINATED\", \"facilityName\": \"Fake Turf\", \"matchScore\": 99, \"reasons\": [\"Fake\"]}\n" +
                "  ]\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity("Metropolis");

        AiTurfRecommendationResponseDTO response = turfRecommendationService.recommendTurfs(req);

        // Hallucinated ID must be discarded completely, triggering fallback under Phase 3B Case B
        assertNotNull(response.getRecommendations());
        assertTrue(response.getIsFallback());
        assertTrue(response.getRecommendations().stream().noneMatch(r -> "FAC-HALLUCINATED".equals(r.getFacilityId())));
    }


    @Test
    void test13_SlotRecommendation_DeterministicFilteringAndTrustBoundary() {
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PlayingArea area = new PlayingArea();
        area.setName("Pitch A");

        Slot slot1 = new Slot();
        slot1.setSlotId("SLOT-1");
        slot1.setStartTime(LocalTime.of(18, 0));
        slot1.setEndTime(LocalTime.of(19, 0));
        slot1.setPlayingArea(area);

        when(slotRepository.findAvailableSlotsByFacilityAndDate("FAC-1", LocalDate.now().plusDays(1)))
                .thenReturn(List.of(slot1));

        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"recommendations\": [\n" +
                "    {\"slotId\": \"SLOT-1\", \"matchScore\": 92, \"reasons\": [\"Prime evening time\"]},\n" +
                "    {\"slotId\": \"SLOT-HALLUCINATED\", \"matchScore\": 99, \"reasons\": [\"Fake\"]}\n" +
                "  ]\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));
        req.setPreferredTimeOfDay("Evening");

        AiSlotRecommendationResponseDTO response = slotRecommendationService.recommendSlots(req);

        // Trust boundary: Hallucinated slot discarded, genuine slot properties injected from DB
        assertNotNull(response.getRecommendations());
        assertEquals(1, response.getRecommendations().size());
        assertEquals("SLOT-1", response.getRecommendations().get(0).getSlotId());
        assertEquals("Pitch A", response.getRecommendations().get(0).getPlayingAreaName());
        assertEquals("18:00", response.getRecommendations().get(0).getStartTime());
    }

    @Test
    void test14_DemandForecast_ClampingAndFormatting() {
        setSecurityContext(ownerUser1);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any(LocalDate.class)))
                .thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(150L);

        // AI returns out-of-range occupancy (> 100) and weird demandLevel
        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"demandLevel\": \"SUPER_HIGH\",\n" +
                "  \"expectedOccupancyPercentage\": 145,\n" +
                "  \"explanation\": \"Huge demand expected due to finals.\"\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        DemandForecastRequestDTO req = new DemandForecastRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(2));
        req.setIsHoliday(false);

        AiDemandForecastResponseDTO response = demandForecastService.forecastDemand(req);

        // Trust Boundary: Invalid occupancy 145 and SUPER_HIGH rejected; deterministic fallback engaged (P3-06 defect eliminated)
        assertTrue(response.getIsFallback());
        assertNotNull(response.getFallbackReason());
        assertTrue(response.getFallbackReason().contains("145") || response.getFallbackReason().contains("SUPER_HIGH"));
        assertEquals(50, response.getExpectedOccupancyPercentage());
        assertEquals("MEDIUM", response.getDemandLevel());
        assertNotNull(response.getExplanation());
    }

    @Test
    void test15_DynamicPricing_SimulationPurity_DoesNotMutateBasePrice() {
        setSecurityContext(ownerUser1);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));
        when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any(LocalDate.class))).thenReturn(10L);
        when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(LocalDate.class), any(LocalDate.class))).thenReturn(60L);

        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"recommendedPrice\": 140.0,\n" +
                "  \"demandLevel\": \"HIGH\",\n" +
                "  \"factors\": [\"Good occupancy justifies price rise\"]\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(160.0);

        AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(req);

        assertEquals(140.0, response.getRecommendedPrice());
        assertEquals(120.0, response.getBasePrice()); // Genuine base price untouched

        // Purity Check: facilityRepository.save() MUST NEVER be called during simulation!
        verify(facilityRepository, never()).save(any(Facility.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    @Test
    void test16_DynamicPricing_TrustBoundary_PriceOutOfBoundsRejected() {
        setSecurityContext(ownerUser1);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        // AI recommends 250.0 which exceeds max allowed 150.0
        OllamaResponse mockAiResp = new OllamaResponse();
        mockAiResp.setResponse("{\n" +
                "  \"recommendedPrice\": 250.0,\n" +
                "  \"demandLevel\": \"HIGH\",\n" +
                "  \"factors\": [\"Extremely high demand\"]\n" +
                "}");

        when(restTemplate.postForEntity(eq("/api/generate"), any(HttpEntity.class), eq(OllamaResponse.class)))
                .thenReturn(new ResponseEntity<>(mockAiResp, HttpStatus.OK));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        AiIntegrationException ex = assertThrows(AiIntegrationException.class, 
                () -> dynamicPricingService.simulatePricing(req));
        assertTrue(ex.getMessage().contains("out of the required bounds"));
    }

    // =========================================================================
    // 4. AI Endpoint Authorization & IDOR Protections (P3-09)
    // =========================================================================

    @Test
    void test17_DemandForecast_IDOR_CrossOwnerAccessDenied() {
        // Owner 2 attempts to forecast demand for Owner 1's facility
        setSecurityContext(ownerUser2);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        DemandForecastRequestDTO req = new DemandForecastRequestDTO();
        req.setFacilityId("FAC-1");
        req.setTargetDate(LocalDate.now().plusDays(1));

        assertThrows(AccessDeniedException.class, () -> demandForecastService.forecastDemand(req));
    }

    @Test
    void test18_DynamicPricing_IDOR_CrossOwnerAccessDenied() {
        // Owner 2 attempts to simulate pricing for Owner 1's facility
        setSecurityContext(ownerUser2);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(100.0);
        req.setMaximumPrice(150.0);

        assertThrows(AccessDeniedException.class, () -> dynamicPricingService.simulatePricing(req));
    }

    @Test
    void test19_DynamicPricing_Approval_AuthorizedAndAudited() {
        setSecurityContext(ownerUser1);

        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        req.setFacilityId("FAC-1");
        req.setApprovedPrice(135.0);

        dynamicPricingService.approvePricing(req);

        // Verify facility updated
        verify(facilityRepository).save(facility1);
        assertEquals(135.0, facility1.getBasePrice());

        // Verify audit log created
        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog audit = auditCaptor.getValue();
        assertEquals("PRICE_APPROVAL", audit.getAction());
        assertEquals("FACILITY", audit.getEntityType());
        assertEquals("FAC-1", audit.getEntityId());
        assertEquals("120.0", audit.getOldValue());
        assertEquals("135.0", audit.getNewValue());
        assertEquals("USR-OWNER-1", audit.getPerformedBy().getUserId());
    }

    // =========================================================================
    // 5. Global Exception Handler & Safe Observability (P3-10)
    // =========================================================================

    @Test
    void test20_GlobalExceptionHandler_AiIntegrationException_Produces503() {
        AiIntegrationException ex = new AiIntegrationException("Ollama service unavailable");
        ResponseEntity<Map<String, Object>> response = globalExceptionHandler.handleAiIntegration(ex);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(503, response.getBody().get("status"));
        assertEquals("Service Unavailable", response.getBody().get("error"));
        assertEquals("Ollama service unavailable", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void test21_SlotRecommendation_InactiveFacility_ThrowsBadRequest() {
        Facility inactive = new Facility();
        inactive.setFacilityId("FAC-OFF");
        inactive.setStatus("INACTIVE");
        inactive.setAvailability(false);

        when(facilityRepository.findById("FAC-OFF")).thenReturn(Optional.of(inactive));

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        req.setFacilityId("FAC-OFF");
        req.setTargetDate(LocalDate.now().plusDays(1));

        assertThrows(BadRequestException.class, () -> slotRecommendationService.recommendSlots(req));
    }

    @Test
    void test22_DynamicPricing_InvalidBounds_ThrowsBadRequest() {
        setSecurityContext(ownerUser1);
        when(facilityRepository.findById("FAC-1")).thenReturn(Optional.of(facility1));

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-1");
        req.setMinimumPrice(200.0);
        req.setMaximumPrice(100.0); // min > max

        assertThrows(BadRequestException.class, () -> dynamicPricingService.simulatePricing(req));
    }
}
