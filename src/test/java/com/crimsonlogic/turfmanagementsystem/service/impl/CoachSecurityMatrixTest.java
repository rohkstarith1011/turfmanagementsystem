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
public class CoachSecurityMatrixTest {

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
    private CoachRepository coachRepository;

    @Autowired
    private TurfSportRepository turfSportRepository;

    @Autowired
    private SportRepository sportRepository;

    @Autowired
    private FacilityRepository facilityRepository;

    private MockMvc mockMvc;

    private String coach1Token;
    private String coach1UserId;
    private String coach2Token;
    private String coach2UserId;
    private String adminToken;
    private String playerToken;
    private String ownerToken;
    private String managerToken;

    private final List<String> createdUserIds = new ArrayList<>();
    private final List<String> createdCoachIds = new ArrayList<>();
    private String createdTurfSportId;
    private String createdFacilityId;
    private String createdSportId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        long ts = System.currentTimeMillis();
        int rand = new Random().nextInt(1000000);

        Role coachRole = roleRepository.findByRoleName("COACH")
                .orElseGet(() -> roleRepository.save(new Role(null, "COACH")));
        Role adminRole = roleRepository.findByRoleName("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role(null, "ADMIN")));
        Role playerRole = roleRepository.findByRoleName("PLAYER")
                .orElseGet(() -> roleRepository.save(new Role(null, "PLAYER")));
        Role ownerRole = roleRepository.findByRoleName("OWNER")
                .orElseGet(() -> roleRepository.save(new Role(null, "OWNER")));
        Role managerRole = roleRepository.findByRoleName("MANAGER")
                .orElseGet(() -> roleRepository.save(new Role(null, "MANAGER")));

        TurfSport tsEntity = turfSportRepository.findAll().stream().findFirst().orElse(null);
        if (tsEntity == null) {
            Sport sport = sportRepository.save(new Sport(null, "Football_" + ts, "Football sport", "ACTIVE"));
            createdSportId = sport.getSportId();

            Facility fac = new Facility();
            fac.setName("Test Arena " + ts);
            fac.setAddress("Street 1");
            fac.setCity("Metropolis");
            fac.setState("State");
            fac.setLocality("Downtown");
            fac.setStatus("ACTIVE");
            fac = facilityRepository.save(fac);
            createdFacilityId = fac.getFacilityId();

            tsEntity = new TurfSport();
            tsEntity.setFacility(fac);
            tsEntity.setSport(sport);
            tsEntity.setStatus("ACTIVE");
            tsEntity = turfSportRepository.save(tsEntity);
            createdTurfSportId = tsEntity.getTurfSportId();
        }

        // 1. Coach 1
        User u1 = createUser("Coach One", "c1_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand));
        UserRole ur1 = userRoleRepository.save(new UserRole(null, u1, coachRole));
        Coach c1 = new Coach();
        c1.setUser(u1);
        c1.setName(u1.getName());
        c1.setEmail(u1.getEmail());
        c1.setPhone(u1.getPhone());
        c1.setStatus(UserStatus.ACTIVE);
        c1.setSpecialization("Football");
        c1.setTurfSport(tsEntity);
        c1 = coachRepository.save(c1);
        createdCoachIds.add(c1.getCoachId());
        coach1UserId = u1.getUserId();
        coach1Token = jwtUtil.generateToken(new CustomUserDetails(u1, List.of(ur1)));

        // 2. Coach 2
        User u2 = createUser("Coach Two", "c2_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand + 1));
        UserRole ur2 = userRoleRepository.save(new UserRole(null, u2, coachRole));
        Coach c2 = new Coach();
        c2.setUser(u2);
        c2.setName(u2.getName());
        c2.setEmail(u2.getEmail());
        c2.setPhone(u2.getPhone());
        c2.setStatus(UserStatus.ACTIVE);
        c2.setSpecialization("Cricket");
        c2.setTurfSport(tsEntity);
        c2 = coachRepository.save(c2);
        createdCoachIds.add(c2.getCoachId());
        coach2UserId = u2.getUserId();
        coach2Token = jwtUtil.generateToken(new CustomUserDetails(u2, List.of(ur2)));

        // 3. Admin
        User uAdmin = createUser("Admin User", "adm_c_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand + 2));
        UserRole urAdmin = userRoleRepository.save(new UserRole(null, uAdmin, adminRole));
        adminToken = jwtUtil.generateToken(new CustomUserDetails(uAdmin, List.of(urAdmin)));

        // 4. Player
        User uPlayer = createUser("Player User", "ply_c_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand + 3));
        UserRole urPlayer = userRoleRepository.save(new UserRole(null, uPlayer, playerRole));
        playerToken = jwtUtil.generateToken(new CustomUserDetails(uPlayer, List.of(urPlayer)));

        // 5. Owner
        User uOwner = createUser("Owner User", "own_c_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand + 4));
        UserRole urOwner = userRoleRepository.save(new UserRole(null, uOwner, ownerRole));
        ownerToken = jwtUtil.generateToken(new CustomUserDetails(uOwner, List.of(urOwner)));

        // 6. Manager
        User uMgr = createUser("Mgr User", "mgr_c_" + ts + "_" + rand + "@test.com", "7" + String.format("%09d", rand + 5));
        UserRole urMgr = userRoleRepository.save(new UserRole(null, uMgr, managerRole));
        managerToken = jwtUtil.generateToken(new CustomUserDetails(uMgr, List.of(urMgr)));
    }

    private User createUser(String name, String email, String phone) {
        User u = new User(null, name, email, phone, UserStatus.ACTIVE, "Pass@12345");
        u = userRepository.save(u);
        createdUserIds.add(u.getUserId());
        return u;
    }

    @AfterEach
    void tearDown() {
        for (String cid : createdCoachIds) {
            coachRepository.deleteById(cid);
        }
        if (createdTurfSportId != null) {
            turfSportRepository.deleteById(createdTurfSportId);
        }
        if (createdFacilityId != null) {
            facilityRepository.deleteById(createdFacilityId);
        }
        if (createdSportId != null) {
            sportRepository.deleteById(createdSportId);
        }
        for (String uid : createdUserIds) {
            userRoleRepository.findByUserUserId(uid).forEach(userRoleRepository::delete);
            userRepository.deleteById(uid);
        }
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("C-AUTH-1: COACH accessing own userId -> 200 OK with CoachResponseDTO")
    void coachAccessOwnProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId)
                        .header("Authorization", "Bearer " + coach1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(coach1UserId))
                .andExpect(jsonPath("$.name").value("Coach One"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.specialization").value("Football"));
    }

    @Test
    @DisplayName("C-AUTH-2: COACH accessing another coach's userId -> 403 FORBIDDEN (IDOR Protection)")
    void coachAccessAnotherCoachProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach2UserId)
                        .header("Authorization", "Bearer " + coach1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("C-AUTH-3: ADMIN accessing any coach userId -> 200 OK")
    void adminAccessCoachProfile_Allowed() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(coach1UserId))
                .andExpect(jsonPath("$.name").value("Coach One"));
    }

    @Test
    @DisplayName("C-AUTH-4: PLAYER accessing coach userId -> 403 FORBIDDEN")
    void playerAccessCoachProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId)
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("C-AUTH-5: OWNER accessing coach userId -> 403 FORBIDDEN")
    void ownerAccessCoachProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("C-AUTH-6: MANAGER accessing coach userId -> 403 FORBIDDEN")
    void managerAccessCoachProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("C-AUTH-7: Unauthenticated access to coach profile -> 401 UNAUTHORIZED")
    void unauthenticatedAccessCoachProfile_Denied() throws Exception {
        mockMvc.perform(get("/api/coaches/user/" + coach1UserId))
                .andExpect(status().isUnauthorized());
    }
}
