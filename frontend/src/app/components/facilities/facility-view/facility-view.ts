import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Facility } from '../../../services/facility';
import { Slot } from '../../../services/slot';
import { Booking } from '../../../services/booking';
import { Auth } from '../../../services/auth';
import { PlayerService } from '../../../services/player';
import { PlayingAreaService } from '../../../services/playing-area';
import { MasterDataService } from '../../../services/master-data';
import { Review } from '../../../services/review/review';
import { FacilityResponseDTO, FacilityImageResponseDTO } from '../../../models/facility.model';
import { SlotResponseDTO } from '../../../models/slot.model';
import { CreateBookingRequest, BookingResponseDTO } from '../../../models/booking.model';
import { PlayingAreaResponseDTO } from '../../../models/playing-area.model';
import { TurfSportResponseDTO, SportResponseDTO, TurfAmenityResponseDTO, AmenityResponseDTO } from '../../../models/master-data.model';
import { PlayerResponseDTO } from '../../../models/player.model';
import { PaymentResponseDTO } from '../../../models/payment.model';
import { ReviewResponseDTO } from '../../../models/review.model';
import { extractErrorMessage } from '../../../models/error.model';

export interface EnrichedTurfSport {
  turfSportId: string;
  sportId: string;
  name: string;
}

export interface EnrichedTurfAmenity {
  turfAmenityId: string;
  amenityId: string;
  name: string;
}

export interface QuickDateOption {
  label: string;
  dateStr: string;
}

@Component({
  selector: 'app-facility-view',
  templateUrl: './facility-view.html',
  styleUrls: ['./facility-view.css'],
  standalone: false
})
export class FacilityView implements OnInit, OnDestroy {
  facilityId: string = '';
  facility: FacilityResponseDTO | null = null;
  facilityImages: FacilityImageResponseDTO[] = [];
  activeImageIndex: number = 0;

  // Enriched sports and amenities
  facilitySports: EnrichedTurfSport[] = [];
  facilityAmenities: EnrichedTurfAmenity[] = [];

  // Authenticated player
  authenticatedPlayer: PlayerResponseDTO | null = null;
  playerProfileError: string = '';

  // Progressive Selection State
  selectedSport: EnrichedTurfSport | null = null;
  playingAreas: PlayingAreaResponseDTO[] = [];
  selectedPlayingArea: PlayingAreaResponseDTO | null = null;

  // Date selection
  selectedDate: string = '';
  quickDates: QuickDateOption[] = [];

  // Slots
  slots: SlotResponseDTO[] = [];
  selectedSlot: SlotResponseDTO | null = null;
  loadingSlots: boolean = false;
  slotsError: string = '';

  // Flexible Time Range Selection State (Phase 6 6B)
  selectedStartTime: string = '10:00';
  selectedEndTime: string = '11:30';
  durationHours: number = 1.5;
  durationFormatted: string = '1 hr 30 mins';
  calculatedPrice: number = 0;
  timeRangeConflict: string = '';
  availableStartTimes: string[] = [];
  availableEndTimes: string[] = [];
  occupiedIntervals: { startTime: string; endTime: string; status: string }[] = [];

  // Booking Form Inputs
  numberOfPlayers: number = 4;
  needCoach: boolean = false;
  bookingInProgress: boolean = false;
  bookingError: string = '';
  bookingConfirmation: BookingResponseDTO | null = null;
  todayDateStr: string = '';

  // Checkout Modal States (Phase 6 6C)
  showCheckoutModal: boolean = false;
  bookingForCheckout: BookingResponseDTO | null = null;
  latestPayment: PaymentResponseDTO | null = null;

  // 1-minute hold countdown for newly created PENDING booking
  bookingHoldRemainingSeconds: number = 0;
  private holdCountdownTimer: any = null;

  // Page States
  loading: boolean = true;
  pageError: string = '';

