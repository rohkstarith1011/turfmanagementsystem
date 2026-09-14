import { Component, OnInit } from '@angular/core';
import { Booking } from '../../../services/booking';
import { Auth } from '../../../services/auth';
import { PaymentService } from '../../../services/payment';
import { PlayerService } from '../../../services/player';
import { Slot } from '../../../services/slot';
import { CancellationPolicyService } from '../../../services/cancellation-policy';
import {
  BookingResponseDTO,
  CancellationResponseDTO,
  RescheduleBookingRequestDTO
} from '../../../models/booking.model';
import { PaymentResponseDTO } from '../../../models/payment.model';
import { CancellationPolicyResponseDTO } from '../../../models/cancellation-policy.model';
import { SlotResponseDTO } from '../../../models/slot.model';

@Component({
  selector: 'app-my-bookings',
  templateUrl: './my-bookings.html',
  styleUrls: ['./my-bookings.css'],
  standalone: false
})
export class MyBookings implements OnInit {
  bookings: BookingResponseDTO[] = [];
  loading = true;
  error = '';

  // Checkout modal state (Phase 6 6C)
  showCheckoutModal = false;
  selectedBookingForCheckout: BookingResponseDTO | null = null;

  // Receipt modal state (Phase 6 6C)
  showReceiptModal = false;
  receiptBooking: BookingResponseDTO | null = null;
  receiptPayments: PaymentResponseDTO[] = [];
  loadingReceipt = false;
  receiptError = '';

  // Booking detail modal state (Phase 6 6D - P6-32)
  showDetailModal = false;
  detailBooking: BookingResponseDTO | null = null;
  detailPayments: PaymentResponseDTO[] = [];
  loadingDetail = false;

  // Filter and search state (Phase 6 6D - P6-31)
  selectedStatusFilter = 'ALL';
  searchQuery = '';

  // Cancellation modal state (Phase 6 6E - P6-41..P6-44)
  showCancelModal = false;
  bookingToCancel: BookingResponseDTO | null = null;
  cancellationPolicy: CancellationPolicyResponseDTO | null = null;
  loadingPolicy = false;
  cancelReason = 'Personal schedule conflict';
  cancelling = false;
  cancelError = '';
  cancelSuccess = false;
  cancelResult: CancellationResponseDTO | null = null;

  // Reschedule modal state (Phase 6 6E - P6-45..P6-48)
  showRescheduleModal = false;
  bookingToReschedule: BookingResponseDTO | null = null;
  rescheduleDate = '';
  rescheduleStartTime = '';
  rescheduleEndTime = '';
  rescheduleSlots: SlotResponseDTO[] = [];
  selectedRescheduleSlotId = '';
  loadingRescheduleSlots = false;
  rescheduling = false;
  rescheduleError = '';
  rescheduleSuccess = false;
  rescheduleResult: BookingResponseDTO | null = null;

  // Standard cancellation reason presets
  cancellationReasons = [
    'Personal schedule conflict',
    'Illness / Medical reason',
    'Inclement weather conditions',
    'Duplicate booking placed in error',
    'Other personal reason'
  ];

  constructor(
    private bookingService: Booking,
    private authService: Auth,
    private paymentService: PaymentService,
    private playerService: PlayerService,
    private slotService: Slot,
    private cancellationPolicyService: CancellationPolicyService
  ) {}

  ngOnInit(): void {
    this.loadBookings();
  }

  loadBookings(): void {
    const user = this.authService.currentUserValue;
    if (!user || !user.userId) {
      this.error = 'You must be logged in to view your bookings.';
      this.loading = false;
      return;
    }

    this.loading = true;
    this.playerService.getPlayerByUserId(user.userId).subscribe({
      next: (player) => {
        if (!player || !player.playerId) {
          this.error = 'Player profile could not be verified.';
          this.loading = false;
          return;
        }

        this.bookingService.getPlayerBookings(player.playerId).subscribe({
          next: (data) => {
            this.bookings = data || [];
            this.loading = false;
          },
          error: (err) => {
            console.error(err);
            this.error = 'Failed to load bookings. Please try again later.';
            this.loading = false;
          }
        });
      },
      error: (err) => {
        console.error('Failed to resolve player profile', err);
        this.error = 'Failed to resolve player identity.';
        this.loading = false;
      }
    });
  }

