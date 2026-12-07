import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';
import { Listing } from '../../models/models';

@Component({
  selector: 'app-saved-opportunities',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="container saved-page">
      <div class="page-header">
        <div>
          <h1>🔖 {{ i18n.translate('Saved Opportunities & Job Alerts', 'የተቀመጡ ስራዎች እና የስራ ማሳወቂያዎች') }}</h1>
          <p class="subtitle">
            {{ i18n.translate('Bookmark high-fit listings and receive instant alerts when new matching opportunities post.', 'ተስማሚ ስራዎችን ያስቀምጡ እና አዲስ ስራ ሲወጣ ማሳወቂያ ይቀበሉ።') }}
          </p>
        </div>
        <a routerLink="/browse" class="btn btn-primary">
          🔍 {{ i18n.translate('Browse Marketplace', 'ገበያ አስስ') }}
        </a>
      </div>

      <div class="split-layout">
        <!-- Bookmarked Listings -->
        <section class="card panel-card">
          <div class="panel-head">
            <h3>📌 {{ i18n.translate('Saved Bookmarks', 'የተቀመጡ ስራዎች') }} ({{ savedListings.length }})</h3>
          </div>

          <div *ngIf="loadingSaved" class="empty-box">Loading saved opportunities...</div>
          <div *ngIf="!loadingSaved && savedListings.length === 0" class="empty-box">
            <p>{{ i18n.translate('You have no bookmarked listings yet.', 'እስካሁን የተቀመጠ ስራ የለም።') }}</p>
            <a routerLink="/browse" class="btn btn-outline btn-sm">Explore Open Listings →</a>
          </div>

          <div *ngFor="let item of savedListings" class="saved-item">
            <div class="saved-info">
              <div class="saved-top">
                <span class="pillar-badge">{{ item.listingType }}</span>
                <span *ngIf="item.locationName" class="loc-tag">📍 {{ item.locationName }}</span>
              </div>
              <a [routerLink]="['/listings', item.id]" class="saved-title">{{ item.title }}</a>
              <div class="saved-meta">
                <span>{{ item.budgetMax ? (item.budgetMax + ' ETB') : i18n.translate('Negotiable', 'በስምምነት', 'ብስምምዕነት', 'Waliigalteen') }}</span>
                <span>•</span>
                <span>{{ item.status }}</span>
              </div>
            </div>
            <div class="saved-actions">
              <a [routerLink]="['/listings', item.id]" class="btn btn-outline btn-xs">{{ i18n.translate('View →', 'እይ →') }}</a>
              <button type="button" class="btn btn-danger-ghost btn-xs" (click)="removeBookmark(item.id)" title="Remove Bookmark">
                ✕
              </button>
            </div>
          </div>
        </section>

        <!-- Saved Search Job Alerts -->
        <section class="card panel-card">
          <div class="panel-head">
            <h3>🔔 {{ i18n.translate('Custom Job Alerts', 'የስራ ማሳወቂያ ማንቂያዎች') }} ({{ alerts.length }})</h3>
          </div>

          <form (ngSubmit)="createAlert()" class="alert-form">
            <input type="text" [(ngModel)]="newAlertName" name="alertName" class="form-input" [placeholder]="i18n.translate('Alert Name (e.g. React Remote Jobs)', 'የማንቂያ ስም (ለምሳሌ React ስራዎች)')" required />
            <div class="alert-grid">
              <input type="text" [(ngModel)]="newAlertQuery" name="alertQuery" class="form-input" [placeholder]="i18n.translate('Keywords (e.g. Angular, Electrician)', 'ቁልፍ ቃላት (ለምሳሌ Angular)')" />
              <select [(ngModel)]="newAlertPillar" name="alertPillar" class="form-input">
                <option value="">{{ i18n.translate('All Pillars', 'ሁሉም ዘርፎች') }}</option>
                <option value="JOB">{{ i18n.translate('Employment (Jobs)', 'ስራዎች') }}</option>
                <option value="FREELANCE_PROJECT">{{ i18n.translate('Freelance Projects', 'የፍሪላንስ ፕሮጀክቶች') }}</option>
                <option value="LOCAL_SERVICE_REQUEST">{{ i18n.translate('Local Services', 'የአካባቢ አገልግሎቶች') }}</option>
              </select>
              <input type="number" [(ngModel)]="newAlertMinBudget" name="alertBudget" class="form-input" [placeholder]="i18n.translate('Min Budget (ETB)', 'ዝቅተኛ በጀት (ብር)')" />
              <select [(ngModel)]="newAlertFrequency" name="alertFreq" class="form-input">
                <option value="INSTANT">{{ i18n.translate('Instant Alert', 'ወዲያውኑ ማሳወቂያ') }}</option>
                <option value="DAILY">{{ i18n.translate('Daily Digest', 'ዕለታዊ ማሳወቂያ') }}</option>
                <option value="WEEKLY">{{ i18n.translate('Weekly Summary', 'ሳምንታዊ ማሳወቂያ') }}</option>
              </select>
            </div>
            <button type="submit" [disabled]="creatingAlert" class="btn btn-primary btn-sm" style="margin-top: 0.75rem;">
              + {{ creatingAlert ? i18n.translate('Saving...', 'በማስቀመጥ ላይ...') : i18n.translate('Create Job Alert', 'ማንቂያ ፍጠር') }}
            </button>
          </form>

          <div *ngIf="loadingAlerts" class="empty-box">Loading job alerts...</div>
          <div *ngIf="!loadingAlerts && alerts.length === 0" class="empty-box">
            {{ i18n.translate('No job alerts created yet. Add one above to track matching opportunities.', 'እስካሁን የተፈጠረ የስራ ማንቂያ የለም።', 'ክሳብ ሕጂ ዝተፈጥረ መፍለጢ የለን።', 'Hanga ammaatti beeksisni hojii hin uumamne.') }}
          </div>

          <div *ngFor="let al of alerts" class="alert-row">
            <div>
              <strong>{{ al.name }}</strong>
              <div class="small-meta">
                <span *ngIf="al.queryText">🔍 "{{ al.queryText }}"</span>
                <span *ngIf="al.pillar"> • {{ al.pillar }}</span>
                <span *ngIf="al.minBudget"> • Min {{ al.minBudget }} ETB</span>
                <span> • {{ al.alertFrequency || 'DAILY' }}</span>
              </div>
            </div>
            <button type="button" class="btn btn-danger-ghost btn-xs" (click)="deleteAlert(al.id)">🗑️</button>
          </div>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .saved-page { padding: 2rem 1.5rem 4rem; max-width: 1120px; }
    .page-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.5rem; flex-wrap: wrap; }
    .subtitle { color: var(--color-slate); margin-top: 0.25rem; }
    .split-layout { display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 1.5rem; align-items: start; }
    .panel-card { padding: 1.5rem; }
    .panel-head { margin-bottom: 1rem; border-bottom: 1px solid var(--color-border); padding-bottom: 0.75rem; }
    .empty-box { padding: 1.5rem 0; color: var(--color-slate); text-align: center; }
    .saved-item, .alert-row { display: flex; justify-content: space-between; align-items: center; gap: 1rem; padding: 0.9rem 0; border-bottom: 1px solid var(--color-border); }
    .saved-item:last-child, .alert-row:last-child { border-bottom: none; }
    .saved-top { display: flex; gap: 0.5rem; align-items: center; margin-bottom: 0.25rem; }
    .pillar-badge { background: #E0F2FE; color: #0369A1; padding: 0.15rem 0.5rem; border-radius: 6px; font-size: 0.72rem; font-weight: 700; }
    .loc-tag, .saved-meta, .small-meta { font-size: 0.8rem; color: var(--color-slate); display: flex; gap: 0.4rem; flex-wrap: wrap; }
    .saved-title { font-weight: 700; color: var(--color-charcoal); text-decoration: none; display: block; margin-bottom: 0.2rem; }
    .saved-title:hover { color: var(--color-cyan); }
    .saved-actions { display: flex; gap: 0.4rem; align-items: center; }
    .alert-form { background: var(--color-surface-subtle); padding: 1rem; border-radius: 10px; margin-bottom: 1rem; }
    .alert-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0.6rem; margin-top: 0.6rem; }
    .btn-xs { padding: 0.3rem 0.65rem; font-size: 0.8rem; }
    .btn-danger-ghost { background: transparent; border: 1px solid var(--color-border); color: var(--color-danger); border-radius: 6px; cursor: pointer; }
  `]
})
export class SavedOpportunitiesComponent implements OnInit {
  savedListings: Listing[] = [];
  alerts: any[] = [];
  loadingSaved = true;
  loadingAlerts = true;
  creatingAlert = false;

  newAlertName = '';
  newAlertQuery = '';
  newAlertPillar = '';
  newAlertMinBudget?: number;
  newAlertFrequency = 'DAILY';

  constructor(
    private apiService: ApiService,
    public i18n: I18nService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.loadSaved();
    this.loadAlerts();
  }

  loadSaved(): void {
    this.loadingSaved = true;
    this.apiService.getMySavedListings().subscribe({
      next: (data) => {
        this.savedListings = data || [];
        this.loadingSaved = false;
      },
      error: () => {
        this.loadingSaved = false;
      }
    });
  }

  loadAlerts(): void {
    this.loadingAlerts = true;
    this.apiService.getSavedSearches().subscribe({
      next: (data) => {
        this.alerts = data || [];
        this.loadingAlerts = false;
      },
      error: () => {
        this.loadingAlerts = false;
      }
    });
  }

  removeBookmark(listingId: string): void {
    this.apiService.unsaveListing(listingId).subscribe({
      next: () => {
        this.savedListings = this.savedListings.filter(l => l.id !== listingId);
        this.toastService.info('Removed from your saved opportunities.');
      }
    });
  }

  createAlert(): void {
    if (!this.newAlertName.trim()) {
      this.toastService.warning('Please enter an alert name.');
      return;
    }
    this.creatingAlert = true;
    this.apiService.createSavedSearch({
      name: this.newAlertName.trim(),
      queryText: this.newAlertQuery.trim() || undefined,
      pillar: this.newAlertPillar || undefined,
      minBudget: this.newAlertMinBudget || undefined,
      alertFrequency: this.newAlertFrequency
    }).subscribe({
      next: (created) => {
        this.alerts = [created, ...this.alerts];
        this.newAlertName = '';
        this.newAlertQuery = '';
        this.newAlertMinBudget = undefined;
        this.creatingAlert = false;
        this.toastService.success('Job alert saved!', 'Alert Active');
      },
      error: () => {
        this.creatingAlert = false;
        this.toastService.error('Could not create alert.');
      }
    });
  }

  deleteAlert(id: string): void {
    this.apiService.deleteSavedSearch(id).subscribe({
      next: () => {
        this.alerts = this.alerts.filter(a => a.id !== id);
        this.toastService.info('Alert deleted.');
      }
    });
  }
}
