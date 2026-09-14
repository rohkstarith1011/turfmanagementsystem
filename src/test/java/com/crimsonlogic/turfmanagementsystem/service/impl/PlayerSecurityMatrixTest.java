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
public class PlayerSecurityMatrixTest {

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
    private PlayerRepository playerRepository;

    private MockMvc mockMvc;

    private String player1Token;
    private String player1UserId;
    private String player2Token;
    private String player2UserId;
    private String adminToken;
    private String ownerToken;
    private String managerToken;
    private String coachToken;

    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdPlayerIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        long ts = System.currentTimeMillis();
        int rand = new Random().nextInt(1000000);

        Role playerRole = roleRepository.findByRoleName("PLAYER")
                .orElseGet(() -> roleRepository.save(new Role(null, "PLAYER")));
        Role adminRole = roleRepository.findByRoleName("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role(null, "ADMIN")));
        Role ownerRole = roleRepository.findByRoleName("OWNER")
                .orElseGet(() -> roleRepository.save(new Role(null, "OWNER")));
        Role managerRole = roleRepository.findByRoleName("MANAGER")
                .orElseGet(() -> roleRepository.save(new Role(null, "MANAGER")));
        Role coachRole = roleRepository.findByRoleName("COACH")
                .orElseGet(() -> roleRepository.save(new Role(null, "COACH")));

        // 1. Player 1
        User u1 = createUser("Player One", "p1_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand));
        UserRole ur1 = userRoleRepository.save(new UserRole(null, u1, playerRole));
        Player p1 = new Player();
        p1.setUser(u1);
        p1.setName(u1.getName());
        p1.setEmail(u1.getEmail());
        p1.setPhone(u1.getPhone());
        p1.setLocality("North Zone");
        p1.setSkillLevel("INTERMEDIATE");
        p1.setPreferredSports("Football");
        p1.setStatus(UserStatus.ACTIVE);
        p1 = playerRepository.save(p1);
        createdPlayerIds.add(p1.getPlayerId());
        player1UserId = u1.getUserId();
        player1Token = jwtUtil.generateToken(new CustomUserDetails(u1, List.of(ur1)));

        // 2. Player 2
        User u2 = createUser("Player Two", "p2_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand + 1));
        UserRole ur2 = userRoleRepository.save(new UserRole(null, u2, playerRole));
        Player p2 = new Player();
        p2.setUser(u2);
        p2.setName(u2.getName());
        p2.setEmail(u2.getEmail());
        p2.setPhone(u2.getPhone());
        p2.setLocality("South Zone");
        p2.setSkillLevel("ADVANCED");
        p2.setPreferredSports("Cricket");
        p2.setStatus(UserStatus.ACTIVE);
        p2 = playerRepository.save(p2);
        createdPlayerIds.add(p2.getPlayerId());
        player2UserId = u2.getUserId();
        player2Token = jwtUtil.generateToken(new CustomUserDetails(u2, List.of(ur2)));

        // 3. Admin
        User uAdmin = createUser("Admin User", "admin_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand + 2));
        UserRole urAdmin = userRoleRepository.save(new UserRole(null, uAdmin, adminRole));
        adminToken = jwtUtil.generateToken(new CustomUserDetails(uAdmin, List.of(urAdmin)));

        // 4. Owner
        User uOwner = createUser("Owner User", "owner_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand + 3));
        UserRole urOwner = userRoleRepository.save(new UserRole(null, uOwner, ownerRole));
        ownerToken = jwtUtil.generateToken(new CustomUserDetails(uOwner, List.of(urOwner)));

        // 5. Manager
        User uMgr = createUser("Mgr User", "mgr_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand + 4));
        UserRole urMgr = userRoleRepository.save(new UserRole(null, uMgr, managerRole));
        managerToken = jwtUtil.generateToken(new CustomUserDetails(uMgr, List.of(urMgr)));

        // 6. Coach
        User uCoach = createUser("Coach User", "coach_" + ts + "_" + rand + "@test.com", "9" + String.format("%09d", rand + 5));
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
        for (String pid : createdPlayerIds) {
            playerRepository.deleteById(pid);
        }
        for (String uid : createdUserIds) {
            userRoleRepository.findByUserUserId(uid).forEach(userRoleRepository::delete);
            userRepository.deleteById(uid);
        }
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("P-AUTH-1: PLAYER accessing own userId -> 200 OK with PlayerResponseDTO")
    void playerAccessOwnProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId)
                        .header("Authorization", "Bearer " + player1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(player1UserId))
                .andExpect(jsonPath("$.name").value("Player One"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.skillLevel").value("INTERMEDIATE"));
    }

    @Test
    @DisplayName("P-AUTH-2: PLAYER accessing another user's userId -> 403 FORBIDDEN (IDOR Protection)")
    void playerAccessAnotherPlayerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player2UserId)
                        .header("Authorization", "Bearer " + player1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P-AUTH-3: ADMIN accessing any player userId -> 200 OK")
    void adminAccessPlayerProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(player1UserId))
                .andExpect(jsonPath("$.name").value("Player One"));
    }

    @Test
    @DisplayName("P-AUTH-4: OWNER accessing player userId -> 403 FORBIDDEN")
    void ownerAccessPlayerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P-AUTH-5: MANAGER accessing player userId -> 403 FORBIDDEN")
    void managerAccessPlayerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P-AUTH-6: COACH accessing player userId -> 403 FORBIDDEN")
    void coachAccessPlayerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId)
                        .header("Authorization", "Bearer " + coachToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P-AUTH-7: Unauthenticated access to player profile -> 401 UNAUTHORIZED")
    void unauthenticatedAccessPlayerProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/players/user/" + player1UserId))
                .andExpect(status().isUnauthorized());
    }
}
