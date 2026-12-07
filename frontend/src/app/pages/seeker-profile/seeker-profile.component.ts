import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import { SeekerProfile, Location } from '../../models/models';

@Component({
  selector: 'app-seeker-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container seeker-profile-page">
      <div class="header-section">
        <h1>{{ i18n.translate('Employer Profile', 'የአሰሪ መገለጫ') }}</h1>
        <p>{{ i18n.translate('Information presented to applicants when reviewing your published listings', 'ማስታወቂያዎችዎን ለሚመለከቱ አመልካቾች የሚታይ መረጃ') }}</p>
      </div>

      <div *ngIf="savedSuccess" class="alert-success" style="margin-bottom: 1.5rem;">
        {{ i18n.translate('Seeker profile updated successfully!', 'የአሰሪ መገለጫ በተሳካ ሁኔታ ተዘምኗል!') }}
      </div>

      <div class="card form-card" *ngIf="profile">
        <div class="form-group">
          <label class="form-label">{{ i18n.translate('Company / Organization / Headline', 'ድርጅት / የስራ መደብ ርዕስ') }}</label>
          <input type="text" [(ngModel)]="profile.headline" class="form-input" [placeholder]="i18n.translate('e.g. Lead Recruiter at Addis Systems', 'ለምሳሌ በአዲስ ሲስተምስ ዋና መልማይ')" />
        </div>

        <div class="form-group">
          <label class="form-label">{{ i18n.translate('About You or Your Organization', 'ስለ እርስዎ ወይም ስለ ድርጅትዎ') }}</label>
          <textarea [(ngModel)]="profile.bio" rows="4" class="form-textarea" [placeholder]="i18n.translate('Describe your hiring needs, mission, or company culture...', 'የቅጥር ፍላጎትዎን እና ስለ ድርጅትዎ ይግለጹ...')"></textarea>
        </div>

        <div class="form-group">
          <label class="form-label">{{ i18n.translate('Headquarters / Location', 'ዋና መስሪያ ቤት / አካባቢ') }}</label>
          <select [(ngModel)]="locationSelectValue" class="form-select">
            <option [ngValue]="null">{{ i18n.translate('Select your location...', 'ቦታዎን ይምረጡ...') }}</option>
            <option *ngFor="let loc of locations" [ngValue]="loc.id">{{ loc.name }} ({{ loc.region }})</option>
            <option value="__OTHER__">➕ {{ i18n.translate('Other (Custom Location / ልዩ ቦታ)...', 'ሌላ (ልዩ ቦታ ያስገቡ)...') }}</option>
          </select>
          <div *ngIf="locationSelectValue === '__OTHER__'" style="margin-top: 0.5rem; display: flex; flex-direction: column; gap: 0.4rem;">
            <input type="text" [(ngModel)]="customLocationName" class="form-input" [placeholder]="i18n.translate('City / Area (e.g. Bishoftu, Bole Bulbula)...', 'ከተማ / አካባቢ (ለምሳሌ ቢሾፍቱ፣ ቦሌ ቡልቡላ)...')" />
            <input type="text" [(ngModel)]="customLocationRegion" class="form-input" [placeholder]="i18n.translate('Region (optional, e.g. Oromia, Addis Ababa)', 'ክልል (ለምሳሌ ኦሮሚያ፣ አዲስ አበባ)')" />
          </div>
        </div>

        <div style="margin-top: 1.5rem;">
          <button (click)="saveProfile()" [disabled]="saving" class="btn btn-primary">
            {{ saving ? i18n.translate('Saving...', 'በማስቀመጥ ላይ...') : i18n.translate('Save Seeker Profile', 'የአሰሪ መገለጫ አስቀምጥ') }}
          </button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .seeker-profile-page {
      padding: 2.5rem 1.5rem 5rem;
      max-width: 750px;
    }
    .header-section {
      margin-bottom: 2rem;
    }
    .form-card {
      background: #FFFFFF;
      padding: 2rem;
      display: flex;
      flex-direction: column;
      gap: 1.5rem;
    }
    .alert-success {
      background-color: rgba(46, 125, 50, 0.12);
      color: var(--color-success);
      padding: 0.75rem 1rem;
      border-radius: 8px;
      font-weight: 600;
    }
  `]
})
export class SeekerProfileComponent implements OnInit {
  profile?: SeekerProfile;
  locations: Location[] = [];
  locationSelectValue: number | '__OTHER__' | null = null;
  customLocationName = '';
  customLocationRegion = '';
  saving = false;
  savedSuccess = false;

  constructor(private apiService: ApiService, public i18n: I18nService) {}

  ngOnInit(): void {
    this.apiService.getLocations().subscribe(l => this.locations = l || []);
    this.apiService.getSeekerProfile().subscribe(p => {
      this.profile = p;
      this.locationSelectValue = p?.locationId ?? null;
    });
  }

  saveProfile(): void {
    if (!this.profile) return;
    if (this.locationSelectValue === '__OTHER__' && !this.customLocationName.trim()) {
      return;
    }
    this.saving = true;
    this.savedSuccess = false;

    const payload: any = {
      headline: this.profile.headline,
      bio: this.profile.bio,
      locationId: this.locationSelectValue === '__OTHER__' ? null : this.locationSelectValue,
      customLocationName: this.locationSelectValue === '__OTHER__' ? this.customLocationName.trim() : undefined,
      customLocationRegion: this.locationSelectValue === '__OTHER__' && this.customLocationRegion.trim() ? this.customLocationRegion.trim() : undefined
    };

    this.apiService.updateSeekerProfile(payload).subscribe({
      next: (updated) => {
        this.profile = updated;
        this.locationSelectValue = updated?.locationId ?? null;
        this.customLocationName = '';
        this.customLocationRegion = '';
        this.apiService.getLocations().subscribe(l => this.locations = l || []);
        this.saving = false;
        this.savedSuccess = true;
        setTimeout(() => this.savedSuccess = false, 4000);
      },
      error: () => this.saving = false
    });
  }
}