  get filteredBookings(): BookingResponseDTO[] {
    return this.bookings.filter(b => {
      const matchesStatus = this.selectedStatusFilter === 'ALL' || b.status === this.selectedStatusFilter;
      const matchesSearch = !this.searchQuery.trim() ||
        b.bookingId.toLowerCase().includes(this.searchQuery.trim().toLowerCase()) ||
        b.bookingDate.toString().includes(this.searchQuery.trim());
      return matchesStatus && matchesSearch;
    });
  }

  setStatusFilter(status: string): void {
    this.selectedStatusFilter = status;
  }

  // P6-32: Open authoritative booking detail modal
  openBookingDetail(booking: BookingResponseDTO): void {
    this.detailBooking = booking;
    this.showDetailModal = true;
    this.loadingDetail = true;
    this.detailPayments = [];

    this.paymentService.getPaymentByBooking(booking.bookingId).subscribe({
      next: (payments) => {
        this.detailPayments = payments || [];
        this.loadingDetail = false;
      },
      error: () => {
        this.detailPayments = [];
        this.loadingDetail = false;
      }
    });
  }

  closeBookingDetail(): void {
    this.showDetailModal = false;
    this.detailBooking = null;
    this.detailPayments = [];
  }

  openCheckout(booking: BookingResponseDTO): void {
    this.selectedBookingForCheckout = booking;
    this.showCheckoutModal = true;
  }

  onPaymentCompleted(payment: PaymentResponseDTO): void {
    this.loadBookings();
    if (this.showDetailModal && this.detailBooking) {
      this.openBookingDetail(this.detailBooking);
    }
  }

  onCheckoutClosed(): void {
    this.showCheckoutModal = false;
    this.selectedBookingForCheckout = null;
  }

  viewReceipt(booking: BookingResponseDTO): void {
    this.receiptBooking = booking;
    this.showReceiptModal = true;
    this.loadingReceipt = true;
    this.receiptError = '';
    this.receiptPayments = [];

    this.paymentService.getPaymentByBooking(booking.bookingId).subscribe({
      next: (payments) => {
        this.receiptPayments = payments || [];
        this.loadingReceipt = false;
      },
      error: (err) => {
        console.error('Failed to load payment receipt', err);
        this.receiptError = 'Could not load payment receipt details.';
        this.loadingReceipt = false;
      }
    });
  }

  closeReceipt(): void {
    this.showReceiptModal = false;
    this.receiptBooking = null;
    this.receiptPayments = [];
    this.receiptError = '';
  }

  // ==========================================
  // PHASE 6E: CANCELLATION (P6-41..P6-44)
  // ==========================================

  isCancellable(booking: BookingResponseDTO): boolean {
    if (!booking) return false;
    const cancellableStatuses = ['CONFIRMED', 'PENDING', 'RESCHEDULED'];
    if (!cancellableStatuses.includes(booking.status)) return false;
    try {
      const bookingDateTime = new Date(`${booking.bookingDate}T${booking.startTime}`);
      return bookingDateTime.getTime() > Date.now();
    } catch {
      return true;
    }
  }

  openCancelModal(booking: BookingResponseDTO): void {
    this.bookingToCancel = booking;
    this.showCancelModal = true;
    this.cancelReason = 'Personal schedule conflict';
    this.cancelError = '';
    this.cancelSuccess = false;
    this.cancelResult = null;
    this.cancellationPolicy = null;
    this.loadingPolicy = true;

    const facilityId = booking.facilityId || 'FAC909967';
    this.cancellationPolicyService.getPolicyByFacility(facilityId).subscribe({
      next: (policy) => {
        this.cancellationPolicy = policy;
        this.loadingPolicy = false;
      },
      error: (err) => {
        console.warn('Could not load specific facility cancellation policy, fallback applied', err);
        this.loadingPolicy = false;
      }
    });
  }

