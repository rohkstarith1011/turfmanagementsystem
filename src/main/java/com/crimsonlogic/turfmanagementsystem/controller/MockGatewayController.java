package com.crimsonlogic.turfmanagementsystem.controller;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockOrderRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.MockOrderResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IMockGatewayService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mock-gateway")
public class MockGatewayController {

    private final IMockGatewayService mockGatewayService;

    public MockGatewayController(IMockGatewayService mockGatewayService) {
        this.mockGatewayService = mockGatewayService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<MockOrderResponseDTO> createOrder(@Valid @RequestBody MockOrderRequestDTO requestDTO) {
        return ResponseEntity.ok(mockGatewayService.createOrder(requestDTO));
    }

    @PostMapping("/checkout")
    public ResponseEntity<PaymentResponseDTO> processCheckout(@Valid @RequestBody MockCheckoutRequestDTO requestDTO) {
        return ResponseEntity.ok(mockGatewayService.processCheckout(requestDTO));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<MockOrderResponseDTO> getOrderById(@PathVariable String orderId) {
        return ResponseEntity.ok(mockGatewayService.getOrderById(orderId));
    }

    @GetMapping("/payment-methods")
    public ResponseEntity<java.util.List<String>> getSupportedPaymentMethods() {
        return ResponseEntity.ok(mockGatewayService.getSupportedPaymentMethods());
    }
}
