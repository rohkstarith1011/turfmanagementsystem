package com.crimsonlogic.turfmanagementsystem.service.interfaces;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockCheckoutRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.MockOrderRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.MockOrderResponseDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.PaymentResponseDTO;

public interface IMockGatewayService {
    MockOrderResponseDTO createOrder(MockOrderRequestDTO requestDTO);
    PaymentResponseDTO processCheckout(MockCheckoutRequestDTO requestDTO);
    MockOrderResponseDTO getOrderById(String orderId);
    java.util.List<String> getSupportedPaymentMethods();
}