  closeCancelModal(): void {
    this.showCancelModal = false;
    this.bookingToCancel = null;
    this.cancelError = '';
    this.cancelSuccess = false;
    this.cancelResult = null;
    this.cancellationPolicy = null;
  }

  get estimatedRefund(): { percentage: number; amount: number; tierText: string } {
    if (!this.bookingToCancel) {
      return { percentage: 0, amount: 0, tierText: 'N/A' };
    }
    const policy = this.cancellationPolicy;
    if (!policy) {
      return { percentage: 0, amount: 0, tierText: 'Standard Policy' };
    }
    try {
      const bookingDateTime = new Date(`${this.bookingToCancel.bookingDate}T${this.bookingToCancel.startTime}`);
      const now = new Date();
      const diffHours = (bookingDateTime.getTime() - now.getTime()) / (1000 * 60 * 60);

      let percentage = policy.minimumRefundPercentage ?? 0;
      let tierText = `< ${policy.limitedRefundHours}h before start (${percentage}% refund)`;

      if (diffHours >= policy.fullRefundHours) {
        percentage = policy.fullRefundPercentage;
        tierText = `≥ ${policy.fullRefundHours}h before start (${percentage}% refund)`;
      } else if (diffHours >= policy.partialRefundHours) {
        percentage = policy.partialRefundPercentage;
        tierText = `≥ ${policy.partialRefundHours}h before start (${percentage}% refund)`;
      } else if (diffHours >= policy.limitedRefundHours) {
        percentage = policy.limitedRefundPercentage;
        tierText = `≥ ${policy.limitedRefundHours}h before start (${percentage}% refund)`;
      }

      const amount = (this.bookingToCancel.totalAmount * percentage) / 100;
      return { percentage, amount, tierText };
    } catch {
      return { percentage: 0, amount: 0, tierText: 'Standard Assessment' };
    }
  }

  executeCancel(): void {
    if (!this.bookingToCancel) return;
    this.cancelling = true;
    this.cancelError = '';

    this.bookingService.cancelBooking(this.bookingToCancel.bookingId, this.cancelReason).subscribe({
      next: (res) => {
        this.cancelling = false;
        this.cancelSuccess = true;
        this.cancelResult = res;
        this.loadBookings();
        if (this.showDetailModal && this.detailBooking && this.bookingToCancel && this.detailBooking.bookingId === this.bookingToCancel.bookingId) {
          this.detailBooking.status = 'CANCELLED';
        }
      },
      error: (err) => {
        this.cancelling = false;
        console.error('Cancellation failed', err);
        const errMsg = err.error?.message || err.error || err.message || 'Failed to cancel booking.';
        this.cancelError = errMsg;
      }
    });
  }

  // ==========================================
  // PHASE 6E: RESCHEDULE (P6-45..P6-48)
  // ==========================================

  isReschedulable(booking: BookingResponseDTO): boolean {
    if (!booking) return false;
    const reschedulableStatuses = ['CONFIRMED', 'PENDING', 'RESCHEDULED'];
    if (!reschedulableStatuses.includes(booking.status)) return false;
    try {
      const bookingDateTime = new Date(`${booking.bookingDate}T${booking.startTime}`);
      return bookingDateTime.getTime() > Date.now();
    } catch {
      return true;
    }
  }

  openRescheduleModal(booking: BookingResponseDTO): void {
    this.bookingToReschedule = booking;
    this.showRescheduleModal = true;
    this.rescheduleError = '';
    this.rescheduleSuccess = false;
    this.rescheduleResult = null;
    this.selectedRescheduleSlotId = '';

    // Default to tomorrow's date or future date
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    this.rescheduleDate = tomorrow.toISOString().split('T')[0];

    this.rescheduleStartTime = booking.startTime ? booking.startTime.slice(0, 5) : '10:00';
    this.rescheduleEndTime = booking.endTime ? booking.endTime.slice(0, 5) : '11:30';

    this.loadRescheduleSlots();
  }

