package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.ai.OllamaClient;
import com.crimsonlogic.turfmanagementsystem.ai.OllamaResponse;
import com.crimsonlogic.turfmanagementsystem.config.PricingBoundaryPolicy;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingApprovalRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.PricingSimulationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AiPricingSimulationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.AuditLog;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.Facility;
import com.crimsonlogic.turfmanagementsystem.entity.PlayingArea;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.Slot;
import com.crimsonlogic.turfmanagementsystem.entity.TurfManager;
import com.crimsonlogic.turfmanagementsystem.entity.TurfOwner;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.PeakOffPeakClassification;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.exception.AiIntegrationException;
import com.crimsonlogic.turfmanagementsystem.exception.BadRequestException;
import com.crimsonlogic.turfmanagementsystem.repository.AuditLogRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.FacilityRepository;
import com.crimsonlogic.turfmanagementsystem.repository.SlotRepository;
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
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class Subphase3FCorrectiveTest {

    @Mock private RestTemplate restTemplate;
    @Mock private FacilityRepository facilityRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private ObjectMapper objectMapper;
    private OllamaClient ollamaClient;
    private PricingBoundaryPolicy pricingBoundaryPolicy;
    private PeakOffPeakService peakOffPeakService;
    private AiDynamicPricingService dynamicPricingService;

    private CustomUserDetails ownerUser1;
    private CustomUserDetails ownerUser2;
    private CustomUserDetails managerUser1;
    private CustomUserDetails adminUser;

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

        // Security roles
        Role roleOwner = new Role();
        roleOwner.setRoleName("ROLE_OWNER");
        Role roleManager = new Role();
        roleManager.setRoleName("ROLE_MANAGER");
        Role roleAdmin = new Role();
        roleAdmin.setRoleName("ROLE_ADMIN");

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

    private Booking createBooking(String id, Facility facility, LocalTime startTime, BookingStatus status) {
        PlayingArea pa = new PlayingArea();
        pa.setFacility(facility);

        Slot slot = new Slot();
        slot.setPlayingArea(pa);
        slot.setStartTime(startTime);

        Booking b = new Booking();
        b.setBookingId(id);
        b.setSlot(slot);
        b.setStartTime(startTime);
        b.setStatus(status);
        return b;
    }

    private OllamaResponse createMockOllamaResponse(String json) {
        OllamaResponse response = new OllamaResponse();
        response.setModel("llama3.2:latest");
        response.setResponse(json);
        response.setDone(true);
        return response;
    }

    // =========================================================================
    // P3-49: Identify and formalize peak/off-peak rules and data source
    // =========================================================================
    @Nested
    @DisplayName("P3-49: Identify and formalize peak/off-peak business rules")
    class P3_49_PeakOffPeakFormalizationTests {

        @Test
        @DisplayName("Formalized peak calculation groups bookings by start hour matching TurfOwnerDashboardServiceImpl")
        void testPeakCalculationMatchesDashboardSemantics() {
            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(18, 0), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(18, 30), BookingStatus.CONFIRMED),
                    createBooking("B3", facility1, LocalTime.of(18, 45), BookingStatus.COMPLETED),
                    createBooking("B4", facility1, LocalTime.of(10, 0), BookingStatus.CONFIRMED),
                    createBooking("B5", facility1, LocalTime.of(19, 0), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);

            List<LocalTime> peakHours = peakOffPeakService.getPeakHours("FAC-1");

            assertEquals(1, peakHours.size());
            assertEquals(18, peakHours.get(0).getHour());

            List<String> formatted = peakOffPeakService.getPeakHoursFormatted("FAC-1");
            assertEquals(1, formatted.size());
            assertEquals("18:00", formatted.get(0));
        }

        @Test
        @DisplayName("Multi-hour tie in maximum bookings produces multiple peak hours")
        void testMultiplePeakHoursOnTie() {
            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(9, 15), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(9, 45), BookingStatus.CONFIRMED),
                    createBooking("B3", facility1, LocalTime.of(18, 0), BookingStatus.CONFIRMED),
                    createBooking("B4", facility1, LocalTime.of(18, 30), BookingStatus.CONFIRMED),
                    createBooking("B5", facility1, LocalTime.of(14, 0), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);

            List<LocalTime> peakHours = peakOffPeakService.getPeakHours("FAC-1");

            assertEquals(2, peakHours.size());
            assertTrue(peakHours.stream().anyMatch(t -> t.getHour() == 9));
            assertTrue(peakHours.stream().anyMatch(t -> t.getHour() == 18));
        }

        @Test
        @DisplayName("Empty booking list results in empty peak hours (all hours off-peak)")
        void testEmptyBookingsReturnsEmptyPeakHours() {
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(Collections.emptyList());

            List<LocalTime> peakHours = peakOffPeakService.getPeakHours("FAC-1");
            assertTrue(peakHours.isEmpty());

            List<String> formatted = peakOffPeakService.getPeakHoursFormatted("FAC-1");
            assertTrue(formatted.isEmpty());

            PeakOffPeakClassification classification = peakOffPeakService.classify("FAC-1", LocalTime.of(18, 0));
            assertEquals(PeakOffPeakClassification.OFF_PEAK, classification);
        }

        @Test
        @DisplayName("Cancelled and No-Show bookings are strictly excluded from peak hours calculation")
        void testCancelledAndNoShowBookingsExcluded() {
            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(20, 0), BookingStatus.CANCELLED),
                    createBooking("B2", facility1, LocalTime.of(20, 30), BookingStatus.CANCELLED),
                    createBooking("B3", facility1, LocalTime.of(20, 45), BookingStatus.NO_SHOW),
                    createBooking("B4", facility1, LocalTime.of(10, 0), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);

            List<LocalTime> peakHours = peakOffPeakService.getPeakHours("FAC-1");

            assertEquals(1, peakHours.size());
            assertEquals(10, peakHours.get(0).getHour());
        }

        @Test
        @DisplayName("Facility isolation: bookings of Facility 2 do not affect Facility 1")
        void testFacilityIsolationForPeakHours() {
            List<Booking> bookingsFac1 = Collections.singletonList(
                    createBooking("B1", facility1, LocalTime.of(11, 0), BookingStatus.CONFIRMED)
            );
            List<Booking> bookingsFac2 = Collections.singletonList(
                    createBooking("B2", facility2, LocalTime.of(20, 0), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookingsFac1);
            when(bookingRepository.findAllBookingsByFacility("FAC-2")).thenReturn(bookingsFac2);

            List<LocalTime> peak1 = peakOffPeakService.getPeakHours("FAC-1");
            List<LocalTime> peak2 = peakOffPeakService.getPeakHours("FAC-2");

            assertEquals(1, peak1.size());
            assertEquals(11, peak1.get(0).getHour());

            assertEquals(1, peak2.size());
            assertEquals(20, peak2.get(0).getHour());
        }

        @Test
        @DisplayName("Null facility ID or null time returns OFF_PEAK safely")
        void testNullHandlingInClassification() {
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classify(null, LocalTime.of(18, 0)));
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classify("FAC-1", null));
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classifySlot(null));

            Slot slotWithoutTime = new Slot();
            PlayingArea pa = new PlayingArea();
            pa.setFacility(facility1);
            slotWithoutTime.setPlayingArea(pa);
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classifySlot(slotWithoutTime));
        }
    }

    // =========================================================================
    // P3-50: Integrate peak/off-peak context into pricing simulation
    // =========================================================================
    @Nested
    @DisplayName("P3-50: Integrate peak/off-peak context into pricing simulation")
    class P3_50_SimulationContextIntegrationTests {

        @Test
        @DisplayName("Peak classification and peak hours are populated in simulation response")
        void testSimulationResponseContainsPeakContext() {
            authenticateAs(ownerUser1);

            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(18, 0), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(18, 30), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);
            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(150L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            String mockAiJson = "{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Peak hour demand\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(160.0);
            request.setTargetDate(LocalDate.now().plusDays(1));
            request.setTargetTime(LocalTime.of(18, 30));

            AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(request);

            assertNotNull(response);
            assertEquals(140.0, response.getRecommendedPrice());
            assertEquals("PEAK", response.getPeakClassification());
            assertNotNull(response.getPeakHours());
            assertEquals(1, response.getPeakHours().size());
            assertEquals("18:00", response.getPeakHours().get(0));
        }

        @Test
        @DisplayName("Off-peak time produces OFF_PEAK classification in simulation response")
        void testOffPeakSimulationResponse() {
            authenticateAs(ownerUser1);

            List<Booking> bookings = Collections.singletonList(
                    createBooking("B1", facility1, LocalTime.of(18, 0), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);
            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(60L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            String mockAiJson = "{\"recommendedPrice\":110.0,\"demandLevel\":\"LOW\",\"factors\":[\"Off-peak morning slot\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(160.0);
            request.setTargetDate(LocalDate.now().plusDays(1));
            request.setTargetTime(LocalTime.of(9, 0));

            AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(request);

            assertNotNull(response);
            assertEquals(110.0, response.getRecommendedPrice());
            assertEquals("OFF_PEAK", response.getPeakClassification());
        }

        @Test
        @DisplayName("Simulation prompt includes deterministic peak classification and peak hours facts")
        void testPromptIncludesDeterministicPeakFacts() {
            authenticateAs(ownerUser1);

            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(19, 0), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(19, 30), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);
            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(100L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            ArgumentCaptor<HttpEntity> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
            String mockAiJson = "{\"recommendedPrice\":135.0,\"demandLevel\":\"MEDIUM\",\"factors\":[\"Good demand\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), entityCaptor.capture(), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(160.0);
            request.setTargetDate(LocalDate.now().plusDays(1));
            request.setTargetTime(LocalTime.of(19, 15));

            dynamicPricingService.simulatePricing(request);

            HttpEntity sentEntity = entityCaptor.getValue();
            assertNotNull(sentEntity);
            String body = sentEntity.getBody().toString();
            assertTrue(body.contains("Deterministic Peak/Off-Peak Classification: PEAK"));
            assertTrue(body.contains("Facility Peak Hours: 19:00"));
            assertTrue(body.contains("Target Time: 19:15"));
        }
    }

    // =========================================================================
    // P3-51: Boundary and timezone handling
    // =========================================================================
    @Nested
    @DisplayName("P3-51: Boundary and timezone handling")
    class P3_51_BoundaryAndTimezoneTests {

        @BeforeEach
        void initPeakData() {
            // Setup peak hour at 18:00 (18:00 - 19:00)
            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(18, 10), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(18, 40), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);
        }

        @Test
        @DisplayName("17:59:59 is strictly OFF_PEAK before the 18:00 boundary")
        void testOffPeakImmediatelyBeforeBoundary() {
            LocalTime boundaryMinusOneSec = LocalTime.of(17, 59, 59);
            PeakOffPeakClassification result = peakOffPeakService.classify("FAC-1", boundaryMinusOneSec);
            assertEquals(PeakOffPeakClassification.OFF_PEAK, result);
        }

        @Test
        @DisplayName("18:00:00 exact start of hour is PEAK")
        void testExactHourBoundaryStartIsPeak() {
            LocalTime exactBoundary = LocalTime.of(18, 0, 0);
            PeakOffPeakClassification result = peakOffPeakService.classify("FAC-1", exactBoundary);
            assertEquals(PeakOffPeakClassification.PEAK, result);
        }

        @Test
        @DisplayName("18:59:59 end of hour is PEAK")
        void testExactHourBoundaryEndIsPeak() {
            LocalTime exactBoundaryEnd = LocalTime.of(18, 59, 59);
            PeakOffPeakClassification result = peakOffPeakService.classify("FAC-1", exactBoundaryEnd);
            assertEquals(PeakOffPeakClassification.PEAK, result);
        }

        @Test
        @DisplayName("19:00:00 transitions to OFF_PEAK (exclusive upper boundary)")
        void testNextHourTransitionToOffPeak() {
            LocalTime nextHour = LocalTime.of(19, 0, 0);
            PeakOffPeakClassification result = peakOffPeakService.classify("FAC-1", nextHour);
            assertEquals(PeakOffPeakClassification.OFF_PEAK, result);
        }

        @Test
        @DisplayName("Midnight / late night boundaries handled without rollover errors")
        void testLateNightAndMidnightBoundaries() {
            List<Booking> bookings = Collections.singletonList(
                    createBooking("B1", facility1, LocalTime.of(23, 15), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);

            List<LocalTime> peakHours = peakOffPeakService.getPeakHours("FAC-1");
            assertEquals(1, peakHours.size());
            assertEquals(23, peakHours.get(0).getHour());

            List<String> formatted = peakOffPeakService.getPeakHoursFormatted("FAC-1");
            assertEquals(1, formatted.size());
            assertEquals("23:00", formatted.get(0));

            // 23:45 is PEAK
            assertEquals(PeakOffPeakClassification.PEAK, peakOffPeakService.classify("FAC-1", LocalTime.of(23, 45)));
            // 00:00 is OFF_PEAK
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classify("FAC-1", LocalTime.of(0, 0)));
        }

        @Test
        @DisplayName("Slot-level classification uses Slot.startTime correctly")
        void testClassifySlotEntity() {
            PlayingArea pa = new PlayingArea();
            pa.setFacility(facility1);

            Slot peakSlot = new Slot();
            peakSlot.setPlayingArea(pa);
            peakSlot.setStartTime(LocalTime.of(18, 15));
            peakSlot.setEndTime(LocalTime.of(19, 15));

            Slot offPeakSlot = new Slot();
            offPeakSlot.setPlayingArea(pa);
            offPeakSlot.setStartTime(LocalTime.of(12, 0));
            offPeakSlot.setEndTime(LocalTime.of(13, 0));

            assertEquals(PeakOffPeakClassification.PEAK, peakOffPeakService.classifySlot(peakSlot));
            assertEquals(PeakOffPeakClassification.OFF_PEAK, peakOffPeakService.classifySlot(offPeakSlot));
        }
    }

    // =========================================================================
    // P3-52: Separation of AI recommendation from business peak authority
    // =========================================================================
    @Nested
    @DisplayName("P3-52: Separation of AI recommendation from business peak authority")
    class P3_52_SeparationOfAuthorityTests {

        @Test
        @DisplayName("Backend determinism overrides any hallucinated AI classification")
        void testBackendOverridesHallucinatedAiClassification() {
            authenticateAs(ownerUser1);

            // Domain data: 18:00 is PEAK
            List<Booking> bookings = Arrays.asList(
                    createBooking("B1", facility1, LocalTime.of(18, 0), BookingStatus.CONFIRMED),
                    createBooking("B2", facility1, LocalTime.of(18, 30), BookingStatus.CONFIRMED)
            );
            when(bookingRepository.findAllBookingsByFacility("FAC-1")).thenReturn(bookings);
            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(80L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            // AI tries to hallucinate OFF_PEAK or weird classification in factors/output
            String mockAiJson = "{\"recommendedPrice\":140.0,\"demandLevel\":\"LOW\",\"peakClassification\":\"OFF_PEAK\",\"factors\":[\"I think it is off peak\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(160.0);
            request.setTargetDate(LocalDate.now().plusDays(1));
            request.setTargetTime(LocalTime.of(18, 30)); // 18:30 is deterministically PEAK

            AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(request);

            // Authoritative backend classification MUST be PEAK regardless of AI JSON content
            assertEquals("PEAK", response.getPeakClassification());
            assertEquals(Collections.singletonList("18:00"), response.getPeakHours());
        }

        @Test
        @DisplayName("AI failure or invalid recommendation throws AiIntegrationException without corrupting domain state")
        void testAiFailurePreservesDomainState() {
            authenticateAs(ownerUser1);

            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            // AI recommends out-of-bounds price
            String mockAiJson = "{\"recommendedPrice\":250.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Excessive price\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            assertThrows(AiIntegrationException.class, () -> dynamicPricingService.simulatePricing(request));

            // Facility price unchanged
            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }
    }

    // =========================================================================
    // P3-53: Full lifecycle integrity: dynamic pricing approval & persistence
    // =========================================================================
    @Nested
    @DisplayName("P3-53: Dynamic pricing approval and applied price persistence")
    class P3_53_LifecycleAndPersistenceTests {

        @Test
        @DisplayName("Simulation is strictly read-only: facility basePrice is never modified")
        void testSimulationIsStrictlyReadOnly() {
            authenticateAs(ownerUser1);

            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            String mockAiJson = "{\"recommendedPrice\":140.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Demand is strong\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(150.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiPricingSimulationResponseDTO response = dynamicPricingService.simulatePricing(request);

            assertNotNull(response);
            assertEquals(120.0, response.getBasePrice()); // Response reflects current base price
            assertEquals(120.0, facility1.getBasePrice()); // Domain base price untouched
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }

        @Test
        @DisplayName("Authorized approval updates facility base price and creates audit log")
        void testAuthorizedApprovalPersistsNewPriceAndAuditLog() {
            authenticateAs(ownerUser1);

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(145.0);
            approvalDTO.setMinimumPrice(100.0);
            approvalDTO.setMaximumPrice(200.0);

            dynamicPricingService.approvePricing(approvalDTO);

            assertEquals(145.0, facility1.getBasePrice());
            verify(facilityRepository, times(1)).save(facility1);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository, times(1)).save(logCaptor.capture());

            AuditLog log = logCaptor.getValue();
            assertEquals("PRICE_APPROVAL", log.getAction());
            assertEquals("FACILITY", log.getEntityType());
            assertEquals("FAC-1", log.getEntityId());
            assertEquals("120.0", log.getOldValue());
            assertEquals("145.0", log.getNewValue());
            assertEquals("OWNER-1", log.getPerformedBy().getUserId());
            assertNotNull(log.getTimestamp());
        }

        @Test
        @DisplayName("Facility manager can also approve pricing for assigned facility")
        void testManagerApprovalAuthorized() {
            authenticateAs(managerUser1);

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(130.0);

            dynamicPricingService.approvePricing(approvalDTO);

            assertEquals(130.0, facility1.getBasePrice());
            verify(facilityRepository, times(1)).save(facility1);
            verify(auditLogRepository, times(1)).save(any(AuditLog.class));
        }

        @Test
        @DisplayName("Unauthorized owner cannot approve pricing for another facility")
        void testUnauthorizedOwnerRejected() {
            authenticateAs(ownerUser2); // Owner 2 owns FAC-2, not FAC-1

            PricingApprovalRequestDTO approvalDTO = new PricingApprovalRequestDTO();
            approvalDTO.setFacilityId("FAC-1");
            approvalDTO.setApprovedPrice(130.0);

            assertThrows(AccessDeniedException.class, () -> dynamicPricingService.approvePricing(approvalDTO));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }

        @Test
        @DisplayName("Approval reloads authoritative bounds and rejects out-of-bounds approved price")
        void testApprovalRevalidatesAuthoritativeBounds() {
            authenticateAs(ownerUser1);

            // pricingBoundaryPolicy min=50.0, max=1000.0
            PricingApprovalRequestDTO belowMin = new PricingApprovalRequestDTO();
            belowMin.setFacilityId("FAC-1");
            belowMin.setApprovedPrice(40.0); // below policy min of 50.0

            BadRequestException ex1 = assertThrows(BadRequestException.class, () ->
                    dynamicPricingService.approvePricing(belowMin));
            assertTrue(ex1.getMessage().contains("below authoritative minimum"));

            PricingApprovalRequestDTO aboveMax = new PricingApprovalRequestDTO();
            aboveMax.setFacilityId("FAC-1");
            aboveMax.setApprovedPrice(1200.0); // above policy max of 1000.0

            BadRequestException ex2 = assertThrows(BadRequestException.class, () ->
                    dynamicPricingService.approvePricing(aboveMax));
            assertTrue(ex2.getMessage().contains("exceeds authoritative maximum"));

            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
        }

        @Test
        @DisplayName("AI recommendation cannot bypass approval: application requires explicit approved call")
        void testAiCannotBypassApproval() {
            authenticateAs(ownerUser1);

            when(bookingRepository.countBookingsByFacilityAndBookingDateBetween(eq("FAC-1"), any(), any())).thenReturn(50L);
            when(slotRepository.countActiveSlotsByFacilityAndDate(eq("FAC-1"), any())).thenReturn(10L);

            String mockAiJson = "{\"recommendedPrice\":150.0,\"demandLevel\":\"HIGH\",\"factors\":[\"Price surge\"]}";
            OllamaResponse ollamaResponse = createMockOllamaResponse(mockAiJson);
            when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(OllamaResponse.class)))
                    .thenReturn(new ResponseEntity<>(ollamaResponse, HttpStatus.OK));

            PricingSimulationRequestDTO request = new PricingSimulationRequestDTO();
            request.setFacilityId("FAC-1");
            request.setMinimumPrice(100.0);
            request.setMaximumPrice(160.0);
            request.setTargetDate(LocalDate.now().plusDays(1));

            AiPricingSimulationResponseDTO simResponse = dynamicPricingService.simulatePricing(request);

            // Simulation returned 150.0
            assertEquals(150.0, simResponse.getRecommendedPrice());
            // But facility base price is strictly still 120.0 until approval
            assertEquals(120.0, facility1.getBasePrice());
            verify(facilityRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }
    }
}
