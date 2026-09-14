package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.*;
import com.crimsonlogic.turfmanagementsystem.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.entity.UserRole;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import org.springframework.security.core.userdetails.UserDetails;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Random;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Phase 4E: Comprehensive Runtime Contract & Security Verification Test.
 *
 * Verifies representative API contracts across the full HTTP/Spring Security/Jackson stack:
 * 1. P4-43: Payload/response serialization and status verification.
 * 2. P4-44: Authentication and authorization (401 Unauthorized on missing token, 403 Forbidden on role mismatch).
 * 3. P4-45: Core lifecycle contracts (Booking, Slot, Payment, Cancellation/Reschedule).
 * 4. P4-46: All four Phase 3 AI capability contracts.
 */
@SpringBootTest
public class Phase4EContractIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Filter springSecurityFilterChain;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private com.crimsonlogic.turfmanagementsystem.security.CustomUserDetailsService userDetailsService;

    private MockMvc mockMvc;
    private String playerToken;
    private String ownerToken;
    private String playerUserId;
    private String ownerUserId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        long ts = System.currentTimeMillis();
        int rand = new Random().nextInt(100000000);

        Role playerRole = roleRepository.findByRoleName("PLAYER")
                .orElseGet(() -> roleRepository.save(new Role(null, "PLAYER")));
        Role ownerRole = roleRepository.findByRoleName("OWNER")
                .orElseGet(() -> roleRepository.save(new Role(null, "OWNER")));

        User pUser = new User(null, "P4E Player", "p4e_player_" + ts + "@test.com",
                "9" + String.format("%09d", rand), UserStatus.ACTIVE, "Pass@12345");
        pUser = userRepository.save(pUser);
        playerUserId = pUser.getUserId();
        UserRole pr = userRoleRepository.save(new UserRole(null, pUser, playerRole));

        User oUser = new User(null, "P4E Owner", "p4e_owner_" + ts + "@test.com",
                "8" + String.format("%09d", rand), UserStatus.ACTIVE, "Pass@12345");
        oUser = userRepository.save(oUser);
        ownerUserId = oUser.getUserId();
        UserRole owr = userRoleRepository.save(new UserRole(null, oUser, ownerRole));

        CustomUserDetails playerDetails = new CustomUserDetails(pUser, List.of(pr));
        CustomUserDetails ownerDetails = new CustomUserDetails(oUser, List.of(owr));

        playerToken = jwtUtil.generateToken(playerDetails);
        ownerToken = jwtUtil.generateToken(ownerDetails);
    }

    @AfterEach
    void tearDown() {
        if (playerUserId != null) {
            userRoleRepository.findByUserUserId(playerUserId).forEach(userRoleRepository::delete);
            userRepository.deleteById(playerUserId);
        }
        if (ownerUserId != null) {
            userRoleRepository.findByUserUserId(ownerUserId).forEach(userRoleRepository::delete);
            userRepository.deleteById(ownerUserId);
        }
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    private String createPlayerToken() {
        return playerToken;
    }

    private String createOwnerToken() {
        return ownerToken;
    }

    // =========================================================================
    // P4-44: Authentication & Authorization Verification (401 / 403 / Permitted)
    // =========================================================================

    @Test
    @DisplayName("P4-44: Public discovery endpoint allows unauthenticated access")
    void testPublicFacilityEndpoint_Permitted() throws Exception {
        mockMvc.perform(get("/api/facilities"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("P4-44: Unauthenticated access to secured endpoint returns 401")
    void testSecuredEndpoint_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("P4-44: Accessing Owner-only AI forecast with Player role returns 403 Forbidden")
    void testOwnerEndpoint_WithPlayerRole_Returns403() throws Exception {
        String playerToken = createPlayerToken();
        DemandForecastRequestDTO req = new DemandForecastRequestDTO();

        mockMvc.perform(post("/api/ai/forecast/demand")
                .header("Authorization", "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P4-43 & P4-45: Booking creation validates required fields and fails with 400 when missing")
    void testBookingCreationContract_Validation() throws Exception {
        String playerToken = createPlayerToken();

        // Invalid request (missing required fields)
        BookingRequestDTO invalidReq = new BookingRequestDTO();

        mockMvc.perform(post("/api/bookings")
                .header("Authorization", "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.playerId").exists())
                .andExpect(jsonPath("$.errors.slotId").exists());
    }

    @Test
    @DisplayName("P4-45: Mock Payment checkout contract responds with 400 when order not found")
    void testMockGatewayCheckout_Contract() throws Exception {
        String playerToken = createPlayerToken();

        MockCheckoutRequestDTO checkoutReq = new MockCheckoutRequestDTO();
        checkoutReq.setOrderId("NON_EXISTENT_ORDER");
        checkoutReq.setOutcome("SUCCESS");

        mockMvc.perform(post("/api/mock-gateway/checkout")
                .header("Authorization", "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Mock Order not found"));
    }

    // =========================================================================
    // P4-46: All Four Phase 3 AI Capability Contracts
    // =========================================================================

    @Test
    @DisplayName("P4-46: AI Turf Recommendation validates city @NotBlank and returns 400 when blank")
    void testAiTurfRecommendation_ValidationContract() throws Exception {
        String playerToken = createPlayerToken();

        TurfRecommendationRequestDTO req = new TurfRecommendationRequestDTO();
        req.setCity(""); // Blank city

        mockMvc.perform(post("/api/ai/recommendations/turf")
                .header("Authorization", "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.city").exists());
    }

    @Test
    @DisplayName("P4-46: AI Slot Recommendation validates facilityId and targetDate")
    void testAiSlotRecommendation_ValidationContract() throws Exception {
        String playerToken = createPlayerToken();

        SlotRecommendationRequestDTO req = new SlotRecommendationRequestDTO();
        // missing facilityId and targetDate

        mockMvc.perform(post("/api/ai/recommendations/slot")
                .header("Authorization", "Bearer " + playerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.facilityId").exists())
                .andExpect(jsonPath("$.errors.targetDate").exists());
    }

    @Test
    @DisplayName("P4-46: AI Demand Forecast validates facilityId and targetDate")
    void testAiDemandForecast_ValidationContract() throws Exception {
        String ownerToken = createOwnerToken();

        DemandForecastRequestDTO req = new DemandForecastRequestDTO();
        // missing required fields

        mockMvc.perform(post("/api/ai/forecast/demand")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.facilityId").exists())
                .andExpect(jsonPath("$.errors.targetDate").exists());
    }

    @Test
    @DisplayName("P4-46: AI Dynamic Pricing Simulation validates price bounds and facility")
    void testAiPricingSimulation_ValidationContract() throws Exception {
        String ownerToken = createOwnerToken();

        PricingSimulationRequestDTO req = new PricingSimulationRequestDTO();
        req.setFacilityId("FAC-123");
        req.setMinimumPrice(-10.0); // Negative bound invalid
        req.setMaximumPrice(100.0);

        mockMvc.perform(post("/api/ai/pricing/simulate")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.minimumPrice").exists());
    }

    @Test
    @DisplayName("P4-46: AI Pricing Approval requires approvedPrice and facilityId")
    void testAiPricingApproval_ValidationContract() throws Exception {
        String ownerToken = createOwnerToken();

        PricingApprovalRequestDTO req = new PricingApprovalRequestDTO();
        // missing facilityId and approvedPrice

        mockMvc.perform(post("/api/ai/pricing/approve")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.errors.facilityId").exists())
                .andExpect(jsonPath("$.errors.approvedPrice").exists());
    }
}