  closeRescheduleModal(): void {
    this.showRescheduleModal = false;
    this.bookingToReschedule = null;
    this.rescheduleError = '';
    this.rescheduleSuccess = false;
    this.rescheduleResult = null;
    this.rescheduleSlots = [];
    this.selectedRescheduleSlotId = '';
  }

  onRescheduleDateChange(): void {
    this.loadRescheduleSlots();
  }

  loadRescheduleSlots(): void {
    if (!this.bookingToReschedule || !this.rescheduleDate) return;
    const playingAreaId = this.bookingToReschedule.playingAreaId || 'PLA932940';
    this.loadingRescheduleSlots = true;
    this.rescheduleSlots = [];

    this.slotService.getSlotsByPlayingAreaAndDate(playingAreaId, this.rescheduleDate).subscribe({
      next: (slots) => {
        this.rescheduleSlots = (slots || []).filter(s => s.status === 'AVAILABLE' || s.status === 'ACTIVE');
        this.loadingRescheduleSlots = false;
      },
      error: (err) => {
        console.warn('Could not load slots for playing area and date', err);
        this.rescheduleSlots = [];
        this.loadingRescheduleSlots = false;
      }
    });
  }

  selectSlotForReschedule(slot: SlotResponseDTO): void {
    this.selectedRescheduleSlotId = slot.slotId;
    this.rescheduleStartTime = slot.startTime.slice(0, 5);
    this.rescheduleEndTime = slot.endTime.slice(0, 5);
  }

  executeReschedule(): void {
    if (!this.bookingToReschedule) return;
    this.rescheduling = true;
    this.rescheduleError = '';

    // Validate date and time inputs
    if (!this.rescheduleDate) {
      this.rescheduleError = 'Please choose a destination date.';
      this.rescheduling = false;
      return;
    }
    if (!this.rescheduleStartTime || !this.rescheduleEndTime) {
      this.rescheduleError = 'Please specify both start and end times.';
      this.rescheduling = false;
      return;
    }

    // Guardrail 3: Past-time validation
    const todayStr = new Date().toISOString().split('T')[0];
    const nowHours = new Date().getHours().toString().padStart(2, '0');
    const nowMinutes = new Date().getMinutes().toString().padStart(2, '0');
    const currentTimeStr = `${nowHours}:${nowMinutes}`;

    if (this.rescheduleDate < todayStr || (this.rescheduleDate === todayStr && this.rescheduleStartTime <= currentTimeStr)) {
      this.rescheduleError = 'Cannot reschedule to a past date or time. Please select a future time.';
      this.rescheduling = false;
      return;
    }

    const payload: RescheduleBookingRequestDTO = {
      bookingDate: this.rescheduleDate,
      startTime: this.rescheduleStartTime.length === 5 ? `${this.rescheduleStartTime}:00` : this.rescheduleStartTime,
      endTime: this.rescheduleEndTime.length === 5 ? `${this.rescheduleEndTime}:00` : this.rescheduleEndTime,
      playingAreaId: this.bookingToReschedule.playingAreaId || 'PLA932940'
    };

    if (this.selectedRescheduleSlotId) {
      payload.newSlotId = this.selectedRescheduleSlotId;
    }

    this.bookingService.rescheduleBooking(this.bookingToReschedule.bookingId, payload).subscribe({
      next: (updatedBooking) => {
        this.rescheduling = false;
        this.rescheduleSuccess = true;
        this.rescheduleResult = updatedBooking;
        this.loadBookings();
        if (this.showDetailModal && this.detailBooking?.bookingId === this.bookingToReschedule?.bookingId) {
          this.openBookingDetail(updatedBooking);
        }
      },
      error: (err) => {
        this.rescheduling = false;
        console.error('Reschedule failed', err);
        const errMsg = err.error?.message || err.error || err.message || 'Failed to reschedule booking.';
        this.rescheduleError = errMsg;
      }
    });
  }
}

