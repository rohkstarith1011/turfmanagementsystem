package com.crimsonlogic.turfmanagementsystem.service.impl;

import com.crimsonlogic.turfmanagementsystem.entity.*;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.*;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;
import com.crimsonlogic.turfmanagementsystem.security.JwtUtil;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class OwnerSecurityMatrixTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Filter springSecurityFilterChain;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private TurfOwnerRepository turfOwnerRepository;

    private MockMvc mockMvc;

    private String owner1Token;
    private String owner1UserId;
    private String owner2Token;
    private String owner2UserId;
    private String adminToken;
    private String playerToken;
    private String managerToken;
    private String coachToken;

    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdOwnerIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        long ts = System.currentTimeMillis();
        int rand = new Random().nextInt(1000000);

        Role ownerRole = roleRepository.findByRoleName("OWNER")
                .orElseGet(() -> roleRepository.save(new Role(null, "OWNER")));
        Role adminRole = roleRepository.findByRoleName("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role(null, "ADMIN")));
        Role playerRole = roleRepository.findByRoleName("PLAYER")
                .orElseGet(() -> roleRepository.save(new Role(null, "PLAYER")));
        Role managerRole = roleRepository.findByRoleName("MANAGER")
                .orElseGet(() -> roleRepository.save(new Role(null, "MANAGER")));
        Role coachRole = roleRepository.findByRoleName("COACH")
                .orElseGet(() -> roleRepository.save(new Role(null, "COACH")));

        // 1. Owner 1
        User u1 = createUser("Owner One", "own1_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand));
        UserRole ur1 = userRoleRepository.save(new UserRole(null, u1, ownerRole));
        TurfOwner o1 = new TurfOwner();
        o1.setUser(u1);
        o1.setName(u1.getName());
        o1.setEmail(u1.getEmail());
        o1.setPhone(u1.getPhone());
        o1.setStatus(UserStatus.ACTIVE);
        o1 = turfOwnerRepository.save(o1);
        createdOwnerIds.add(o1.getTurfOwnerId());
        owner1UserId = u1.getUserId();
        owner1Token = jwtUtil.generateToken(new CustomUserDetails(u1, List.of(ur1)));

        // 2. Owner 2
        User u2 = createUser("Owner Two", "own2_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand + 1));
        UserRole ur2 = userRoleRepository.save(new UserRole(null, u2, ownerRole));
        TurfOwner o2 = new TurfOwner();
        o2.setUser(u2);
        o2.setName(u2.getName());
        o2.setEmail(u2.getEmail());
        o2.setPhone(u2.getPhone());
        o2.setStatus(UserStatus.ACTIVE);
        o2 = turfOwnerRepository.save(o2);
        createdOwnerIds.add(o2.getTurfOwnerId());
        owner2UserId = u2.getUserId();
        owner2Token = jwtUtil.generateToken(new CustomUserDetails(u2, List.of(ur2)));

        // 3. Admin
        User uAdmin = createUser("Admin User", "adm_o_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand + 2));
        UserRole urAdmin = userRoleRepository.save(new UserRole(null, uAdmin, adminRole));
        adminToken = jwtUtil.generateToken(new CustomUserDetails(uAdmin, List.of(urAdmin)));

        // 4. Manager
        User uMgr = createUser("Mgr User", "mgr_o_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand + 3));
        UserRole urMgr = userRoleRepository.save(new UserRole(null, uMgr, managerRole));
        managerToken = jwtUtil.generateToken(new CustomUserDetails(uMgr, List.of(urMgr)));

        // 5. Player
        User uPlayer = createUser("Player User", "ply_o_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand + 4));
        UserRole urPlayer = userRoleRepository.save(new UserRole(null, uPlayer, playerRole));
        playerToken = jwtUtil.generateToken(new CustomUserDetails(uPlayer, List.of(urPlayer)));

        // 6. Coach
        User uCoach = createUser("Coach User", "cch_o_" + ts + "_" + rand + "@test.com", "8" + String.format("%09d", rand + 5));
        UserRole urCoach = userRoleRepository.save(new UserRole(null, uCoach, coachRole));
        coachToken = jwtUtil.generateToken(new CustomUserDetails(uCoach, List.of(urCoach)));
    }

    private User createUser(String name, String email, String phone) {
        User u = new User(null, name, email, phone, UserStatus.ACTIVE, "Pass@12345");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    @AfterEach
    void tearDown() {
        for (String oid : createdOwnerIds) {
            turfOwnerRepository.deleteById(oid);
        }
        for (String uid : createdUserIds) {
            userRoleRepository.findByUserUserId(uid).forEach(userRoleRepository::delete);
            userRepository.deleteById(uid);
        }
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("O-AUTH-1: OWNER accessing own userId -> 200 OK with TurfOwnerResponseDTO")
    void ownerAccessOwnProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId)
                        .header("Authorization", "Bearer " + owner1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner1UserId))
                .andExpect(jsonPath("$.name").value("Owner One"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("O-AUTH-2: OWNER accessing another owner's userId -> 403 FORBIDDEN (IDOR Protection)")
    void ownerAccessAnotherOwnerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner2UserId)
                        .header("Authorization", "Bearer " + owner1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("O-AUTH-3: ADMIN accessing any owner userId -> 200 OK")
    void adminAccessOwnerProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner1UserId))
                .andExpect(jsonPath("$.name").value("Owner One"));
    }

    @Test
    @DisplayName("O-AUTH-4: MANAGER accessing owner userId -> 403 FORBIDDEN")
    void managerAccessOwnerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("O-AUTH-5: PLAYER accessing owner userId -> 403 FORBIDDEN")
    void playerAccessOwnerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId)
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("O-AUTH-6: COACH accessing owner userId -> 403 FORBIDDEN")
    void coachAccessOwnerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId)
                        .header("Authorization", "Bearer " + coachToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("O-AUTH-7: Unauthenticated access to owner profile -> 401 UNAUTHORIZED")
    void unauthenticatedAccessOwnerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/turf-owners/user/" + owner1UserId))
                .andExpect(status().isUnauthorized());
    }
}
