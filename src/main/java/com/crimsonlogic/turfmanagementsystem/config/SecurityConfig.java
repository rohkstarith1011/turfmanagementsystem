package com.crimsonlogic.turfmanagementsystem.config;

import com.crimsonlogic.turfmanagementsystem.security.JwtAccessDeniedHandler;
import com.crimsonlogic.turfmanagementsystem.security.JwtAuthenticationEntryPoint;
import com.crimsonlogic.turfmanagementsystem.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final JwtAuthenticationEntryPoint jwtAuthEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          JwtAuthenticationEntryPoint jwtAuthEntryPoint,
                          JwtAccessDeniedHandler jwtAccessDeniedHandler) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.jwtAuthEntryPoint = jwtAuthEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

      
            http
    .csrf(csrf -> csrf.disable())
    .cors(cors -> cors.configurationSource(corsConfigurationSource()))
    .exceptionHandling(exception -> exception
                .authenticationEntryPoint(jwtAuthEntryPoint)
                .accessDeniedHandler(jwtAccessDeniedHandler)
            )
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/users").permitAll() // Registration
                
                // Public facility discovery (specific paths only)
                .requestMatchers(HttpMethod.GET, "/api/facilities/pending").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/facilities/owner/*").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/facilities/manager/*").hasAnyRole("MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/facilities", "/api/facilities/*",
                        "/api/facilities/name/*", "/api/facilities/city/*",
                        "/api/facilities/state/*", "/api/facilities/locality/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/facilities/*/images", "/api/facilities/images/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/sports/**", "/api/amenities/**").permitAll()
                
                // Dashboards
                .requestMatchers("/api/admin-dashboard/**").hasRole("ADMIN")
                .requestMatchers("/api/turf-owner-dashboard/**").hasAnyRole("OWNER", "ADMIN")
                
                // User & Roles
                .requestMatchers(HttpMethod.GET, "/api/users", "/api/users/").hasRole("ADMIN")
                .requestMatchers("/api/users/**").hasAnyRole("ADMIN", "PLAYER", "OWNER", "MANAGER", "COACH")
                .requestMatchers("/api/user-roles/**").hasRole("ADMIN")
                .requestMatchers("/api/admins/**").hasRole("ADMIN")
                
                // Sports/Amenities admin mutation (POST, PUT, PATCH)
                .requestMatchers(HttpMethod.POST, "/api/sports/**", "/api/amenities/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/sports/**", "/api/amenities/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/sports/**", "/api/amenities/**").hasRole("ADMIN")
                
                // Owner/Facility mgmt
                .requestMatchers(HttpMethod.GET, "/api/turf-owners/user/*").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers("/api/turf-owners/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/facilities/*/approve").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/facilities/*/reject").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/facilities/*/deactivate").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/facilities/*/images").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/facilities/images/*/primary").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/facilities/images/*").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/facilities/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/facilities/**").hasAnyRole("OWNER", "ADMIN")
                
                // Playing areas, turf-sports, turf-amenities (owner-managed resources)
                .requestMatchers(HttpMethod.GET, "/api/playing-areas/**").hasAnyRole("OWNER", "ADMIN", "PLAYER", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/playing-areas/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/playing-areas/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/playing-areas/**").hasAnyRole("OWNER", "ADMIN")
                
                .requestMatchers(HttpMethod.GET, "/api/turf-sports/**").hasAnyRole("OWNER", "ADMIN", "PLAYER", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/turf-sports/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/turf-sports/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/turf-sports/**").hasAnyRole("OWNER", "ADMIN")
                
                .requestMatchers(HttpMethod.GET, "/api/turf-amenities/**").hasAnyRole("OWNER", "ADMIN", "PLAYER", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/turf-amenities/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/turf-amenities/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/turf-amenities/**").hasAnyRole("OWNER", "ADMIN")
                
                // Slot blocks (owner + manager)
                .requestMatchers("/api/slot-blocks/**").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers("/api/slots/**").hasAnyRole("OWNER", "PLAYER", "MANAGER", "ADMIN")
                
                // Turf Managers
                .requestMatchers("/api/turf-managers/**").hasAnyRole("MANAGER", "ADMIN")
                
                // Coach & Coaching Classes
                .requestMatchers(HttpMethod.GET, "/api/coaches/user/*").hasAnyRole("COACH", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/coaches/**", "/api/coaching-classes/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/coaches/**", "/api/coaching-classes/**").hasAnyRole("COACH", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/coaches/**", "/api/coaching-classes/**").hasAnyRole("COACH", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/coaches/**", "/api/coaching-classes/**").hasAnyRole("COACH", "ADMIN")
                .requestMatchers("/api/coaching-class-registrations/**").hasAnyRole("PLAYER", "COACH", "ADMIN")
                
                // Bookings (creation & rescheduling strictly PLAYER or ADMIN; completion/no-show OWNER, MANAGER, ADMIN; reading/cancelling authorized accordingly)
                .requestMatchers(HttpMethod.POST, "/api/bookings").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/bookings/*/reschedule").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/bookings/*/complete").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/bookings/*/no-show").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers("/api/bookings/**").hasAnyRole("PLAYER", "OWNER", "MANAGER", "ADMIN")

                // Payments (creation strictly PLAYER or ADMIN; viewing for OWNER, MANAGER, ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/payments").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers("/api/payments/**").hasAnyRole("PLAYER", "OWNER", "MANAGER", "ADMIN")
                .requestMatchers("/api/mock-gateway/**").hasAnyRole("PLAYER", "ADMIN")

                // Reviews (submitting strictly PLAYER or ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/reviews/**").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers("/api/reviews/**").hasAnyRole("PLAYER", "OWNER", "MANAGER", "ADMIN")
                
                // Teams and Notifications
                .requestMatchers("/api/teams/**", "/api/team-players/**").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers("/api/notifications/**").authenticated()
                .requestMatchers("/api/audit-logs/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/notification-requests", "/api/notification-requests/").hasRole("ADMIN")
                .requestMatchers("/api/notification-requests/**").hasAnyRole("PLAYER", "COACH", "ADMIN")
                
                // Players
                .requestMatchers("/api/players/**").hasAnyRole("PLAYER", "ADMIN")

                // Cancellation Policies
                .requestMatchers(HttpMethod.GET, "/api/cancellation-policies/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/cancellation-policies/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/cancellation-policies/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/cancellation-policies/**").hasAnyRole("OWNER", "ADMIN")

                // AI Recommendations, Demand Forecast & Dynamic Pricing
                .requestMatchers("/api/ai/recommendations/**").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers("/api/ai/forecast/**").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers("/api/ai/pricing/**").hasAnyRole("OWNER", "MANAGER", "ADMIN")
                .requestMatchers("/api/ai/**").authenticated()
                
                .anyRequest().authenticated()
            );

        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setExposedHeaders(List.of("Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}