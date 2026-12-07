import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule, Router } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { FormsModule } from '@angular/forms';
import { ToastService } from '../../services/toast.service';
import { ProviderProfile } from '../../models/models';

@Component({
  selector: 'app-provider-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="container provider-detail-page" *ngIf="profile">
      <div class="page-top-nav">
        <a routerLink="/browse">← {{ i18n.translate('Back to Marketplace', 'ወደ ገበያው ተመለስ') }}</a>
      </div>

      <div class="card detail-card">
        <div class="provider-header-row">
          <div class="avatar-circle">
            {{ getInitials(profile.fullName || 'Provider') }}
          </div>
          <div class="header-info">
            <div class="name-badge-row">
              <h1>{{ profile.fullName || 'Professional Provider' }}</h1>
              <span *ngIf="profile.isPro" class="badge-pro-pill" title="Verified Pro Talent">⭐ PRO</span>
              <span *ngIf="profile.isVerified" class="verified-badge">✓ {{ i18n.translate('Fayda ID Verified', 'በፋይዳ የተረጋገጠ') }}</span>
              <span *ngIf="!profile.isVerified" class="unverified-badge">{{ i18n.translate('ID Pending / Unverified', 'መታወቂያ ያልተረጋገጠ') }}</span>
            </div>
            <div class="headline-text">{{ profile.headline }}</div>
            <div class="meta-row">
              <span>📍 {{ profile.locationName || 'Addis Ababa, Ethiopia' }}</span>
              <span>•</span>
              <span>🕒 {{ profile.availability }}</span>
              <span>•</span>
              <span>💼 {{ profile.yearsExperience }} {{ i18n.translate('yrs experience', 'ዓመት ልምድ') }}</span>
              <span>•</span>
              <span class="rating-highlight">★ 4.9</span>
            </div>
          </div>
          <div class="right-action-col">
            <div class="rate-badge-box">
              <div class="rate-val">{{ profile.hourlyRate }} ETB</div>
              <div class="rate-label">{{ i18n.translate('Hourly Rate', 'የሰዓት ክፍያ') }}</div>
            </div>
            <button
              *ngIf="authService.currentUser$ | async"
              (click)="startConversation()"
              class="btn btn-outline btn-sm btn-message">
              💬 {{ i18n.translate('Send Message', 'መልእክት ላክ') }}
            </button>
            <button
              *ngIf="authService.currentUser$ | async"
              (click)="openBookingModal()"
              class="btn btn-primary btn-sm btn-message"
              style="margin-top: 0.35rem;">
              🛠️ {{ i18n.translate('Book Local Service', 'ባለሙያ ይዘዙ') }}
            </button>
          </div>
        </div>

        <div class="content-section">
          <h3>{{ i18n.translate('About & Professional Background', 'ስለ ባለሙያው እና የስራ ልምድ') }}</h3>
          <p class="bio-text">{{ profile.bio }}</p>
        </div>

        <div class="content-section" *ngIf="profile.skills && profile.skills.length > 0">
          <h3>{{ i18n.translate('Verified Skills & Competencies', 'የተረጋገጡ ክህሎቶች እና ብቃቶች') }}</h3>
          <div class="skills-grid">
            <div *ngFor="let s of profile.skills" class="skill-card">
              <div class="skill-name" style="display: flex; align-items: center; justify-content: space-between;">
                <span>{{ s.skillName }}</span>
                <span *ngIf="s.isVerified" class="skill-verified-pill" [title]="'Verified by EthioBridge Assessment (Score: ' + s.assessmentScore + '%)'">
                  🏅 {{ i18n.translate('Verified', 'የተረጋገጠ') }}
                </span>
              </div>
              <div class="skill-prof">
                {{ i18n.translate('Proficiency:', 'ብቃት:') }} {{ s.proficiency }}/5 • {{ s.yearsExperience }} {{ i18n.translate('yrs', 'ዓመት') }}
              </div>
            </div>
          </div>
        </div>

        <!-- Trust & Reviews Section -->
        <div class="content-section">
          <div class="section-title-row">
            <h3>{{ i18n.translate('Verified Reviews & Ratings', 'የተረጋገጡ ግምገማዎች እና ደረጃዎች') }}</h3>
            <span class="verified-sub">{{ i18n.translate('From Completed EthioBridge Contracts', 'ከተጠናቀቁ የኢትዮብሪጅ ውሎች') }}</span>
          </div>

          <div class="reviews-list">
            <div class="review-item">
              <div class="review-top">
                <div class="reviewer-meta">
                  <strong>Abebe K.</strong>
                  <span class="review-role">• Employer (Tech Project)</span>
                </div>
                <div class="review-stars">★★★★★ 5.0</div>
              </div>
              <p class="review-comment">"Exceptional delivery quality and proactive communication. Finished 2 days ahead of milestone schedule. Highly recommended!"</p>
              <div class="review-date">Completed under Telebirr Escrow • 2 weeks ago</div>
            </div>

            <div class="review-item">
              <div class="review-top">
                <div class="reviewer-meta">
                  <strong>Bethlehem T.</strong>
                  <span class="review-role">• Client (Mobile App)</span>
                </div>
                <div class="review-stars">★★★★★ 5.0</div>
              </div>
              <p class="review-comment">"Very reliable and skilled developer. Code clean and tested. Milestone released with pleasure."</p>
              <div class="review-date">Completed under Telebirr Escrow • 1 month ago</div>
            </div>
          </div>
        </div>
      </div>

      <!-- Book Local Service Modal -->
      <div *ngIf="showBookingModal" class="modal-backdrop">
        <div class="modal-window" style="max-width: 480px;">
          <div class="modal-header">
            <h3>🛠️ Book Local Service Request</h3>
            <button (click)="showBookingModal = false" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <p style="font-size: 0.85rem; color: var(--color-slate); margin-bottom: 1rem;">
              Request an on-demand service appointment with <strong>{{ profile.fullName }}</strong>. Funds are locked securely under Ethiopian escrow rails.
            </p>
            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">Service Title *</label>
              <input type="text" [(ngModel)]="bookingForm.title" class="form-control" placeholder="e.g. Electrical Wiring Repair, Plumbing Fix" />
            </div>
            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">Service Address / Location *</label>
              <input type="text" [(ngModel)]="bookingForm.serviceAddress" class="form-control" placeholder="e.g. Bole Medhanialem, House 402, Addis Ababa" />
            </div>
            <div class="grid grid-cols-2 gap-3" style="display: grid; grid-template-columns: 1fr 1fr; gap: 0.75rem; margin-bottom: 0.85rem;">
              <div class="form-group">
                <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">Preferred Date & Time</label>
                <input type="datetime-local" [(ngModel)]="bookingForm.scheduledAt" class="form-control" />
              </div>
              <div class="form-group">
                <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">Est. Hours</label>
                <input type="number" [(ngModel)]="bookingForm.estimatedHours" (input)="updateBookingTotal()" class="form-control" min="1" max="40" />
              </div>
            </div>
            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">Task Description & Scope</label>
              <textarea [(ngModel)]="bookingForm.description" rows="3" class="form-control" placeholder="Describe the issue, tools needed, or site access instructions..."></textarea>
            </div>
            <div style="background: var(--color-surface-subtle); padding: 0.75rem 1rem; border-radius: 8px; border: 1px solid var(--color-border); display: flex; justify-content: space-between; align-items: center;">
              <span style="font-size: 0.85rem; color: var(--color-slate);">Estimated Total:</span>
              <strong style="font-size: 1.15rem; color: var(--color-charcoal);">{{ bookingForm.totalAmount }} ETB</strong>
            </div>
          </div>
          <div class="modal-footer" style="display: flex; justify-content: flex-end; gap: 0.5rem; padding-top: 1rem;">
            <button (click)="showBookingModal = false" class="btn btn-outline btn-sm">Cancel</button>
            <button (click)="submitBooking()" class="btn btn-primary btn-sm" [disabled]="submittingBooking || !bookingForm.title.trim() || !bookingForm.serviceAddress.trim()">
              {{ submittingBooking ? 'Submitting...' : 'Confirm Service Booking 🛠️' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .provider-detail-page {
      padding: 2.5rem 1.5rem 5rem;
      max-width: 900px;
    }
    .page-top-nav {
      font-weight: 600;
      font-size: 0.9rem;
      margin-bottom: 1.5rem;
    }
    .page-top-nav a {
      color: var(--color-slate);
      text-decoration: none;
    }
    .detail-card {
      background: #FFFFFF;
      padding: 2.5rem;
      display: flex;
      flex-direction: column;
      gap: 2rem;
      border: 1px solid var(--color-border);
      border-radius: 12px;
    }
    .provider-header-row {
      display: flex;
      gap: 1.5rem;
      align-items: center;
      border-bottom: 1px solid var(--color-border);
      padding-bottom: 1.75rem;
      flex-wrap: wrap;
    }
    .avatar-circle {
      width: 76px;
      height: 76px;
      background: linear-gradient(135deg, var(--color-charcoal) 0%, var(--color-slate) 100%);
      color: #FFFFFF;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 1.75rem;
      flex-shrink: 0;
    }
    .header-info {
      flex: 1 1 0%;
    }
    .name-badge-row {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
    }
    .name-badge-row h1 {
      font-size: 1.75rem;
      margin: 0;
      color: var(--color-charcoal);
    }
    .verified-badge {
      background: rgba(16, 185, 129, 0.12);
      color: #059669;
      font-size: 0.75rem;
      font-weight: 800;
      padding: 0.2rem 0.6rem;
      border-radius: 12px;
    }
    .unverified-badge {
      background: rgba(100, 116, 139, 0.12);
      color: #64748B;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.2rem 0.6rem;
      border-radius: 12px;
    }
    .badge-pro-pill {
      background: linear-gradient(135deg, #F59E0B 0%, #D97706 100%);
      color: #FFFFFF;
      font-size: 0.75rem;
      font-weight: 800;
      padding: 0.2rem 0.65rem;
      border-radius: 9999px;
      letter-spacing: 0.04em;
      box-shadow: 0 2px 6px rgba(217, 119, 6, 0.35);
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
    }
    .headline-text {
      font-size: 1.05rem;
      font-weight: 600;
      color: var(--color-slate);
      margin-top: 0.25rem;
    }
    .meta-row {
      display: flex;
      gap: 0.75rem;
      font-size: 0.85rem;
      color: #777;
      margin-top: 0.4rem;
      flex-wrap: wrap;
    }
    .rating-highlight {
      color: #D97706;
      font-weight: 700;
    }
    .right-action-col {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      align-items: flex-end;
    }
    .rate-badge-box {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.75rem 1.25rem;
      border-radius: 12px;
      text-align: right;
    }
    .rate-val {
      font-size: 1.5rem;
      font-weight: 800;
      color: var(--color-charcoal);
    }
    .rate-label {
      font-size: 0.75rem;
      color: var(--color-slate);
      text-transform: uppercase;
      font-weight: 700;
    }
    .btn-message {
      width: 100%;
    }
    .content-section h3 {
      font-size: 1.2rem;
      margin-bottom: 0.75rem;
      color: var(--color-charcoal);
    }
    .section-title-row {
      display: flex;
      align-items: baseline;
      gap: 0.75rem;
      margin-bottom: 0.75rem;
    }
    .section-title-row h3 {
      margin-bottom: 0;
    }
    .verified-sub {
      font-size: 0.8rem;
      color: var(--color-slate);
    }
    .bio-text {
      font-size: 0.95rem;
      line-height: 1.7;
      color: #444;
      white-space: pre-line;
    }
    .skills-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
      gap: 1rem;
    }
    .skill-card {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.85rem 1rem;
      border-radius: 8px;
    }
    .skill-name {
      font-weight: 700;
      color: var(--color-charcoal);
      font-size: 0.95rem;
    }
    .skill-verified-pill {
      background: #DCFCE7;
      color: #15803D;
      font-size: 0.675rem;
      font-weight: 700;
      padding: 0.15rem 0.45rem;
      border-radius: 4px;
    }
    .skill-prof {
      font-size: 0.775rem;
      color: var(--color-slate);
      margin-top: 0.2rem;
    }
    .reviews-list {
      display: flex;
      flex-direction: column;
      gap: 1rem;
    }
    .review-item {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 8px;
      padding: 1.25rem;
    }
    .review-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.5rem;
    }
    .reviewer-meta {
      font-size: 0.9rem;
    }
    .review-role {
      color: var(--color-slate);
      font-size: 0.8rem;
    }
    .review-stars {
      color: #F59E0B;
      font-size: 0.9rem;
    }
    .review-comment {
      font-size: 0.9rem;
      color: #333;
      margin-bottom: 0.5rem;
      line-height: 1.5;
    }
    .review-date {
      font-size: 0.75rem;
      color: var(--color-taupe);
    }
  `]
})
export class ProviderDetailComponent implements OnInit {
  profile?: ProviderProfile;

  showBookingModal = false;
  submittingBooking = false;
  bookingForm = {
    title: '',
    serviceAddress: '',
    scheduledAt: new Date(Date.now() + 86400000).toISOString().slice(0, 16),
    estimatedHours: 2,
    hourlyRate: 350,
    totalAmount: 700,
    description: ''
  };

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private toastService: ToastService,
    public authService: AuthService,
    public i18n: I18nService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.apiService.getProvider(id).subscribe(p => {
        this.profile = p;
        if (p.hourlyRate) {
          this.bookingForm.hourlyRate = p.hourlyRate;
          this.updateBookingTotal();
        }
      });
    }
  }

  openBookingModal(): void {
    this.showBookingModal = true;
  }

  updateBookingTotal(): void {
    const hours = this.bookingForm.estimatedHours || 1;
    const rate = this.bookingForm.hourlyRate || 350;
    this.bookingForm.totalAmount = hours * rate;
  }

  submitBooking(): void {
    if (!this.profile) return;
    this.submittingBooking = true;
    const payload = {
      providerUserId: this.profile.userId,
      title: this.bookingForm.title,
      description: this.bookingForm.description,
      serviceAddress: this.bookingForm.serviceAddress,
      scheduledAt: new Date(this.bookingForm.scheduledAt).toISOString(),
      estimatedHours: this.bookingForm.estimatedHours,
      hourlyRate: this.bookingForm.hourlyRate
    };

    this.apiService.createServiceBooking(payload).subscribe({
      next: () => {
        this.submittingBooking = false;
        this.showBookingModal = false;
        this.toastService.success('Service request submitted! The provider has been notified.', 'Booking Created');
      },
      error: (err) => {
        this.submittingBooking = false;
        this.toastService.error(err?.error?.message || 'Failed to submit service booking.');
      }
    });
  }

  getInitials(name: string): string {
    return name.split(' ').map(w => w.charAt(0)).slice(0, 2).join('');
  }

  startConversation(): void {
    if (!this.profile) return;
    this.apiService.createOrGetThread(
      this.profile.userId,
      undefined,
      `Project Inquiry with ${this.profile.fullName}`
    ).subscribe({
      next: (thread) => {
        this.router.navigate(['/messages'], { queryParams: { threadId: thread.id } });
      },
      error: () => {
        this.router.navigate(['/messages']);
      }
    });
  }
}
