import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Slot } from '../../../services/slot';
import { SlotRequestDTO, SlotResponseDTO } from '../../../models/slot.model';
import { PlayingAreaService } from '../../../services/playing-area';
import { PlayingAreaResponseDTO } from '../../../models/playing-area.model';
import { extractErrorMessage } from '../../../models/error.model';

@Component({
  selector: 'app-slot-management',
  templateUrl: './slot-management.html',
  styleUrls: ['./slot-management.css'],
  standalone: false
})
export class SlotManagement implements OnInit {
  facilityId: string = '';
  playingAreas: PlayingAreaResponseDTO[] = [];
  
  model: SlotRequestDTO = {
    playingAreaId: '',
    slotDate: '',
    startTime: '',
    endTime: ''
  };

  viewDate: string = new Date().toISOString().split('T')[0];
  slots: SlotResponseDTO[] = [];
  
  loading = false;
  slotsLoading = false;
  error = '';
  successMsg = '';

  constructor(
    private route: ActivatedRoute,
    private slotService: Slot,
    private playingAreaService: PlayingAreaService
  ) {}

  ngOnInit(): void {
    this.facilityId = this.route.snapshot.paramMap.get('id') || '';
    this.model.slotDate = this.viewDate;

    if (this.facilityId) {
      this.loadPlayingAreas();
      this.loadSlots();
    }
  }

  loadPlayingAreas(): void {
    this.playingAreaService.getPlayingAreasByFacilityId(this.facilityId).subscribe({
      next: (areas) => {
        this.playingAreas = areas || [];
        if (this.playingAreas.length > 0 && !this.model.playingAreaId) {
          this.model.playingAreaId = this.playingAreas[0].playingAreaId;
        }
      },
      error: () => {}
    });
  }

  loadSlots(): void {
    if (!this.facilityId || !this.viewDate) return;
    
    this.slotsLoading = true;
    this.slotService.getSlotsByFacilityAndDate(this.facilityId, this.viewDate).subscribe({
      next: (data) => {
        this.slots = data;
        this.slotsLoading = false;
      },
      error: (err) => {
        console.error(err);
        this.slotsLoading = false;
      }
    });
  }

  onSubmit(): void {
    if (!this.model.playingAreaId) {
      this.error = 'A valid playing area is required to create a slot.';
      return;
    }

    this.loading = true;
    this.error = '';
    this.successMsg = '';

    const submitModel: SlotRequestDTO = {
      playingAreaId: this.model.playingAreaId,
      slotDate: this.model.slotDate,
      startTime: this.model.startTime.length === 5 ? `${this.model.startTime}:00` : this.model.startTime,
      endTime: this.model.endTime.length === 5 ? `${this.model.endTime}:00` : this.model.endTime
    };

    this.slotService.createSlot(submitModel).subscribe({
      next: () => {
        this.successMsg = 'Slot created successfully!';
        this.loading = false;
        if (this.viewDate === this.model.slotDate) {
          this.loadSlots();
        }
      },
      error: (err) => {
        this.error = extractErrorMessage(err);
        this.loading = false;
      }
    });
  }
}
