import openpyxl

wb = openpyxl.load_workbook('tracker.xlsx')
ws = wb['Phase 66C Objectives']

updates = {
    'P6-21': (
        'PASS',
        "Verified checkout entry from both My Bookings ('Pay Now' button on PENDING reservations) and Facility View ('Proceed to Checkout' button on real booking confirmation card). Opens real mock-checkout-modal with authoritative bookingId and totalAmount. Screenshots: 14_checkout_modal_entry.png, 19_facility_view_checkout_success.png. Unit tests: MockCheckoutModalSpec, FacilityViewSpec, MyBookingsSpec."
    ),
    'P6-22': (
        'PASS',
        "Verified contract compliance: MockCheckoutRequestDTO carries bookingId, amount, and paymentMethod (UPI, CARD, NET_BANKING, WALLET). Backend MockGatewayController and MockGatewayServiceImpl validate booking existence, enforce amount consistency with authoritative booking record, and return structured MockCheckoutResponseDTO and PaymentResponseDTO. Unit test: Phase6Subphase6CTest.testCreateOrderSuccess, testSupportedPaymentMethods."
    ),
    'P6-23': (
        'PASS',
        "Frontend MockCheckoutModal queries real backend endpoint GET /api/mock-gateway/payment-methods to dynamically load supported methods ['UPI', 'CARD', 'NET_BANKING', 'WALLET']. No unsupported payment methods invented. Screenshot: 14_checkout_modal_entry.png. Unit test: MockCheckoutModalSpec 'should load supported payment methods from backend'."
    ),
    'P6-24': (
        'PASS',
        "Simulated successful checkout via POST /api/mock-gateway/checkout with simulateFailure=false updates mock_order to SUCCESS and payments record to SUCCESS. Backend PaymentServiceImpl.markPaymentSuccess authoritatively transitions booking to CONFIRMED. UI reflects confirmed state and displays payment receipt with transaction reference. Screenshot: 17_payment_success_confirmed.png, 19_facility_view_checkout_success.png. Test: Phase6Subphase6CTest.testCheckoutSuccessConfirmsBooking."
    ),
    'P6-25': (
        'PASS',
        "Simulated failure checkout via POST /api/mock-gateway/checkout with simulateFailure=true updates mock_order to FAILED and payments record to FAILED. Crucially, booking remains in safe PENDING state without false confirmation. UI alerts user of payment failure and preserves slot reservation. Screenshot: 16_payment_failure_recovery.png. Test: Phase6Subphase6CTest.testCheckoutFailurePreservesPendingBooking."
    ),
    'P6-26': (
        'PASS',
        "User can safely cancel checkout modal; calls POST /api/mock-gateway/cancel-order/{orderId} updating order to CANCELLED. Booking remains PENDING and accessible in My Bookings for later checkout. Screenshot: 15_payment_cancellation_safe.png. Test: Phase6Subphase6CTest.testCancelOrderPreservesPendingBooking."
    ),
    'P6-27': (
        'PASS',
        "Retrying checkout after failure creates a new mock order and payment record without duplicate success records. Repeated checkout on already SUCCESS order returns existing payment idempotently. Backend idempotency verified in MockGatewayServiceImpl and confirmed in direct MySQL verification. Test: Phase6Subphase6CTest.testIdempotentCheckoutForSameOrder."
    ),
    'P6-28': (
        'PASS',
        "Player My Bookings table updates authoritatively to show status CONFIRMED with action button changed from 'Pay Now' to 'Receipt'. Clicking 'Receipt' opens authoritative payment receipt dialog with Payment ID, Transaction Reference, and Amount. Screenshot: 18_my_bookings_confirmed_receipt.png. Unit tests: MyBookingsSpec."
    ),
    'P6-29': (
        'PASS',
        "Modal provides actionable recovery options upon failure or error, allowing player to switch payment methods (UPI, CARD, NET_BANKING, WALLET) and click 'Retry Payment' without leaving the flow or losing booking reservation. Screenshot: 16_payment_failure_recovery.png. Test: Phase6Subphase6CTest.testRetryAfterFailure."
    ),
    'P6-30': (
        'PASS',
        "End-to-end 6C mock payment flow fully verified on real stack (Angular port 4200 -> Spring Boot port 8080 -> MySQL port 3306). Direct database queries confirm consistent records across mock_order, payments, and booking tables. No external payment provider or fake sandbox introduced. 7/7 unit tests PASS in Phase6Subphase6CTest, 6/6 unit tests PASS in MockCheckoutModalSpec, 7/7 real-stack CDP assertions PASS."
    )
}

for row in ws.iter_rows(min_row=2):
    obj_id = row[1].value
    if obj_id in updates:
        status, evidence = updates[obj_id]
        row[4].value = status
        row[5].value = evidence
        print(f"Updated {obj_id}: {status}")

wb.save('tracker.xlsx')
print("Successfully saved tracker.xlsx")