  // Reviews (Phase 6 6D P6-39)
  facilityReviews: ReviewResponseDTO[] = [];
  loadingReviews: boolean = false;
  averageRating: number = 0;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private facilityService: Facility,
    private slotService: Slot,
    private bookingService: Booking,
    private authService: Auth,
    private playerService: PlayerService,
    private playingAreaService: PlayingAreaService,
    private masterDataService: MasterDataService,
    private reviewService: Review
  ) {}

  formatLocalDate(d: Date): string {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  isPastDateTime(dateStr: string, timeStr: string): boolean {
    if (!dateStr || !timeStr) return false;
    const now = new Date();
    const todayLocal = this.formatLocalDate(now);
    if (dateStr < todayLocal) return true;
    if (dateStr === todayLocal) {
      const nowMin = now.getHours() * 60 + now.getMinutes();
      const targetMin = this.parseTimeToMinutes(timeStr);
      return targetMin <= nowMin;
    }
    return false;
  }

  ngOnInit(): void {
    this.facilityId = this.route.snapshot.paramMap.get('id') || '';

    // Initialize quick dates (today, tomorrow, +2 days, +3 days)
    this.initQuickDates();

    this.route.queryParams.subscribe(params => {
      if (params['date']) {
        this.selectedDate = params['date'];
      }
    });

    if (this.facilityId) {
      this.loadFacilityFullDetail();
      this.resolveAuthenticatedPlayer();
    } else {
      this.loading = false;
      this.pageError = 'Invalid facility identifier.';
    }
  }

  private initQuickDates(): void {
    const today = new Date();
    this.todayDateStr = this.formatLocalDate(today);
    this.selectedDate = this.todayDateStr;

    const labels = ['Today', 'Tomorrow', '+2 Days', '+3 Days'];
    this.quickDates = labels.map((label, idx) => {
      const d = new Date();
      d.setDate(today.getDate() + idx);
      return {
        label,
        dateStr: this.formatLocalDate(d)
      };
    });
  }

  /**
   * P6-17: Authenticated player identity resolution.
   * Never accepts a player ID from UI input. Fetches authentic player record via GET /api/players/user/{userId}.
   */
  resolveAuthenticatedPlayer(): void {
    const currentUser = this.authService.currentUserValue;
    if (!currentUser || !currentUser.userId) {
      this.playerProfileError = 'You must be logged in as a Player to make a booking.';
      return;
    }

    this.playerService.getPlayerByUserId(currentUser.userId).subscribe({
      next: (player) => {
        this.authenticatedPlayer = player;
      },
      error: (err) => {
        console.warn('Could not resolve authenticated player profile', err);
        this.playerProfileError = 'Player profile is not registered. Please complete your profile to book.';
      }
    });
  }

  /**
   * P6-07 & P6-08: Loads authoritative facility detail, images, sports, and amenities.
   * Strictly adheres to Option A: Name, location, address, locality, city, state, capacity,
   * openingTime, closingTime, basePrice, rules, rating, availability, status, images, sports, amenities.
   */
  loadFacilityFullDetail(): void {
    this.loading = true;
    this.pageError = '';

    forkJoin({
      facility: this.facilityService.getFacilityById(this.facilityId),
      images: this.facilityService.getFacilityImages(this.facilityId).pipe(catchError(() => of([] as FacilityImageResponseDTO[]))),
      turfSports: this.masterDataService.getTurfSportsByFacilityId(this.facilityId).pipe(catchError(() => of([] as TurfSportResponseDTO[]))),
      allSports: this.masterDataService.getAllSports().pipe(catchError(() => of([] as SportResponseDTO[]))),
      turfAmenities: this.masterDataService.getTurfAmenitiesByFacilityId(this.facilityId).pipe(catchError(() => of([] as TurfAmenityResponseDTO[]))),
      allAmenities: this.masterDataService.getAllAmenities().pipe(catchError(() => of([] as AmenityResponseDTO[])))
    }).subscribe({
      next: (res) => {
        this.facility = res.facility;

        // Image Gallery (P6-08)
        this.facilityImages = (res.images && res.images.length > 0)
          ? res.images
          : (res.facility.images || []);

        // Put primary image first if available
        const primaryIdx = this.facilityImages.findIndex(i => i.isPrimary);
        if (primaryIdx > 0) {
          const [primary] = this.facilityImages.splice(primaryIdx, 1);
          this.facilityImages.unshift(primary);
        }
        this.activeImageIndex = 0;

        // Enriched Sports
        const sportsMap = new Map((res.allSports || []).map(s => [s.sportId, s.name]));
        this.facilitySports = (res.turfSports || [])
          .filter(ts => ts.status === 'ACTIVE' || !ts.status)
          .map(ts => ({
            turfSportId: ts.turfSportId,
            sportId: ts.sportId,
            name: sportsMap.get(ts.sportId) || 'Sport'
          }));

        // Enriched Amenities
        const amenitiesMap = new Map((res.allAmenities || []).map(a => [a.amenityId, a.name]));
        this.facilityAmenities = (res.turfAmenities || [])
          .map(ta => ({
            turfAmenityId: ta.turfAmenityId,
            amenityId: ta.amenityId,
            name: amenitiesMap.get(ta.amenityId) || 'Amenity'
          }));

        this.loading = false;

        // Automatically select first sport to initiate progressive selection (P6-11)
        if (this.facilitySports.length > 0) {
          this.selectSport(this.facilitySports[0]);
        }

        // Load authoritative facility customer reviews (P6-39)
        this.loadFacilityReviews();
      },
      error: (err) => {
        console.error('Failed to load facility detail', err);
        this.pageError = 'Venue could not be loaded or does not exist.';
        this.loading = false;
      }
    });
  }

  loadFacilityReviews(): void {
    if (!this.facilityId) return;
    this.loadingReviews = true;
    this.reviewService.getReviewsByFacility(this.facilityId).subscribe({
      next: (reviews) => {
        this.facilityReviews = reviews || [];
        if (this.facilityReviews.length > 0) {
          const sum = this.facilityReviews.reduce((acc, r) => acc + (r.rating || 0), 0);
          this.averageRating = Math.round((sum / this.facilityReviews.length) * 10) / 10;
        } else {
          this.averageRating = 0;
        }
        this.loadingReviews = false;
      },
      error: (err) => {
        console.error('Failed to load facility reviews', err);
        this.facilityReviews = [];
        this.loadingReviews = false;
      }
    });
  }

  // Gallery Navigation
  prevImage(): void {
    if (this.facilityImages.length > 0) {
      this.activeImageIndex = (this.activeImageIndex - 1 + this.facilityImages.length) % this.facilityImages.length;
    }
  }

  nextImage(): void {
    if (this.facilityImages.length > 0) {
      this.activeImageIndex = (this.activeImageIndex + 1) % this.facilityImages.length;
    }
  }

  setImageIndex(idx: number): void {
    this.activeImageIndex = idx;
  }

  /**
   * P6-11 & P6-12: Step 1 - Select Sport and scope playing areas.
   */
  selectSport(sport: EnrichedTurfSport): void {
    this.selectedSport = sport;
    this.selectedPlayingArea = null;
    this.slots = [];
    this.selectedSlot = null;
    this.bookingConfirmation = null;
    this.bookingError = '';

    // Load playing areas scoped to this facility and sport
    this.playingAreaService.getPlayingAreasByTurfSportId(sport.turfSportId).subscribe({
      next: (areas) => {
        this.playingAreas = (areas || []).filter(a => a.status === 'ACTIVE');
        // Auto-select first playing area if available
        if (this.playingAreas.length > 0) {
          this.selectPlayingArea(this.playingAreas[0]);
        }
      },
      error: (err) => {
        console.warn('Failed to load playing areas for sport, falling back to facility areas', err);
        // Fallback: fetch by facility and filter
        this.playingAreaService.getPlayingAreasByFacilityId(this.facilityId).subscribe({
          next: (facilityAreas) => {
            this.playingAreas = (facilityAreas || []).filter(a =>
              a.turfSportId === sport.turfSportId && a.status === 'ACTIVE'
            );
            if (this.playingAreas.length > 0) {
              this.selectPlayingArea(this.playingAreas[0]);
            }
          },
          error: (fErr) => {
            console.error('Failed to load playing areas', fErr);
            this.playingAreas = [];
          }
        });
      }
    });
  }

  /**
   * P6-12: Step 2 - Select Playing Area and load slots.
   */
  selectPlayingArea(area: PlayingAreaResponseDTO): void {
    this.selectedPlayingArea = area;
    this.selectedSlot = null;
    this.bookingConfirmation = null;
    this.bookingError = '';
    this.loadSlots();
  }

  /**
   * P6-14: Step 3 - Change Date and reload slots preserving facility/resource context.
   */
  onDateChange(newDate: string): void {
    this.selectedDate = newDate;
    this.selectedSlot = null;
    this.bookingConfirmation = null;
    this.bookingError = '';
    this.loadSlots();
  }

  /**
   * P6-12 & P6-13: Step 4 - Load real slots and occupied intervals from authoritative endpoint:
   * GET /api/slots/playing-area/{playingAreaId}/date/{slotDate}.
   */
  loadSlots(): void {
    if (!this.selectedPlayingArea || !this.selectedDate) {
      this.slots = [];
      this.occupiedIntervals = [];
      return;
    }

    this.loadingSlots = true;
    this.slotsError = '';

    this.slotService.getSlotsByPlayingAreaAndDate(this.selectedPlayingArea.playingAreaId, this.selectedDate).subscribe({
      next: (data) => {
        this.slots = (data || []).sort((a, b) => (a.startTime || '').localeCompare(b.startTime || ''));
        this.occupiedIntervals = this.slots
          .filter(s => s.status !== 'AVAILABLE')
          .map(s => ({
            startTime: s.startTime,
            endTime: s.endTime,
            status: s.status
          }));
        this.loadingSlots = false;
        this.generateTimeOptions();
        this.onTimeRangeChange();
      },
      error: (err) => {
        console.error('Failed to load slots', err);
        this.slotsError = 'Unable to fetch schedule for the selected date. You can still select a custom time range.';
        this.loadingSlots = false;
        this.generateTimeOptions();
        this.onTimeRangeChange();
      }
    });
  }

  /**
   * Generates start and end time options based on authoritative facility operating hours.
   * Prevents past times from being selected for today's date.
   */
  generateTimeOptions(): void {
    const openTimeStr = (this.facility?.openingTime || '06:00:00').substring(0, 5);
    const closeTimeStr = (this.facility?.closingTime || '23:00:00').substring(0, 5);

    const openMin = this.parseTimeToMinutes(openTimeStr);
    const closeMin = this.parseTimeToMinutes(closeTimeStr);

    const now = new Date();
    const todayLocal = this.formatLocalDate(now);
    const isToday = this.selectedDate === todayLocal;
    const nowMin = isToday ? (now.getHours() * 60 + now.getMinutes()) : -1;

    this.availableStartTimes = [];
    for (let m = openMin; m <= closeMin - 30; m += 30) {
      if (!isToday || m > nowMin) {
        this.availableStartTimes.push(this.formatMinutesToTime(m));
      }
    }

    if (this.availableStartTimes.length === 0) {
      this.selectedStartTime = '';
      this.selectedEndTime = '';
      this.availableEndTimes = [];
      this.timeRangeConflict = isToday
        ? 'All operating hours for today have already passed. Please select tomorrow or a future date.'
        : 'No time slots available within facility operating hours.';
      this.durationHours = 0;
      this.durationFormatted = '0 mins';
      this.calculatedPrice = 0;
      return;
    }

    // Default start time: first slot or 10:00 if within range and not past
    if (!this.availableStartTimes.includes(this.selectedStartTime)) {
      this.selectedStartTime = this.availableStartTimes.includes('10:00') && (!isToday || this.parseTimeToMinutes('10:00') > nowMin)
        ? '10:00'
        : this.availableStartTimes[0];
    }

    this.updateEndTimes();
  }

  updateEndTimes(): void {
    if (!this.selectedStartTime) {
      this.availableEndTimes = [];
      return;
    }

    const startMin = this.parseTimeToMinutes(this.selectedStartTime);
    const closeTimeStr = (this.facility?.closingTime || '23:00:00').substring(0, 5);
    const closeMin = this.parseTimeToMinutes(closeTimeStr);

    this.availableEndTimes = [];
    for (let m = startMin + 30; m <= closeMin; m += 30) {
      this.availableEndTimes.push(this.formatMinutesToTime(m));
    }

    const currentEndMin = this.parseTimeToMinutes(this.selectedEndTime);
    if (!this.availableEndTimes.includes(this.selectedEndTime) || currentEndMin <= startMin) {
      const defaultEndMin = Math.min(startMin + 90, closeMin);
      this.selectedEndTime = this.formatMinutesToTime(defaultEndMin);
    }

    this.onTimeRangeChange();
  }

  onStartTimeChange(): void {
    this.updateEndTimes();
  }

  adjustDuration(hoursDelta: number): void {
    const startMin = this.parseTimeToMinutes(this.selectedStartTime);
    const currentEndMin = this.parseTimeToMinutes(this.selectedEndTime);
    const closeTimeStr = (this.facility?.closingTime || '23:00:00').substring(0, 5);
    const closeMin = this.parseTimeToMinutes(closeTimeStr);

    const newEndMin = currentEndMin + Math.round(hoursDelta * 60);
    if (newEndMin >= startMin + 30 && newEndMin <= closeMin) {
      this.selectedEndTime = this.formatMinutesToTime(newEndMin);
      this.onTimeRangeChange();
    }
  }

  setQuickDuration(hours: number): void {
    const startMin = this.parseTimeToMinutes(this.selectedStartTime);
    const closeTimeStr = (this.facility?.closingTime || '23:00:00').substring(0, 5);
    const closeMin = this.parseTimeToMinutes(closeTimeStr);

    const targetEndMin = Math.min(startMin + Math.round(hours * 60), closeMin);
    if (targetEndMin >= startMin + 30) {
      this.selectedEndTime = this.formatMinutesToTime(targetEndMin);
      this.onTimeRangeChange();
    }
  }

  onTimeRangeChange(): void {
    if (this.isPastDateTime(this.selectedDate, this.selectedStartTime)) {
      this.timeRangeConflict = 'Selected booking date and start time cannot be in the past.';
      this.durationHours = 0;
      this.durationFormatted = '0 mins';
      this.calculatedPrice = 0;
      return;
    }

    const startMin = this.parseTimeToMinutes(this.selectedStartTime);
    const endMin = this.parseTimeToMinutes(this.selectedEndTime);

    if (endMin <= startMin) {
      this.timeRangeConflict = 'End time must be after start time.';
      this.durationHours = 0;
      this.durationFormatted = '0 mins';
      this.calculatedPrice = 0;
      return;
    }

    const diff = endMin - startMin;
    this.durationHours = Math.round((diff / 60) * 100) / 100;
    const hrs = Math.floor(diff / 60);
    const mins = diff % 60;
    this.durationFormatted = (hrs > 0 ? `${hrs} hr${hrs > 1 ? 's' : ''} ` : '') + (mins > 0 ? `${mins} min${mins > 1 ? 's' : ''}` : '');
    if (!this.durationFormatted.trim()) {
      this.durationFormatted = `${diff} mins`;
    }

    const basePrice = this.facility?.basePrice || 0;
    this.calculatedPrice = Math.round(basePrice * this.durationHours * 100) / 100;

    // If the user just created a pending hold for this exact selection, don't flag it as a conflict.
    const hasActiveOwnHold = this.bookingConfirmation?.status === 'PENDING'
      && this.bookingHoldRemainingSeconds > 0
      && this.bookingConfirmation.bookingDate === this.selectedDate
      && this.bookingConfirmation.startTime?.substring(0, 5) === this.selectedStartTime
      && this.bookingConfirmation.endTime?.substring(0, 5) === this.selectedEndTime
      && (!this.bookingConfirmation.playingAreaId || !this.selectedPlayingArea?.playingAreaId
        || this.bookingConfirmation.playingAreaId === this.selectedPlayingArea.playingAreaId);

    // Check interval overlap against occupied intervals (bookings or slot blocks)
    const selectedStartSec = this.toSeconds(this.selectedStartTime);
    const selectedEndSec = this.toSeconds(this.selectedEndTime);

    const conflict = hasActiveOwnHold ? undefined : this.occupiedIntervals.find(occ => {
      const occStart = this.toSeconds(occ.startTime);
      const occEnd = this.toSeconds(occ.endTime);
      return occStart < selectedEndSec && occEnd > selectedStartSec;
    });

    if (conflict) {
      const occLabel = conflict.status === 'BLOCKED' ? 'maintenance block' : 'existing booking';
      this.timeRangeConflict = `Selected time conflicts with an ${occLabel} (${conflict.startTime.substring(0, 5)} - ${conflict.endTime.substring(0, 5)}).`;
    } else {
      this.timeRangeConflict = '';
    }

    // Match selectedSlot if an exact slot exists in slots list
    this.selectedSlot = this.slots.find(s =>
      s.startTime.startsWith(this.selectedStartTime) && s.endTime.startsWith(this.selectedEndTime)
    ) || null;
  }

  private parseTimeToMinutes(timeStr: string): number {
    if (!timeStr) return 0;
    const parts = timeStr.split(':');
    return parseInt(parts[0], 10) * 60 + parseInt(parts[1], 10);
  }

  private formatMinutesToTime(totalMinutes: number): string {
    const hrs = Math.floor(totalMinutes / 60);
    const mins = totalMinutes % 60;
    return `${hrs.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')}`;
  }

  private toSeconds(timeStr: string): number {
    if (!timeStr) return 0;
    const parts = timeStr.split(':');
    return parseInt(parts[0], 10) * 3600 + parseInt(parts[1], 10) * 60;
  }

  private formatTimeForApi(timeStr: string): string {
    if (timeStr.length === 5) {
      return `${timeStr}:00`;
    }
    return timeStr;
  }

  /**
   * P6-13: Step 5 - Select an available slot from schedule.
   */
  selectSlot(slot: SlotResponseDTO): void {
    if (slot.status !== 'AVAILABLE') {
      return; // Non-available slots cannot be selected
    }
    this.selectedSlot = slot;
    this.selectedStartTime = slot.startTime.substring(0, 5);
    this.selectedEndTime = slot.endTime.substring(0, 5);
    this.onTimeRangeChange();
    this.bookingError = '';
    this.bookingConfirmation = null;

    if (!this.numberOfPlayers) {
      this.numberOfPlayers = 2;
    }
  }

  /**
   * P6-15 & P6-16: Step 6 - Validate and submit flexible range booking.
   * P6-17: Authenticated player ownership strictly preserved.
   * P6-18: Truthful confirmation card on success (status PENDING).
   * P6-19: Conflict recovery on interval overlap / double-booking.
   */
  bookSlot(): void {
    if (!this.authenticatedPlayer) {
      this.bookingError = 'Authenticated player profile could not be verified. Please log in as a Player.';
      return;
    }

    if (!this.selectedPlayingArea) {
      this.bookingError = 'Please select a playing area to proceed.';
      return;
    }

    if (this.timeRangeConflict) {
      this.bookingError = this.timeRangeConflict;
      return;
    }

    if (this.isPastDateTime(this.selectedDate, this.selectedStartTime)) {
      this.bookingError = 'Booking date and start time cannot be in the past. Please choose a future time.';
      return;
    }

    if (!this.numberOfPlayers || this.numberOfPlayers < 1) {
      this.bookingError = 'Please enter a valid number of players (at least 1).';
      return;
    }

    if (this.facility && this.facility.capacity && this.numberOfPlayers > this.facility.capacity) {
      this.bookingError = `Number of players cannot exceed the venue capacity of ${this.facility.capacity}.`;
      return;
    }

    this.bookingInProgress = true;
    this.bookingError = '';
    this.bookingConfirmation = null;

    const formattedStartTime = this.formatTimeForApi(this.selectedStartTime);
    const formattedEndTime = this.formatTimeForApi(this.selectedEndTime);

    const requestPayload: CreateBookingRequest = {
      playerId: this.authenticatedPlayer.playerId,
      playingAreaId: this.selectedPlayingArea.playingAreaId,
      bookingDate: this.selectedDate,
      startTime: formattedStartTime,
      endTime: formattedEndTime,
      numberOfPlayers: this.numberOfPlayers,
      needCoach: !!this.needCoach
    };

    if (this.selectedSlot && this.selectedSlot.slotId) {
      requestPayload.slotId = this.selectedSlot.slotId;
    }

    this.bookingService.createBooking(requestPayload).subscribe({
      next: (response) => {
        // P6-18: Truthful confirmation using authoritative server response
        this.bookingConfirmation = response;
        this.bookingInProgress = false;
        this.bookingError = '';
        this.selectedSlot = null;

        // Start 1-minute hold countdown (server provides holdExpiresAt)
        this.startHoldCountdown(response.holdExpiresAt);

        // Refresh live slot availability so newly booked interval is reflected immediately
        this.loadSlots();
      },
      error: (err) => {
        // P6-19: Booking conflict/failure handling without false success
        this.bookingError = extractErrorMessage(err);
        this.bookingInProgress = false;
        this.bookingConfirmation = null;

        // If conflict occurs, refresh live availability to show updated status
        this.loadSlots();
      }
    });
  }

  resetBookingForm(): void {
    this.clearHoldCountdown();
    this.bookingConfirmation = null;
    this.selectedSlot = null;
    this.bookingError = '';
    this.showCheckoutModal = false;
    this.bookingForCheckout = null;
    this.latestPayment = null;
    this.loadSlots();
  }

  private clearHoldCountdown(): void {
    if (this.holdCountdownTimer) {
      clearInterval(this.holdCountdownTimer);
      this.holdCountdownTimer = null;
    }
    this.bookingHoldRemainingSeconds = 0;
  }

  private startHoldCountdown(holdExpiresAt?: string): void {
    this.clearHoldCountdown();
    if (!holdExpiresAt) {
      return;
    }
    const expiresMs = new Date(holdExpiresAt).getTime();
    if (Number.isNaN(expiresMs)) {
      return;
    }

    const tick = () => {
      const diffMs = expiresMs - Date.now();
      this.bookingHoldRemainingSeconds = Math.max(0, Math.ceil(diffMs / 1000));
      if (diffMs <= 0) {
        if (this.holdCountdownTimer) {
          clearInterval(this.holdCountdownTimer);
          this.holdCountdownTimer = null;
        }
        // Hold expired: refresh slots and inform user so they can rebook.
        if (this.bookingConfirmation?.status === 'PENDING') {
          this.bookingError = 'Payment hold expired (1 minute). The slot has been released. Please book again.';
          this.loadSlots();
        }
      }
    };

    tick();
    this.holdCountdownTimer = setInterval(tick, 1000);
  }

  ngOnDestroy(): void {
    this.clearHoldCountdown();
  }

  // Phase 6 6C Checkout Modal handlers
  openCheckout(): void {
    if (!this.bookingConfirmation) {
      return;
    }
    if (this.bookingConfirmation.status !== 'PENDING') {
      this.bookingError = 'This booking is no longer pending payment.';
      return;
    }
    if (this.bookingHoldRemainingSeconds <= 0) {
      this.bookingError = 'Payment hold expired (1 minute). The slot has been released. Please book again.';
      this.bookingConfirmation = null;
      this.showCheckoutModal = false;
      this.loadSlots();
      return;
    }
    this.bookingForCheckout = this.bookingConfirmation;
    this.showCheckoutModal = true;
  }

  onPaymentCompleted(payment: PaymentResponseDTO): void {
    this.latestPayment = payment;
    if (this.bookingConfirmation) {
      this.bookingConfirmation.status = 'CONFIRMED';
    }
  }

  onPaymentFailed(): void {
    // Booking remains PENDING
  }

  onCheckoutCancelled(): void {
    // Booking remains PENDING
  }

  onModalClosed(): void {
    this.showCheckoutModal = false;
  }
}
