import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import { Listing } from '../../models/models';

@Component({
  selector: 'app-recommended-listings',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <div class="container recommended-page">
      <div class="page-header">
        <div class="badge badge-freelance" style="margin-bottom: 0.5rem;">✦ {{ i18n.translate('AI Tailored', 'በAI የተመረጡ') }}</div>
        <h1>{{ i18n.translate('Recommended For You', 'ለእርስዎ የተመከሩ ስራዎች') }}</h1>
        <p>{{ i18n.translate('Open listings matching your skills, availability, and preferred category focus', 'ከክህሎትዎ፣ ከጊዜዎ እና ከምርጫዎ ጋር የሚስማሙ ክፍት ስራዎች') }}</p>
      </div>

      <div *ngIf="loading" class="card text-center state-card">
        <p>{{ i18n.translate('Computing match vectors against open listings...', 'ከክፍት ስራዎች ጋር በAI በማዛመድ ላይ...') }}</p>
      </div>

      <div *ngIf="!loading && listings.length === 0" class="card empty-card text-center">
        <h3>{{ i18n.translate('No recommendations available right now', 'ለጊዜው የተመከሩ ስራዎች የሉም') }}</h3>
        <p>{{ i18n.translate('Make sure your provider profile and skills are up-to-date.', 'የባለሙያ መገለጫዎን እና ክህሎቶችዎን ማዘመንዎን ያረጋግጡ።') }}</p>
        <a routerLink="/profile/provider" class="btn btn-primary" style="margin-top: 1rem;">{{ i18n.translate('Update My Profile & Skills', 'መገለጫዬን እና ክህሎቶቼን አዘምን') }}</a>
      </div>

      <div *ngIf="!loading && listings.length > 0" class="listings-grid">
        <div *ngFor="let l of listings; let i = index" class="card listing-card">
          <div class="listing-top">
            <span class="rank-tag">#{{ i + 1 }} {{ i18n.translate('Recommended', 'የተመከሩ') }}</span>
            <span class="badge" [ngClass]="{
              'badge-job': l.listingType === 'JOB',
              'badge-freelance': l.listingType === 'FREELANCE_PROJECT',
              'badge-local': l.listingType === 'LOCAL_SERVICE_REQUEST'
            }">
              {{ l.listingType === 'JOB' ? i18n.translate('Job', 'ስራ') : l.listingType === 'FREELANCE_PROJECT' ? i18n.translate('Freelance', 'ፍሪላንስ') : i18n.translate('Local Service', 'አካባቢያዊ አገልግሎት') }}
            </span>
          </div>

          <h3 class="listing-title">
            <a [routerLink]="['/listings', l.id]">{{ l.title }}</a>
          </h3>

          <p class="listing-desc">{{ l.description | slice:0:130 }}...</p>

          <div class="listing-skills-row" *ngIf="l.skills && l.skills.length > 0">
            <span *ngFor="let s of l.skills" class="skill-tag">
              {{ s.skillName }}
            </span>
          </div>

          <div class="listing-card-footer">
            <div class="rate-val">
              {{ l.budgetMax ? l.budgetMax + ' ' + l.currency : i18n.translate('Negotiable', 'በስምምነት') }}
            </div>
            <a [routerLink]="['/listings', l.id]" class="btn btn-primary btn-sm">{{ i18n.translate('Review & Apply →', 'ገምግምና አመልክት →') }}</a>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .recommended-page {
      padding: 2rem 1.5rem 4rem;
      display: flex;
      flex-direction: column;
      gap: 1.5rem;
    }
    .page-header h1 {
      margin-bottom: 0.25rem;
    }
    .page-header p {
      color: var(--color-slate);
      font-size: 0.925rem;
    }
    .state-card, .empty-card {
      padding: 3rem 2rem;
    }
    .listings-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
      gap: 1.25rem;
    }
    .listing-card {
      background: #FFFFFF;
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
    }
    .listing-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .rank-tag {
      font-weight: 800;
      color: var(--color-cyan);
      font-size: 0.75rem;
    }
    .listing-title {
      font-size: 1.05rem;
      line-height: 1.35;
    }
    .listing-title a {
      color: var(--color-charcoal);
    }
    .listing-title a:hover {
      color: var(--color-cyan);
    }
    .listing-desc {
      font-size: 0.825rem;
      color: #555;
      line-height: 1.45;
    }
    .listing-skills-row {
      display: flex;
      flex-wrap: wrap;
      gap: 0.35rem;
    }
    .skill-tag {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      font-size: 0.725rem;
      font-weight: 600;
      padding: 0.15rem 0.45rem;
      border-radius: 4px;
      color: var(--color-slate);
    }
    .listing-card-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: auto;
      padding-top: 0.75rem;
      border-top: 1px solid var(--color-border);
    }
    .rate-val {
      font-size: 0.925rem;
      font-weight: 700;
      color: var(--color-charcoal);
    }
  `]
})
export class RecommendedListingsComponent implements OnInit {
  listings: Listing[] = [];
  loading = false;

  constructor(private apiService: ApiService, public i18n: I18nService) {}

  ngOnInit(): void {
    this.loading = true;
    this.apiService.getRecommendedListings('ai', 10).subscribe({
      next: (res) => {
        this.listings = res || [];
        this.loading = false;
      },
      error: () => this.loading = false
    });
  }
}
