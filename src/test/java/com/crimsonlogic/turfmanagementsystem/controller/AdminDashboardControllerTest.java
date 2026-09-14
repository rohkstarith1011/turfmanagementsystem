package com.crimsonlogic.turfmanagementsystem.controller;

import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.AdminDashboardResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.FacilityPerformanceDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.OwnerPerformanceDTO;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IAdminDashboardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDashboardControllerTest {

    @Mock
    private IAdminDashboardService dashboardService;

    @InjectMocks
    private AdminDashboardController adminDashboardController;

    private AdminDashboardResponseDTO mockResponseDTO;

    @BeforeEach
    void setUp() {
        OwnerPerformanceDTO ownerPerf = new OwnerPerformanceDTO("John Owner", "Green Field", 25L, 5000.0);
        FacilityPerformanceDTO facPerf = new FacilityPerformanceDTO("Green Field", "Bangalore", 25L, 5000.0, 4.7);

        mockResponseDTO = new AdminDashboardResponseDTO(
                100L,
                20L,
                15L,
                150L,
                35000.0,
                5L,
                List.of("Bangalore", "Mumbai"),
                List.of("Football", "Badminton"),
                List.of("18:00 - 19:00", "19:00 - 20:00"),
                65.5,
                List.of(ownerPerf),
                List.of(facPerf)
        );
    }

    @Test
    void getDashboard_success() {
        when(dashboardService.getDashboard()).thenReturn(mockResponseDTO);

        ResponseEntity<AdminDashboardResponseDTO> response = adminDashboardController.getDashboard();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(100L, response.getBody().getTotalUsers());
        assertEquals(20L, response.getBody().getTotalTurfs());
        assertEquals(15L, response.getBody().getActiveTurfs());
        assertEquals(150L, response.getBody().getTotalBookings());
        assertEquals(35000.0, response.getBody().getRevenue());
        assertEquals(5L, response.getBody().getCancellations());
        assertEquals(65.5, response.getBody().getOccupancyRate());
        assertEquals(2, response.getBody().getPopularLocations().size());
        assertEquals(2, response.getBody().getPopularSports().size());
        assertEquals(2, response.getBody().getPeakBookingHours().size());
        assertEquals(1, response.getBody().getOwnerPerformance().size());
        assertEquals(1, response.getBody().getFacilityPerformance().size());

        verify(dashboardService, times(1)).getDashboard();
    }
}
