import { Component, OnInit } from '@angular/core';
import { Coach } from '../../../services/coach/coach';
import { CoachResponseDTO, CoachingClassResponseDTO } from '../../../models/coach.model';

@Component({
  selector: 'app-coach-list',
  standalone: false,
  templateUrl: './coach-list.html',
  styleUrl: './coach-list.css',
})
export class CoachList implements OnInit {
  activeTab: 'classes' | 'coaches' = 'classes';

  coaches: CoachResponseDTO[] = [];
  coachingClasses: CoachingClassResponseDTO[] = [];
  loading = false;
  errorMessage = '';

  searchQuery = '';
  selectedTypeFilter = 'ALL';

  constructor(private coachService: Coach) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = '';

    this.coachService.getAllCoaches().subscribe({
      next: (coachesData) => {
        this.coaches = coachesData || [];
        this.coachService.getAllCoachingClasses().subscribe({
          next: (classesData) => {
            this.coachingClasses = classesData || [];
            this.loading = false;
          },
          error: (err) => {
            console.error('Failed to load classes', err);
            this.coachingClasses = [];
            this.loading = false;
          }
        });
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Failed to load coaches data.';
        this.loading = false;
      }
    });
  }

  switchTab(tab: 'classes' | 'coaches'): void {
    this.activeTab = tab;
  }

  get filteredClasses(): CoachingClassResponseDTO[] {
    return this.coachingClasses.filter(c => {
      const matchesType = this.selectedTypeFilter === 'ALL' || c.classType === this.selectedTypeFilter;
      const matchesSearch = !this.searchQuery.trim() ||
        c.name.toLowerCase().includes(this.searchQuery.trim().toLowerCase()) ||
        (c.description && c.description.toLowerCase().includes(this.searchQuery.trim().toLowerCase()));
      return matchesType && matchesSearch;
    });
  }

  get filteredCoaches(): CoachResponseDTO[] {
    return this.coaches.filter(c => {
      return !this.searchQuery.trim() ||
        c.name.toLowerCase().includes(this.searchQuery.trim().toLowerCase()) ||
        c.specialization.toLowerCase().includes(this.searchQuery.trim().toLowerCase());
    });
  }
}
