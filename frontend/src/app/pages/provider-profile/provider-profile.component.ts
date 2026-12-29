import { Component, OnInit, OnDestroy, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';
import { ProviderProfile, Location, Skill, ProviderSkill } from '../../models/models';

@Component({
  selector: 'app-provider-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container profile-page">
      <div class="profile-header flex justify-between items-center" style="flex-wrap: wrap; gap: 1rem;">
        <div>
          <div style="display: flex; align-items: center; gap: 0.75rem;">
            <h1>Provider Profile & Skills</h1>
            <span *ngIf="profile?.isPro" class="badge-pro-pillar">
              ⭐ PRO TALENT
            </span>
          </div>
          <p>Your profile is analyzed by the AI engine to recommend jobs, freelance contracts, and local services</p>
        </div>
        <div *ngIf="profile?.isPro" class="pro-membership-pill">
          <span class="pro-icon">⭐</span>
          <div>
            <strong>EthioBridge Pro Active</strong>
            <small *ngIf="profile?.proExpiresAt"> • Renews {{ profile?.proExpiresAt | date:'mediumDate' }}</small>
          </div>
        </div>
      </div>

      <div *ngIf="savedSuccess" class="alert-success" style="margin-bottom: 1.5rem;">
        Profile and skills successfully updated!
      </div>

      <!-- Loading State Skeleton -->
      <div *ngIf="loadingProfile && !profile" class="card" style="padding: 2.5rem; text-align: center; margin-bottom: 1.5rem;">
        <div style="font-size: 2.5rem; animation: spin 1s linear infinite; display: inline-block; margin-bottom: 1rem;">⏳</div>
        <h3 style="margin-bottom: 0.5rem; color: var(--color-charcoal);">Loading Provider Profile & Skills...</h3>
        <p style="color: var(--color-slate); font-size: 0.9rem;">Connecting to Ethiopian talent cloud...</p>
      </div>

      <!-- Load Error Fallback -->
      <div *ngIf="loadError && !profile" class="card" style="padding: 2rem; border-left: 4px solid var(--color-danger); margin-bottom: 1.5rem;">
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
          <div>
            <h3 style="color: var(--color-danger); margin-bottom: 0.25rem;">⚠️ Unable to retrieve profile data from server</h3>
            <p style="color: var(--color-slate); font-size: 0.85rem; margin: 0;">{{ loadError }}</p>
          </div>
          <div style="display: flex; gap: 0.5rem;">
            <button (click)="retryLoadProfile()" class="btn btn-primary btn-sm">🔄 Retry</button>
            <button (click)="initializeLocalProfile()" class="btn btn-secondary btn-sm">Create / Edit Here</button>
          </div>
        </div>
      </div>

      <div class="profile-layout" *ngIf="profile">
        <!-- Main Profile Form -->
        <div class="card form-column">
          <h3>Personal & Professional Details</h3>

          <div class="form-group">
            <label class="form-label">Professional Headline</label>
            <input type="text" [(ngModel)]="profile.headline" class="form-input" placeholder="e.g. Senior Java Backend Specialist" />
          </div>

          <div class="form-group">
            <label class="form-label">Biography & Overview</label>
            <textarea [(ngModel)]="profile.bio" rows="4" class="form-textarea" placeholder="Detail your background, industry experience, and strengths..."></textarea>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="form-group">
              <label class="form-label">Years of Experience</label>
              <input type="number" [(ngModel)]="profile.yearsExperience" class="form-input" min="0" />
            </div>

            <div class="form-group">
              <label class="form-label">Location (City / Zone)</label>
              <select [(ngModel)]="locationSelectValue" class="form-select">
                <option [ngValue]="null">Select location...</option>
                <option *ngFor="let loc of locations" [ngValue]="loc.id">{{ loc.name }} ({{ loc.region }})</option>
                <option value="__OTHER__">➕ Other (Add custom location...)</option>
              </select>
              <div *ngIf="locationSelectValue === '__OTHER__'" style="margin-top: 0.45rem; display: flex; flex-direction: column; gap: 0.35rem;">
                <input type="text" [(ngModel)]="customLocationName" class="form-input" placeholder="City / Area (e.g. Bishoftu, Bole Bulbula)..." />
                <input type="text" [(ngModel)]="customLocationRegion" class="form-input" placeholder="Region (optional, e.g. Oromia, Addis Ababa)" />
              </div>
            </div>
          </div>

          <div class="grid grid-cols-3 gap-4">
            <div class="form-group">
              <label class="form-label">Availability</label>
              <select [(ngModel)]="availabilitySelectValue" class="form-select">
                <option value="FULL_TIME">Full Time</option>
                <option value="PART_TIME">Part Time</option>
                <option value="HOURLY">Hourly / Consulting</option>
                <option value="ONE_OFF">One-Off Gigs</option>
                <option value="UNAVAILABLE">Unavailable</option>
                <option value="__OTHER__">➕ Other (Specify custom...)</option>
              </select>
              <input
                *ngIf="availabilitySelectValue === '__OTHER__'"
                type="text"
                [(ngModel)]="customAvailability"
                class="form-input"
                style="margin-top: 0.45rem;"
                placeholder="e.g. Weekends Only, Night Shift..."
              />
            </div>

            <div class="form-group">
              <label class="form-label">Hourly Rate (ETB)</label>
              <input type="number" [(ngModel)]="profile.hourlyRate" class="form-input" placeholder="e.g. 750" />
            </div>

            <div class="form-group">
              <label class="form-label">Primary Category Focus</label>
              <select [(ngModel)]="profile.categoryFocus" class="form-select">
                <option value="ANY">Any / All Pillars</option>
                <option value="EMPLOYMENT">Employment (Jobs)</option>
                <option value="FREELANCING">Freelancing</option>
                <option value="LOCAL_SERVICE">Local Services</option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="form-group">
              <label class="form-label">Profile Avatar / Headshot URL</label>
              <input type="url" [(ngModel)]="profile.avatarUrl" class="form-input" placeholder="https://... or photo link" />
            </div>

            <div class="form-group">
              <label class="form-label">Portfolio / GitHub / Work Link</label>
              <input type="url" [(ngModel)]="profile.portfolioUrl" class="form-input" placeholder="https://github.com/... or portfolio" />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="form-group">
              <label class="form-label">Education & Certifications</label>
              <input type="text" [(ngModel)]="profile.education" class="form-input" placeholder="e.g. BSc Computer Science - AAU, TVET Certified" />
            </div>

            <div class="form-group">
              <label class="form-label">Languages Spoken</label>
              <input type="text" [(ngModel)]="profile.languages" class="form-input" placeholder="e.g. Amharic, English, Afaan Oromoo" />
            </div>
          </div>

          <!-- CV / Resume Upload & Skill Auto-Detection Box -->
          <div class="card" style="background: var(--color-surface-subtle); border: 2px dashed var(--color-border); padding: 1.25rem; border-radius: 8px; margin: 1rem 0;">
            <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
              <div>
                <strong style="display: flex; align-items: center; gap: 0.4rem; font-size: 0.95rem;">
                  📄 Auto-Fill Profile from CV / Resume (NLP Resume AI Scanner)
                </strong>
                <small style="color: var(--color-slate);">Powered by external Neural Language Processing Resume AI. Automatically extracts semantic skills, experience, and contact details.</small>
              </div>
              <label class="btn btn-secondary btn-sm" style="cursor: pointer; margin: 0;">
                {{ parsingCv ? 'Parsing Document...' : 'Choose CV File' }}
                <input type="file" (change)="onCvFileSelected($event)" accept=".pdf,.docx,.txt" style="display: none;" [disabled]="parsingCv" />
              </label>
            </div>
            <div *ngIf="cvParsedResult" style="margin-top: 1rem; padding-top: 0.75rem; border-top: 1px solid var(--color-border); font-size: 0.85rem;">
              
              <!-- Rejection Banner (Candidate Name Mismatch or Verification Failed) -->
              <div *ngIf="!cvParsedResult.isValid" style="background: #FEF2F2; border: 1.5px solid #F87171; border-radius: 8px; padding: 1rem; margin-bottom: 1rem; color: #991B1B;">
                <div style="display: flex; align-items: flex-start; gap: 0.75rem;">
                  <span style="font-size: 1.4rem; line-height: 1; color: #DC2626;">✕</span>
                  <div style="flex: 1;">
                    <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; margin-bottom: 0.25rem;">
                      <strong style="font-size: 0.95rem; color: #B91C1C;">
                        CV Verification Failed: Candidate Name Mismatch
                      </strong>
                      <span class="badge" style="background: #DC2626; color: #fff; font-size: 0.72rem; padding: 0.2rem 0.5rem; border-radius: 4px;">
                        REJECTED
                      </span>
                    </div>
                    <p style="margin: 0 0 0.5rem 0; font-size: 0.82rem; color: #7F1D1D; line-height: 1.4;">
                      {{ cvParsedResult.failureReason || 'Candidate name on this document does not match your registered profile name. EthioBridge requires that uploaded credentials strictly belong to the account holder.' }}
                    </p>
                    <div style="display: flex; flex-wrap: wrap; gap: 0.6rem; font-size: 0.8rem; background: #FFF5F5; padding: 0.5rem 0.75rem; border-radius: 6px; border: 1px dashed #FCA5A5;">
                      <div>
                        <span style="color: #64748B;">Registered User:</span>
                        <strong style="color: #1E293B; margin-left: 0.25rem;">{{ cvParsedResult.registeredName || profile?.fullName || 'Current User' }}</strong>
                      </div>
                      <div style="color: #CBD5E1;">|</div>
                      <div>
                        <span style="color: #64748B;">CV Candidate Name:</span>
                        <strong style="color: #DC2626; margin-left: 0.25rem;">{{ cvParsedResult.detectedCandidateName || 'Unspecified / Missing' }}</strong>
                      </div>
                      <div *ngIf="cvParsedResult.nameMatchScore !== undefined" style="color: #CBD5E1;">|</div>
                      <div *ngIf="cvParsedResult.nameMatchScore !== undefined">
                        <span style="color: #64748B;">Patronymic Similarity:</span>
                        <strong style="color: #DC2626; margin-left: 0.25rem;">{{ cvParsedResult.nameMatchScore * 100 | number:'1.0-0' }}%</strong>
                        <span style="font-size: 0.7rem; color: #94A3B8;"> (70% required)</span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Success Banner (When identity & multi-criteria validation passes) -->
              <div *ngIf="cvParsedResult.isValid" style="background: #ECFDF5; border: 1.5px solid #10B981; border-radius: 8px; padding: 0.85rem 1rem; margin-bottom: 1rem; color: #065F46;">
                <div style="display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.5rem;">
                  <div style="display: flex; align-items: center; gap: 0.6rem;">
                    <span style="font-size: 1.3rem; color: #059669;">✓</span>
                    <div>
                      <strong style="font-size: 0.92rem; display: block; color: #065F46;">Successfully verified and scanned your CV!</strong>
                      <span style="font-size: 0.8rem; color: #047857;">
                        Candidate name <strong>{{ cvParsedResult.detectedCandidateName }}</strong> matches your registered account. All validation criteria passed.
                      </span>
                    </div>
                  </div>
                  <span *ngIf="cvParsedResult.source === 'NLP_RESUME_AI'" class="badge badge-job" style="font-size: 0.75rem; background: #059669; color: #fff;">
                    🧠 Neural NLP Scanner Verified
                  </span>
                </div>
              </div>

              <!-- Multi-Criteria Audit Checklist -->
              <div *ngIf="cvParsedResult.validationChecks && cvParsedResult.validationChecks.length > 0" style="background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 6px; padding: 0.75rem; margin-bottom: 0.85rem;">
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem; border-bottom: 1px solid #E2E8F0; padding-bottom: 0.35rem;">
                  <span style="font-weight: 700; font-size: 0.78rem; color: #334155; text-transform: uppercase; letter-spacing: 0.04em;">
                    📋 AI Document & Identity Audit Checklist
                  </span>
                  <span [style.color]="cvParsedResult.isValid ? '#059669' : '#DC2626'" style="font-weight: 700; font-size: 0.75rem;">
                    {{ cvParsedResult.isValid ? '✓ ALL CRITERIA VERIFIED' : '✕ VERIFICATION REJECTED' }}
                  </span>
                </div>
                <div style="display: flex; flex-direction: column; gap: 0.35rem;">
                  <div *ngFor="let check of cvParsedResult.validationChecks" style="display: flex; align-items: flex-start; gap: 0.5rem; font-size: 0.78rem;">
                    <span *ngIf="check.status === 'PASS'" style="color: #059669; font-weight: 700; min-width: 45px;">[PASS]</span>
                    <span *ngIf="check.status === 'FAIL'" style="color: #DC2626; font-weight: 700; min-width: 45px;">[FAIL]</span>
                    <span *ngIf="check.status === 'WARN'" style="color: #D97706; font-weight: 700; min-width: 45px;">[WARN]</span>
                    <span *ngIf="check.status === 'INFO'" style="color: #64748B; font-weight: 700; min-width: 45px;">[INFO]</span>
                    <div style="flex: 1;">
                      <strong style="color: #1E293B;">{{ check.name }}:</strong>
                      <span style="color: #475569; margin-left: 0.25rem;">{{ check.detail }}</span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- AI Match Score & Summary if provided by model -->
              <div *ngIf="cvParsedResult.score || cvParsedResult.summary" style="background: #F8FAFC; border: 1px solid #E2E8F0; padding: 0.75rem; border-radius: 6px; margin-bottom: 0.75rem;">
                <div *ngIf="cvParsedResult.score" style="display: flex; gap: 0.5rem; align-items: center; margin-bottom: 0.4rem;">
                  <strong style="color: #4F46E5;">Semantic Fit Score: {{ cvParsedResult.score }}%</strong>
                  <span *ngIf="cvParsedResult.category" style="color: #64748B;">• {{ cvParsedResult.category }} Specialist</span>
                </div>
                <p *ngIf="cvParsedResult.summary" style="margin: 0; color: #334155; font-size: 0.8rem; line-height: 1.4;">
                  {{ cvParsedResult.summary }}
                </p>
              </div>

              <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 0.75rem; background: var(--color-surface-subtle); padding: 0.75rem; border-radius: 6px; margin-bottom: 0.75rem;">
                <div *ngIf="cvParsedResult.email">
                  <span style="font-size: 0.75rem; color: #64748B; display: block;">Extracted Email</span>
                  <strong>{{ cvParsedResult.email }}</strong>
                </div>
                <div *ngIf="cvParsedResult.phone">
                  <span style="font-size: 0.75rem; color: #64748B; display: block;">Extracted Phone</span>
                  <strong>{{ cvParsedResult.phone }}</strong>
                </div>
                <div>
                  <span style="font-size: 0.75rem; color: #64748B; display: block;">Estimated Experience</span>
                  <strong>{{ cvParsedResult.yearsExperience || 1 }} Years</strong>
                </div>
                <div *ngIf="cvParsedResult.education && cvParsedResult.education.length > 0">
                  <span style="font-size: 0.75rem; color: #64748B; display: block;">Detected Education</span>
                  <strong>{{ cvParsedResult.education[0] }}</strong>
                </div>
              </div>

              <div *ngIf="cvParsedResult.skills && cvParsedResult.skills.length > 0" style="margin-bottom: 0.75rem;">
                <span style="font-size: 0.75rem; color: #64748B; display: block; margin-bottom: 0.35rem;">Detected Skills ({{ cvParsedResult.skills.length }}):</span>
                <div style="display: flex; flex-wrap: wrap; gap: 0.35rem;">
                  <span *ngFor="let sk of cvParsedResult.skills" class="badge-tech" style="font-size: 0.75rem;">
                    {{ sk.skillName }}
                  </span>
                </div>
              </div>

              <div style="display: flex; gap: 0.5rem; align-items: center; flex-wrap: wrap; margin-top: 0.5rem;">
                <button type="button" 
                        (click)="applyCvDetectedData()" 
                        class="btn btn-primary btn-xs"
                        [disabled]="!cvParsedResult.isValid"
                        [title]="cvParsedResult.isValid ? 'Apply skills to profile draft' : 'Disabled: Candidate name mismatch. Cannot apply third-party CV data.'">
                  ✓ Confirm & Apply Skills to Profile
                </button>
                <label *ngIf="!cvParsedResult.isValid" class="btn btn-secondary btn-xs" style="cursor: pointer; margin: 0;">
                  ↻ Re-Upload My Own CV
                  <input type="file" (change)="onCvFileSelected($event)" accept=".pdf,.docx,.txt" style="display: none;" [disabled]="parsingCv" />
                </label>
                <button type="button" (click)="cvParsedResult = null" class="btn btn-outline btn-xs">
                  Discard
                </button>
              </div>
            </div>
          </div>

          <div class="form-section-divider"></div>

          <!-- Skills Manager -->
          <div class="skills-management-section">
            <h3>Skills & Competencies</h3>
            <p class="section-hint">Add key technical or trade competencies with your proficiency level (1 to 5).</p>

            <div class="add-skill-row">
              <select [(ngModel)]="selectedSkillId" class="form-select flex-1">
                <option [ngValue]="null">Select a skill from catalog...</option>
                <option *ngFor="let s of catalogSkills" [ngValue]="s.id">{{ s.name }} ({{ s.category }})</option>
                <option value="__OTHER__">➕ Other (Add custom skill...)</option>
              </select>

              <input
                *ngIf="selectedSkillId === '__OTHER__'"
                type="text"
                [(ngModel)]="customSkillInput"
                (keyup.enter)="addSkill()"
                class="form-input flex-1"
                placeholder="Enter custom skill name..."
              />

              <select [(ngModel)]="skillProficiency" class="form-select" style="width: 150px;">
                <option [ngValue]="5">5 - Expert</option>
                <option [ngValue]="4">4 - Advanced</option>
                <option [ngValue]="3">3 - Intermediate</option>
                <option [ngValue]="2">2 - Basic</option>
                <option [ngValue]="1">1 - Novice</option>
              </select>

              <input type="number" [(ngModel)]="skillYears" class="form-input" style="width: 110px;" placeholder="Years" min="0" step="0.5" />

              <button (click)="addSkill()" [disabled]="!canAddProfileSkill()" class="btn btn-secondary">+ Add</button>
            </div>

            <div class="skills-list" *ngIf="profile.skills && profile.skills.length > 0">
              <div *ngFor="let s of profile.skills; let i = index" class="skill-row-item">
                <div style="display: flex; flex-direction: column; gap: 0.25rem;">
                  <div style="display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap;">
                    <strong>{{ s.skillName || 'Skill #' + s.skillId }}</strong>
                    <span *ngIf="s.isVerified" class="badge-skill-verified">
                      🏅 {{ i18n.translate('Verified Expert', 'የተረጋገጠ ባለሙያ') }} ({{ s.assessmentScore }}%)
                    </span>
                    <button
                      *ngIf="!s.isVerified"
                      type="button"
                      [disabled]="loadingQuizSkillId === s.skillId"
                      (click)="startAssessmentForSkill(s)"
                      class="btn-take-quiz">
                      {{ loadingQuizSkillId === s.skillId ? '⏳ Preparing Questions...' : ('🎯 ' + i18n.translate('Take Assessment Quiz', 'የብቃት ፈተና ውሰድ')) }}
                    </button>
                  </div>
                  <span class="skill-meta-tag">Proficiency: {{ s.proficiency }}/5 • {{ s.yearsExperience }} yrs</span>
                </div>
                <button (click)="removeSkill(i)" class="btn-remove">✕</button>
              </div>
            </div>
          </div>

          <div class="flex justify-between items-center" style="margin-top: 2rem;">
            <button (click)="saveProfile()" [disabled]="saving" class="btn btn-primary">
              {{ saving ? 'Saving Changes...' : 'Save Profile & Skills' }}
            </button>
          </div>

          <div style="margin-top: 2rem; padding-top: 1.5rem; border-top: 1px solid var(--color-border);">
            <h4 style="margin: 0 0 0.75rem;">{{ i18n.translate('Account Security — Change Password', 'የመለያ ደህንነት — የይለፍ ቃል ቀይር') }}</h4>
            <div style="display: flex; gap: 0.75rem; flex-wrap: wrap; align-items: center;">
              <input type="password" [(ngModel)]="currentPassword" [placeholder]="i18n.translate('Current password', 'የአሁኑ የይለፍ ቃል')" class="form-input" style="flex: 1; min-width: 160px;" />
              <input type="password" [(ngModel)]="newPassword" [placeholder]="i18n.translate('New password (min 6 chars)', 'አዲስ የይለፍ ቃል (ቢያንስ 6 ፊደላት)')" class="form-input" style="flex: 1; min-width: 180px;" />
              <button type="button" (click)="updatePassword()" [disabled]="changingPassword" class="btn btn-outline">
                {{ changingPassword ? i18n.translate('Updating...', 'በማዘመን ላይ...') : i18n.translate('Update Password', 'የይለፍ ቃል አዘምን') }}
              </button>
            </div>
          </div>
        </div>

        <!-- Preview & Monetization Column -->
        <div class="preview-column">
          <!-- 1. Connects (Proposal Tokens) Card -->
          <div class="card preview-card connects-status-card">
            <div class="flex justify-between items-center">
              <h3>🪙 {{ i18n.translate('Proposal Connects', 'የማመልከቻ ነጥቦች') }}</h3>
              <span class="badge badge-job">{{ profile.isPro ? 'Pro: 1/app' : 'Standard: 2/app' }}</span>
            </div>
            <div class="connects-number-display">
              <span class="connects-num">{{ profile.connectsBalance ?? 20 }}</span>
              <span class="connects-label">{{ i18n.translate('Connects Available', 'ቀሪ ነጥቦች') }}</span>
            </div>
            <p class="preview-hint">
              {{ i18n.translate('Connects are consumed when submitting proposals. Recharged instantly via Telebirr.', 'ማመልከቻ ሲያስገቡ ነጥቦች ይቀነሳሉ። በቴሌብር ወዲያውኑ መግዛት ይችላሉ።') }}
            </p>
            <button type="button" (click)="openTopupModal()" class="btn btn-primary w-full">
              ⚡ {{ i18n.translate('Top Up Connects', 'ነጥብ ይግዙ') }}
            </button>
          </div>

          <!-- 2. EthioBridge Pro Talent Card -->
          <div class="card preview-card pro-card" [class.pro-active]="profile.isPro">
            <div class="flex justify-between items-center">
              <h3>⭐ {{ i18n.translate('EthioBridge Pro', 'ኢትዮብሪጅ ፕሮ') }}</h3>
              <span class="badge" [ngClass]="profile.isPro ? 'badge-status-open' : 'badge-local'">
                {{ profile.isPro ? 'ACTIVE' : 'UPGRADE' }}
              </span>
            </div>
            <div *ngIf="profile.isPro" class="pro-active-info">
              <p class="pro-tagline">✓ {{ i18n.translate('Verified Pro Talent Badge Active', 'የተረጋገጠ የፕሮ ባለሙያ ባጅ ነቅቷል') }}</p>
              <small class="text-slate">{{ i18n.translate('Renews:', 'የሚያበቃው:') }} {{ profile.proExpiresAt | date:'mediumDate' }}</small>
            </div>
            <div *ngIf="!profile.isPro" class="pro-upgrade-info">
              <p class="pro-tagline">{{ i18n.translate('Boost your earnings with Pro perks for 299 ETB/mo:', 'በወር 299 ብር ገቢዎን ያሳድጉ፡') }}</p>
              <ul class="pro-perks-list">
                <li>⭐ {{ i18n.translate('Verified Pro Talent Badge on Profile', 'በመገለጫዎ ላይ የፕሮ ባለሙያ ባጅ') }}</li>
                <li>🎯 {{ i18n.translate('50% Discount on proposal tokens (1 Connect/app)', '50% ቅናሽ በማመልከቻ ነጥቦች (1 ነጥብ በስራ)') }}</li>
                <li>🪙 {{ i18n.translate('+30 Bonus Connects added immediately', '+30 ነፃ የማመልከቻ ነጥቦች ወዲያውኑ') }}</li>
                <li>📈 {{ i18n.translate('Priority ranking in AI Candidate recommendations', 'በ AI እጩዎች ዝርዝር ውስጥ ቀዳሚነት') }}</li>
              </ul>
              <button type="button" (click)="subscribePro()" class="btn btn-secondary w-full" style="margin-top: 1rem;">
                ⭐ {{ i18n.translate('Upgrade to Pro (299 ETB via Telebirr / Chapa)', 'ወደ ፕሮ ያሳድጉ (299 ብር በቴሌብር / ቻፓ)') }}
              </button>
            </div>
          </div>

          <!-- 3. AI Vector Representation -->
          <div class="card preview-card">
            <h3>AI Vector Representation</h3>
            <p class="preview-hint">This synthesized text is computed by the backend and embedded into the vector space for matching:</p>
            <div class="vector-text-box">
              {{ profile.profileText || 'Fill in your headline, bio, and skills to generate embedding text.' }}
            </div>
            <div class="preview-meta">
              <span>Embedding Engine: paraphrase-multilingual-MiniLM-L12-v2</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Connects Top-Up Modal -->
      <div *ngIf="showTopupModal" class="modal-backdrop">
        <div class="modal-content">
          <div class="flex justify-between items-center" style="margin-bottom: 1.5rem;">
            <h2>🪙 {{ i18n.translate('Top Up Connects', 'የማመልከቻ ነጥቦችን ይግዙ') }}</h2>
            <button (click)="showTopupModal = false" class="btn-close">✕</button>
          </div>

          <div *ngIf="topupSuccess" class="alert-success" style="margin-bottom: 1rem;">
            {{ topupSuccess }}
          </div>
          <div *ngIf="topupError" class="alert-danger" style="margin-bottom: 1rem;">
            {{ topupError }}
          </div>

          <div class="form-group">
            <label class="form-label">{{ i18n.translate('Select Connects Package', 'የነጥብ ጥቅል ይምረጡ') }}</label>
            <div class="topup-packages-grid">
              <div class="package-pill" [class.selected]="selectedConnectsAmount === 10" (click)="selectedConnectsAmount = 10">
                <div class="pkg-num">10 Connects</div>
                <div class="pkg-price">50 ETB</div>
              </div>
              <div class="package-pill" [class.selected]="selectedConnectsAmount === 20" (click)="selectedConnectsAmount = 20">
                <div class="pkg-num">20 Connects</div>
                <div class="pkg-price">90 ETB</div>
                <span class="pkg-badge">POPULAR</span>
              </div>
              <div class="package-pill" [class.selected]="selectedConnectsAmount === 50" (click)="selectedConnectsAmount = 50">
                <div class="pkg-num">50 Connects</div>
                <div class="pkg-price">180 ETB</div>
                <span class="pkg-badge">BEST VALUE</span>
              </div>
              <div class="package-pill" [class.selected]="selectedConnectsAmount === 100" (click)="selectedConnectsAmount = 100">
                <div class="pkg-num">100 Connects</div>
                <div class="pkg-price">320 ETB</div>
              </div>
            </div>
          </div>

          <div class="form-group" style="margin-top: 1rem;">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.35rem;">
              <label class="form-label" style="margin: 0;">{{ i18n.translate('Payment Gateway (All Chapa Supported Rails)', 'የመክፈያ ዘዴ') }}</label>
              <span style="font-size: 0.7rem; font-weight: 800; background: #FEF3C7; color: #92400E; padding: 0.15rem 0.45rem; border-radius: 4px;">
                🧪 {{ i18n.translate('TEST MODE ACTIVE', 'የሙከራ ሁነታ') }}
              </span>
            </div>

            <div class="rail-select-list">
              <div *ngFor="let rail of availablePaymentRails"
                   class="rail-card-small"
                   [class.selected]="selectedPaymentMethod === rail.id"
                   (click)="selectedPaymentMethod = rail.id">
                <div class="rail-icon-sm" [ngClass]="getRailIconClass(rail.id)">
                  {{ rail.id.substring(0, 3) }}
                </div>
                <div class="rail-info-sm">
                  <div class="rail-name-sm">{{ rail.name }}</div>
                  <div class="rail-desc-sm">{{ rail.description }}</div>
                </div>
              </div>
            </div>

            <p style="font-size: 0.775rem; color: #64748B; margin-top: 0.5rem; margin-bottom: 0;">
              🔒 {{ i18n.translate('Official Ethiopian banking gateway (Chapa). Authorize safely with Telebirr, CBE Birr, Awash, M-Pesa, Cards or Direct Bank Transfer.', 'ደህንነቱ የተጠበቀ የኢትዮጵያ ባንክ ክፍያ በር (ቻፓ)። በቴሌብር፣ በሲቢኢ ብር፣ በአዋሽ፣ በኤም-ፔሳ፣ በካርድ ወይም በቀጥታ የባንክ ማስተላለፍ ይክፈሉ።') }}
            </p>
          </div>

          <div class="flex justify-between items-center" style="margin-top: 1.5rem;">
            <button (click)="showTopupModal = false" class="btn btn-secondary">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
            <button (click)="confirmTopup()" [disabled]="submittingTopup" class="btn btn-primary">
              {{ submittingTopup ? i18n.translate('Processing...', 'በማስኬድ ላይ...') : i18n.translate('Pay & Top Up Now', 'አሁን ይክፈሉ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Professional Pro Subscription Checkout Modal -->
      <div *ngIf="showProModal" class="modal-backdrop">
        <div class="modal-content" style="max-width: 520px;">
          <div class="flex justify-between items-center" style="margin-bottom: 1.25rem;">
            <div style="display: flex; align-items: center; gap: 0.5rem;">
              <span style="font-size: 1.5rem;">⭐</span>
              <h2 style="margin: 0; font-size: 1.25rem;">{{ i18n.translate('Upgrade to EthioBridge Pro', 'ወደ ኢትዮብሪጅ ፕሮ ያሳድጉ') }}</h2>
            </div>
            <button (click)="showProModal = false" class="btn-close">✕</button>
          </div>

          <div *ngIf="proError" class="alert-danger" style="margin-bottom: 1rem;">
            {{ proError }}
          </div>

          <div class="pro-modal-perks" style="background: #FFFBEB; border: 1px solid #FCD34D; border-radius: 8px; padding: 1rem; margin-bottom: 1.25rem;">
            <div style="font-weight: 700; color: #92400E; margin-bottom: 0.5rem; font-size: 0.875rem;">
              {{ i18n.translate('Included Pro Perks for 30 Days:', 'የ 30 ቀናት የፕሮ ጥቅሞች:') }}
            </div>
            <ul style="margin: 0; padding-left: 1.2rem; font-size: 0.85rem; color: #78350F; display: flex; flex-direction: column; gap: 0.35rem;">
              <li>⭐ {{ i18n.translate('Verified Pro Talent Badge on profile & proposals', 'የተረጋገጠ የፕሮ ባለሙያ ባጅ በመገለጫዎና በማመልከቻዎ ላይ') }}</li>
              <li>🎯 {{ i18n.translate('50% Discount on proposal tokens (1 Connect/app)', '50% ቅናሽ በማመልከቻ ነጥቦች (1 ነጥብ በስራ)') }}</li>
              <li>🪙 {{ i18n.translate('+30 Bonus Connects added to your account instantly', '+30 ነፃ የማመልከቻ ነጥቦች ወዲያውኑ ይጨመራሉ') }}</li>
              <li>📈 {{ i18n.translate('Priority ranking in AI Candidate recommendations', 'በ AI እጩዎች ዝርዝር ውስጥ ቀዳሚነት') }}</li>
            </ul>
          </div>

          <div class="form-group" style="margin-bottom: 1.25rem;">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.35rem;">
              <label class="form-label" style="margin: 0;">{{ i18n.translate('Select Payment Method (299 ETB / month)', 'የመክፈያ ዘዴ ይምረጡ (299 ብር በወር)') }}</label>
              <span style="font-size: 0.7rem; font-weight: 800; background: #FEF3C7; color: #92400E; padding: 0.15rem 0.45rem; border-radius: 4px;">
                🧪 {{ i18n.translate('TEST MODE ACTIVE', 'የሙከራ ሁነታ') }}
              </span>
            </div>

            <div class="rail-select-list">
              <div *ngFor="let rail of availablePaymentRails"
                   class="rail-card-small"
                   [class.selected]="proPaymentMethod === rail.id"
                   (click)="proPaymentMethod = rail.id">
                <div class="rail-icon-sm" [ngClass]="getRailIconClass(rail.id)">
                  {{ rail.id.substring(0, 3) }}
                </div>
                <div class="rail-info-sm">
                  <div class="rail-name-sm">{{ rail.name }}</div>
                  <div class="rail-desc-sm">{{ rail.description }}</div>
                </div>
              </div>
            </div>
          </div>

          <div class="flex justify-between items-center" style="margin-top: 1.5rem;">
            <button (click)="showProModal = false" class="btn btn-secondary">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
            <button (click)="confirmProUpgrade()" [disabled]="submittingPro" class="btn btn-primary" style="background: linear-gradient(135deg, #FF9800 0%, #F57C00 100%); border: none;">
              {{ submittingPro ? i18n.translate('Activating...', 'በማስኬድ ላይ...') : i18n.translate('Pay 299 ETB & Activate Pro', '299 ብር ከፍለው ያግብሩ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Skill Assessment Quiz Modal -->
      <div *ngIf="showQuizModal" class="modal-backdrop">
        <div class="quiz-modal-card">
          <div class="modal-header">
            <div>
              <span class="badge-tech">{{ activeQuiz?.category }}</span>
              <h3 style="margin-top: 0.25rem; font-weight: 800;">🎯 {{ activeQuiz?.title }}</h3>
            </div>
            <button type="button" class="btn-close" (click)="closeQuizModal()">✕</button>
          </div>

          <!-- Disqualified View -->
          <div *ngIf="quizDisqualified" class="modal-body result-body" style="text-align: center; padding: 2rem 1.5rem;">
            <div style="font-size: 3.5rem; margin-bottom: 0.5rem;">🚫</div>
            <h3 style="color: #DC2626; font-weight: 800; font-size: 1.35rem; margin-bottom: 0.5rem;">
              {{ i18n.translate('Assessment Disqualified', 'ፈተናው ተሰርዟል') }}
            </h3>
            <p style="color: #64748B; font-size: 0.9rem; line-height: 1.6; margin-bottom: 1.5rem;">
              {{ i18n.translate('EthioBridge anti-cheat protocol detected multiple window defocus or tab switches. To ensure integrity and protect platform clients, verified badges require an uninterrupted test session.', 'የታማኝነት ቁጥጥር ሥርዓት መስኮት መቀየርን ወይም ከገጹ መውጣትን አግኝቷል። ባጆች ትክክለኛ እንዲሆኑና ደንበኞችን ለመጠበቅ ፈተናውን ሳይቋረጥ ማጠናቀቅ ግዴታ ነው።') }}
            </p>
            <button type="button" class="btn btn-secondary w-full" (click)="closeQuizModal()">
              {{ i18n.translate('Close Assessment', 'ዝጋ') }}
            </button>
          </div>

          <!-- In-Progress Quiz View -->
          <div *ngIf="!quizResult && !quizDisqualified && activeQuiz" class="modal-body">
            <!-- Anti-Cheat Status & Countdown Bar -->
            <div class="anti-cheat-status-bar">
              <div class="shield-badge">
                <span class="shield-icon">🛡️</span>
                <span>{{ i18n.translate('Anti-Cheat Active: Copy & Tab Lock', 'የታማኝነት ቁጥጥር: መስኮት መቀየር የተከለከለ') }}</span>
              </div>
              <div class="timer-badge" [class.timer-urgent]="questionTimeRemaining <= 10">
                ⏱️ {{ questionTimeRemaining }}s
              </div>
            </div>

            <div *ngIf="tabSwitchWarnings > 0" class="anti-cheat-warning-alert">
              ⚠️ <strong>{{ i18n.translate('Integrity Alert:', 'ማስጠንቀቂያ:') }}</strong>
              {{ i18n.translate('Tab switch or defocus detected (' + tabSwitchWarnings + '/2). Leaving this tab again will automatically disqualify your assessment!', 'የመስኮት መቀየር ታይቷል! ይህን ገጽ እንደገና ለቀው ከወጡ ፈተናው ወዲያው ይሰረዛል!') }}
            </div>

            <div class="quiz-meta-bar">
              <span>⏱️ {{ i18n.translate('Passing Score: ' + activeQuiz.passingScore + '%', 'ማለፊያ ነጥብ: ' + activeQuiz.passingScore + '%') }}</span>
              <span>Question {{ currentQuestionIndex + 1 }} of {{ activeQuiz.questions?.length }}</span>
            </div>

            <div class="quiz-progress-track">
              <div class="quiz-progress-fill" [style.width.%]="((currentQuestionIndex + 1) / (activeQuiz.questions?.length || 1)) * 100"></div>
            </div>

            <div class="question-box protected-content"
                 *ngIf="activeQuiz.questions?.[currentQuestionIndex] as curQ"
                 (copy)="$event.preventDefault()"
                 (cut)="$event.preventDefault()"
                 (contextmenu)="$event.preventDefault()">
              <h4 class="question-text">{{ curQ.question }}</h4>
              <div class="options-group">
                <label *ngFor="let opt of curQ.options; let optIdx = index"
                       class="option-card"
                       [class.selected]="selectedAnswers[curQ.id] === optIdx">
                  <input type="radio"
                         [name]="'q_' + curQ.id"
                         [value]="optIdx"
                         (change)="selectQuizAnswer(curQ.id, optIdx)"
                         [checked]="selectedAnswers[curQ.id] === optIdx" />
                  <span>{{ opt }}</span>
                </label>
              </div>
            </div>
          </div>

          <div *ngIf="!quizResult && !quizDisqualified && activeQuiz" class="modal-footer">
            <button type="button" class="btn btn-secondary btn-sm" *ngIf="currentQuestionIndex > 0" (click)="goToPrevQuestion()">
              ← {{ i18n.translate('Previous', 'ወደ ኋላ') }}
            </button>
            <button type="button" class="btn btn-outline btn-sm" (click)="closeQuizModal()">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>
            <button type="button"
                    *ngIf="currentQuestionIndex < ((activeQuiz.questions?.length || 0) - 1)"
                    class="btn btn-primary btn-sm"
                    [disabled]="selectedAnswers[activeQuiz.questions[currentQuestionIndex].id] === undefined"
                    (click)="goToNextQuestion()">
              {{ i18n.translate('Next Question', 'ቀጣይ ጥያቄ') }} →
            </button>
            <button type="button"
                    *ngIf="currentQuestionIndex === ((activeQuiz.questions?.length || 0) - 1)"
                    class="btn btn-primary btn-sm"
                    [disabled]="submittingQuiz || selectedAnswers[activeQuiz.questions[currentQuestionIndex].id] === undefined"
                    (click)="submitQuizAnswers()">
              {{ submittingQuiz ? i18n.translate('Scoring...', 'ውጤት በማስላት ላይ...') : i18n.translate('Submit Assessment', 'ፈተናውን ጨርስ') }}
            </button>
          </div>

          <!-- Quiz Result View -->
          <div *ngIf="quizResult" class="modal-body result-body" style="text-align: center; padding: 1.5rem 1rem;">
            <div style="font-size: 3rem; margin-bottom: 0.5rem;">{{ quizResult.passed ? '🎉' : '📚' }}</div>
            <h3 [style.color]="quizResult.passed ? '#059669' : '#DC2626'" style="font-weight: 800; font-size: 1.35rem;">
              {{ quizResult.passed ? i18n.translate('Assessment Passed!', 'እንኳን ደስ አለዎት! ፈተናውን አልፈዋል!') : i18n.translate('Assessment Incomplete', 'እንደገና ይሞክሩ') }}
            </h3>
            <div style="margin: 1rem 0;">
              <span style="font-size: 2.25rem; font-weight: 800; color: #1E293B;">{{ quizResult.score }}%</span>
              <div style="color: #64748B; font-size: 0.85rem; margin-top: 0.25rem;">
                {{ quizResult.correctCount }} / {{ quizResult.totalQuestions }} {{ i18n.translate('correct answers', 'ትክክለኛ መልሶች') }}
              </div>
            </div>

            <p *ngIf="quizResult.passed" style="color: #065F46; font-size: 0.9rem; line-height: 1.5; background: #ECFDF5; padding: 0.75rem; border-radius: 8px;">
              🏅 <strong>{{ i18n.translate('Badge Earned: Verified Skill Pro', 'የተረጋገጠ የባለሙያ ባጅ ተሸልመዋል') }}</strong>.<br>
              {{ i18n.translate('Your profile now showcases a certified skill badge to potential employers.', 'መገለጫዎ አሁን ለቀጣሪዎች የተረጋገጠ የክህሎት ባጅ ያሳያል።') }}
            </p>
            <p *ngIf="!quizResult.passed" style="color: #991B1B; font-size: 0.9rem; line-height: 1.5; background: #FEF2F2; padding: 0.75rem; border-radius: 8px;">
              {{ i18n.translate('Passing score is ' + quizResult.passingScore + '%. Review the concepts and retake the test at any time.', 'ማለፊያ ነጥብ ' + quizResult.passingScore + '% ነው። ጽንሰ-ሀሳቦቹን እንደገና ከልሰው በማንኛውም ጊዜ መፈተን ይችላሉ።') }}
            </p>

            <div style="margin-top: 1.5rem;">
              <button type="button" class="btn btn-primary w-full" (click)="closeQuizModal()">
                {{ i18n.translate('Done', 'ተጠናቋል') }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .profile-page {
      padding: 2.5rem 1.5rem 5rem;
    }
    .profile-header {
      margin-bottom: 2rem;
    }
    .profile-layout {
      display: grid;
      grid-template-columns: 1fr 340px;
      gap: 2rem;
    }
    .form-column {
      background: #FFFFFF;
      padding: 2rem;
      display: flex;
      flex-direction: column;
      gap: 1.5rem;
    }
    .form-column h3 {
      font-size: 1.25rem;
      margin-bottom: 0.5rem;
    }
    .form-section-divider {
      height: 1px;
      background-color: var(--color-border);
      margin: 1rem 0;
    }
    .section-hint {
      font-size: 0.85rem;
      color: var(--color-slate);
      margin-bottom: 1rem;
    }
    .add-skill-row {
      display: flex;
      gap: 0.75rem;
      margin-bottom: 1rem;
      flex-wrap: wrap;
    }
    .skills-list {
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }
    .skill-row-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.65rem 1rem;
      border-radius: 6px;
    }
    .skill-meta-tag {
      font-size: 0.75rem;
      color: var(--color-slate);
      margin-left: 0.75rem;
    }
    .btn-remove {
      background: none;
      border: none;
      color: var(--color-slate);
      cursor: pointer;
      font-weight: 700;
    }
    .preview-card {
      background: #FFFFFF;
      display: flex;
      flex-direction: column;
      gap: 1rem;
    }
    .preview-hint {
      font-size: 0.825rem;
      color: var(--color-slate);
    }
    .vector-text-box {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 1rem;
      border-radius: 8px;
      font-size: 0.85rem;
      line-height: 1.6;
      color: #444;
      font-family: monospace;
    }
    .preview-meta {
      font-size: 0.725rem;
      color: var(--color-slate);
      border-top: 1px solid var(--color-border);
      padding-top: 0.75rem;
    }
    .alert-success {
      background-color: rgba(46, 125, 50, 0.12);
      color: var(--color-success);
      padding: 0.75rem 1rem;
      border-radius: 8px;
      font-weight: 600;
    }
    .connects-status-card {
      border: 1px solid rgba(28, 184, 205, 0.3);
      background: linear-gradient(180deg, #F0FBFD 0%, #FFFFFF 100%);
      margin-bottom: 1.5rem;
    }
    .connects-number-display {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 1.25rem 0;
    }
    .connects-num {
      font-size: 2.75rem;
      font-weight: 800;
      color: #0E7F8F;
      line-height: 1;
    }
    .connects-label {
      font-size: 0.825rem;
      color: var(--color-slate);
      font-weight: 600;
      margin-top: 0.35rem;
    }
    .pro-card {
      border: 1px solid #FFE082;
      background: linear-gradient(180deg, #FFFDF0 0%, #FFFFFF 100%);
      margin-bottom: 1.5rem;
    }
    .pro-card.pro-active {
      border-color: #81C784;
      background: linear-gradient(180deg, #F1F8E9 0%, #FFFFFF 100%);
    }
    .pro-tagline {
      font-size: 0.85rem;
      font-weight: 600;
      margin: 0.5rem 0;
      color: var(--color-charcoal);
    }
    .badge-pro-pillar {
      background: linear-gradient(135deg, #F59E0B 0%, #D97706 100%);
      color: #FFFFFF;
      font-size: 0.75rem;
      font-weight: 800;
      letter-spacing: 0.05em;
      padding: 0.35rem 0.75rem;
      border-radius: 9999px;
      box-shadow: 0 2px 8px rgba(217, 119, 6, 0.35);
      display: inline-flex;
      align-items: center;
      gap: 0.35rem;
    }
    .pro-membership-pill {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      background: #FFFBEB;
      border: 1px solid #FCD34D;
      padding: 0.5rem 1rem;
      border-radius: 10px;
      font-size: 0.85rem;
      color: #92400E;
    }
    .pro-membership-pill .pro-icon {
      font-size: 1.25rem;
    }
    .pro-perks-list {
      list-style: none;
      padding: 0;
      margin: 0.5rem 0;
      display: flex;
      flex-direction: column;
      gap: 0.4rem;
      font-size: 0.775rem;
      color: var(--color-charcoal);
    }
    .topup-packages-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 0.75rem;
      margin-top: 0.5rem;
    }
    .package-pill {
      border: 2px solid var(--color-border);
      border-radius: 8px;
      padding: 0.85rem 0.5rem;
      text-align: center;
      cursor: pointer;
      position: relative;
      transition: all 0.2s ease;
    }
    .package-pill:hover {
      border-color: var(--color-cyan);
    }
    .package-pill.selected {
      border-color: var(--color-cyan);
      background: var(--color-cyan-subtle);
    }
    .pkg-num {
      font-size: 0.9rem;
      font-weight: 800;
      color: var(--color-charcoal);
    }
    .pkg-price {
      font-size: 0.8rem;
      color: #0E7F8F;
      font-weight: 700;
      margin-top: 0.2rem;
    }
    .rail-select-list {
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
      max-height: 250px;
      overflow-y: auto;
      margin-top: 0.5rem;
      padding-right: 0.25rem;
    }
    .rail-card-small {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      border: 1.5px solid var(--color-border);
      border-radius: 8px;
      padding: 0.55rem 0.75rem;
      cursor: pointer;
      background: #FFFFFF;
      transition: all 0.2s ease;
    }
    .rail-card-small:hover {
      border-color: var(--color-cyan);
      background: rgba(28, 184, 205, 0.02);
    }
    .rail-card-small.selected {
      border-color: var(--color-cyan);
      background: rgba(28, 184, 205, 0.08);
    }
    .rail-icon-sm {
      width: 32px;
      height: 32px;
      min-width: 32px;
      border-radius: 6px;
      color: #FFF;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 0.75rem;
      font-weight: 800;
    }
    .tb-icon { background: #0072BC; }
    .cbe-icon { background: #562365; }
    .chp-icon { background: #00A651; }
    .awb-icon { background: #003366; }
    .coop-icon { background: #008080; }
    .mps-icon { background: #E60000; }
    .card-icon { background: #1E293B; }
    .aml-icon { background: #E65100; }
    .ppl-icon { background: #003087; }
    .rail-info-sm {
      display: flex;
      flex-direction: column;
      gap: 0.1rem;
      flex: 1;
      min-width: 0;
    }
    .rail-name-sm {
      font-size: 0.85rem;
      font-weight: 700;
      color: var(--color-charcoal);
    }
    .rail-desc-sm {
      font-size: 0.72rem;
      color: var(--color-slate);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .pkg-badge {
      position: absolute;
      top: -9px;
      right: 4px;
      background: #F57C00;
      color: #FFF;
      font-size: 0.55rem;
      font-weight: 800;
      padding: 0.1rem 0.35rem;
      border-radius: 4px;
    }
    .badge-skill-verified {
      background: #DCFCE7;
      color: #15803D;
      font-size: 0.725rem;
      font-weight: 700;
      padding: 0.15rem 0.5rem;
      border-radius: 6px;
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
    }
    .btn-take-quiz {
      background: #EFF6FF;
      color: #1D4ED8;
      border: 1px dashed #93C5FD;
      font-size: 0.725rem;
      font-weight: 700;
      padding: 0.2rem 0.5rem;
      border-radius: 6px;
      cursor: pointer;
      transition: all 0.2s ease;
    }
    .btn-take-quiz:hover {
      background: #DBEAFE;
      border-color: #3B82F6;
    }
    .quiz-modal-card {
      background: #FFFFFF;
      border-radius: 14px;
      width: 100%;
      max-width: 580px;
      padding: 1.75rem;
      box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1);
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .badge-tech {
      background: #E0F2FE;
      color: #0369A1;
      font-size: 0.7rem;
      font-weight: 800;
      padding: 0.2rem 0.5rem;
      border-radius: 4px;
      text-transform: uppercase;
    }
    .quiz-meta-bar {
      display: flex;
      justify-content: space-between;
      font-size: 0.8rem;
      font-weight: 700;
      color: #64748B;
      margin-bottom: 0.5rem;
    }
    .quiz-progress-track {
      height: 6px;
      background: #E2E8F0;
      border-radius: 3px;
      overflow: hidden;
      margin-bottom: 1.25rem;
    }
    .quiz-progress-fill {
      height: 100%;
      background: var(--color-cyan, #06B6D4);
      transition: width 0.3s ease;
    }
    .question-box {
      margin-bottom: 1rem;
    }
    .question-text {
      font-size: 1.05rem;
      font-weight: 700;
      color: #1E293B;
      margin: 0 0 1rem 0;
      line-height: 1.4;
    }
    .options-group {
      display: flex;
      flex-direction: column;
      gap: 0.65rem;
    }
    .option-card {
      display: flex;
      align-items: flex-start;
      gap: 0.75rem;
      padding: 0.85rem 1rem;
      border: 1.5px solid #E2E8F0;
      border-radius: 8px;
      cursor: pointer;
      font-size: 0.9rem;
      color: #334155;
      line-height: 1.35;
      transition: all 0.2s ease;
    }
    .option-card:hover {
      border-color: #94A3B8;
      background: #F8FAFC;
    }
    .option-card.selected {
      border-color: #0284C7;
      background: #F0F9FF;
      color: #0369A1;
      font-weight: 600;
    }
    .option-card input[type="radio"] {
      margin-top: 0.2rem;
    }
    .protected-content {
      user-select: none;
      -webkit-user-select: none;
      -moz-user-select: none;
      -ms-user-select: none;
    }
    .anti-cheat-status-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      padding: 0.5rem 0.85rem;
      border-radius: 8px;
      margin-bottom: 0.75rem;
    }
    .shield-badge {
      display: flex;
      align-items: center;
      gap: 0.4rem;
      font-size: 0.75rem;
      font-weight: 700;
      color: #334155;
    }
    .timer-badge {
      background: #E2E8F0;
      color: #0F172A;
      font-size: 0.8rem;
      font-weight: 800;
      padding: 0.2rem 0.55rem;
      border-radius: 6px;
      font-variant-numeric: tabular-nums;
      transition: all 0.2s ease;
    }
    .timer-badge.timer-urgent {
      background: #FEE2E2;
      color: #DC2626;
      animation: timerPulse 0.9s infinite alternate;
    }
    @keyframes timerPulse {
      from { transform: scale(1); }
      to { transform: scale(1.08); }
    }
    .anti-cheat-warning-alert {
      background: #FFFBEB;
      border: 1px solid #FCD34D;
      color: #92400E;
      padding: 0.5rem 0.75rem;
      border-radius: 6px;
      font-size: 0.785rem;
      line-height: 1.4;
      margin-bottom: 0.75rem;
    }
    @media (max-width: 900px) {
      .profile-layout, .grid-cols-2, .grid-cols-3 {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ProviderProfileComponent implements OnInit, OnDestroy {
  profile?: ProviderProfile;
  loadingProfile = true;
  loadError = '';
  locations: Location[] = [];
  catalogSkills: Skill[] = [];

  locationSelectValue: number | '__OTHER__' | null = null;
  customLocationName = '';
  customLocationRegion = '';
  availabilitySelectValue = 'FULL_TIME';
  customAvailability = '';

  selectedSkillId: number | '__OTHER__' | null = null;
  customSkillInput = '';
  skillProficiency = 4;
  skillYears = 2.0;

  saving = false;
  savedSuccess = false;

  showTopupModal = false;
  selectedConnectsAmount = 10;
  selectedPaymentMethod = 'CHAPA';
  submittingTopup = false;
  topupSuccess = '';
  topupError = '';

  // Pro Subscription Modal State
  showProModal = false;
  proPaymentMethod = 'TELEBIRR';
  submittingPro = false;
  proError = '';

  // Available Payment Rails (Chapa Official Supported Rails)
  availablePaymentRails: any[] = [
    { id: 'TELEBIRR', name: 'Telebirr (ቴሌብር)', type: 'MOBILE_MONEY', description: 'Ethio telecom instant USSD & SuperApp QR (Min: 1 ETB, Max: 75,000 ETB)' },
    { id: 'CBE_BIRR', name: 'CBEBirr (ሲቢኢ ብር)', type: 'MOBILE_MONEY', description: 'Commercial Bank of Ethiopia direct mobile money (Min: 1 ETB, Max: 150,000 ETB)' },
    { id: 'AWASH_BIRR', name: 'AwashBirr (አዋሽ ብር)', type: 'MOBILE_MONEY', description: 'Awash Bank mobile wallet (Min: 1 ETB, Max: 600,000 ETB)' },
    { id: 'AWASH_BANK', name: 'Awash Bank Direct', type: 'BANK_DIRECT', description: 'Awash Bank account direct transfer (Min: 1 ETB, Unlimited)' },
    { id: 'COOPAY_EBIRR', name: 'Coopay-Ebirr (ኮኦፕ-ኢብር)', type: 'MOBILE_MONEY', description: 'Cooperative Bank of Oromia mobile payment (Min: 1 ETB, Unlimited)' },
    { id: 'MPESA', name: 'M-Pesa (ኤም-ፔሳ)', type: 'MOBILE_MONEY', description: 'Safaricom Ethiopia mobile money (Min: 20 ETB, Max: 75,000 ETB)' },
    { id: 'CARD', name: 'Credit / Debit Card', type: 'CARD', description: 'Visa & Mastercard domestic and international (Min: 10 ETB, Max: 500,000 ETB)' },
    { id: 'CBE_TRANSFER', name: 'CBE Bank Transfer', type: 'BANK_DIRECT', description: 'Commercial Bank of Ethiopia direct account transfer (Min: 1 ETB, Max: 9,999,999 ETB)' },
    { id: 'AMOLE', name: 'Amole (Dashen Bank)', type: 'MOBILE_MONEY', description: 'Dashen Bank digital wallet (Min: 1 ETB, Unlimited)' },
    { id: 'ENAT_BANK', name: 'Enat Bank Direct', type: 'BANK_DIRECT', description: 'Enat Bank account transfer (Min: 1 ETB, Unlimited)' },
    { id: 'AMHARA_BANK', name: 'Amhara Bank Direct', type: 'BANK_DIRECT', description: 'Amhara Bank mobile & account transfer (Min: 1 ETB, Unlimited)' },
    { id: 'COOP', name: 'COOP Bank Direct', type: 'BANK_DIRECT', description: 'Cooperative Bank of Oromia account transfer (Min: 1 ETB, Max: 1,000,000 ETB)' },
    { id: 'PAYPAL', name: 'PayPal', type: 'DIGITAL_WALLET', description: 'PayPal international checkout via Chapa (Min: 10 ETB, Max: 500,000 ETB)' },
    { id: 'CHAPA', name: 'Chapa Hosted Unified Portal', type: 'AGGREGATOR', description: 'Auto-select any available Ethiopian bank or wallet on checkout' }
  ];

  getRailIconClass(id: string): string {
    switch (id) {
      case 'TELEBIRR': return 'tb-icon';
      case 'CBE_BIRR': case 'CBE_TRANSFER': return 'cbe-icon';
      case 'AWASH_BIRR': case 'AWASH_BANK': return 'awb-icon';
      case 'COOPAY_EBIRR': case 'COOP': return 'coop-icon';
      case 'MPESA': return 'mps-icon';
      case 'CARD': return 'card-icon';
      case 'AMOLE': return 'aml-icon';
      case 'PAYPAL': return 'ppl-icon';
      default: return 'chp-icon';
    }
  }

  // CV Parsing State
  parsingCv = false;
  cvParsedResult: any = null;

  get selectedConnectsPackage(): number {
    return this.selectedConnectsAmount;
  }
  set selectedConnectsPackage(val: number) {
    this.selectedConnectsAmount = val;
  }

  getPackagePrice(amount: number): number {
    if (amount <= 10) return 50;
    if (amount <= 20) return 90;
    if (amount <= 25) return 100;
    if (amount <= 50) return 180;
    if (amount <= 60) return 200;
    return 320;
  }

  // Skill Assessment Quiz & Anti-Cheat Properties
  loadingQuizSkillId: number | null = null;
  showQuizModal = false;
  activeQuiz: any = null;
  currentQuestionIndex = 0;
  selectedAnswers: { [key: number]: number } = {};
  submittingQuiz = false;
  quizResult: any = null;
  availableAssessments: any[] = [];

  // Anti-Cheat: Timer & Tab Focus Tracking
  questionTimeRemaining = 45;
  timerInterval: any = null;
  tabSwitchWarnings = 0;
  quizDisqualified = false;

  @HostListener('window:blur')
  onWindowBlur(): void {
    this.handleTabSwitchViolation();
  }

  @HostListener('document:visibilitychange')
  onVisibilityChange(): void {
    if (document.hidden) {
      this.handleTabSwitchViolation();
    }
  }

  handleTabSwitchViolation(): void {
    if (!this.showQuizModal || !this.activeQuiz || this.quizResult || this.quizDisqualified) {
      return;
    }
    this.tabSwitchWarnings++;
    if (this.tabSwitchWarnings === 1) {
      this.toastService.warning(
        '⚠️ Anti-Cheat Warning: Tab switch / window defocus detected! Leaving the assessment tab again will automatically disqualify your test.',
        'Integrity Monitor'
      );
    } else if (this.tabSwitchWarnings >= 2) {
      this.quizDisqualified = true;
      this.stopQuestionTimer();
      this.toastService.error(
        '🚫 Assessment Disqualified: You left the quiz window multiple times. Assessment terminated for integrity reasons.',
        'Academic Integrity'
      );
    }
  }

  startQuestionTimer(): void {
    this.stopQuestionTimer();
    this.questionTimeRemaining = 45;
    this.timerInterval = setInterval(() => {
      if (this.questionTimeRemaining > 0) {
        this.questionTimeRemaining--;
      } else {
        this.onQuestionTimeout();
      }
    }, 1000);
  }

  stopQuestionTimer(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
  }

  onQuestionTimeout(): void {
    this.stopQuestionTimer();
    if (this.currentQuestionIndex < ((this.activeQuiz?.questions?.length || 0) - 1)) {
      this.toastService.info('⏳ Time expired for question. Advancing to next...', 'Timer');
      this.goToNextQuestion();
    } else {
      this.toastService.info('⏳ Time expired for final question. Submitting assessment...', 'Timer');
      this.submitQuizAnswers();
    }
  }

  goToNextQuestion(): void {
    if (this.currentQuestionIndex < ((this.activeQuiz?.questions?.length || 0) - 1)) {
      this.currentQuestionIndex++;
      this.startQuestionTimer();
    }
  }

  goToPrevQuestion(): void {
    if (this.currentQuestionIndex > 0) {
      this.currentQuestionIndex--;
      this.startQuestionTimer();
    }
  }

  ngOnDestroy(): void {
    this.stopQuestionTimer();
  }

  constructor(
    private apiService: ApiService,
    public i18n: I18nService,
    private toastService: ToastService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.apiService.getLocations().subscribe(l => this.locations = l || []);
    this.apiService.getSkills().subscribe(s => this.catalogSkills = s || []);
    this.apiService.getPaymentMethods().subscribe({
      next: (methods) => {
        if (methods && methods.length > 0) {
          this.availablePaymentRails = methods;
        }
      },
      error: () => {}
    });
    this.loadProfile();

    this.route.queryParams.subscribe(params => {
      const isConnects = params['chapa_connects'] || params['amp;chapa_connects'];
      const rawTxRef = params['tx_ref'] || params['amp;tx_ref'];

      if (isConnects && rawTxRef) {
        const txRef = rawTxRef;
        this.showTopupModal = false;
        this.toastService.info('Verifying payment and crediting Connects...', 'Secure Gateway');
        this.apiService.verifyConnectsTopup(txRef).subscribe({
          next: (res) => {
            if (res && res.status === 'SUCCESS') {
              if (res.newBalance !== undefined) {
                if (this.profile) {
                  this.profile.connectsBalance = res.newBalance;
                }
              }
              const addedMsg = res.connectsAdded ? `Added ${res.connectsAdded} Connects.` : '';
              const balanceMsg = res.newBalance !== undefined ? `Current balance: ${res.newBalance} Connects.` : '';
              this.toastService.success(
                `🎉 Payment successful! ${addedMsg} ${balanceMsg}`,
                'Connects Credited'
              );
              this.loadProfile();
              this.router.navigate([], { relativeTo: this.route, queryParams: {}, replaceUrl: true });
            } else {
              this.toastService.error('Payment was not completed or failed. No connects were added.', 'Payment Incomplete');
            }
          },
          error: () => {
            this.toastService.error('Failed to verify payment with gateway.', 'Verification Error');
          }
        });
      }

      const isPro = params['chapa_pro'] || params['amp;chapa_pro'];
      if (isPro && rawTxRef) {
        const txRef = rawTxRef;
        this.showProModal = false;
        this.toastService.info('Verifying Pro membership payment...', 'Secure Gateway');
        this.apiService.verifyConnectsTopup(txRef).subscribe({
          next: (res) => {
            if (res && res.status === 'SUCCESS') {
              if (res.newBalance !== undefined && this.profile) {
                this.profile.connectsBalance = res.newBalance;
              }
              if (this.profile) {
                this.profile.isPro = true;
                if (res.proExpiresAt) {
                  this.profile.proExpiresAt = res.proExpiresAt;
                }
              }
              this.toastService.success(
                '🎉 Welcome to EthioBridge Pro! Verified badge activated and +30 bonus Connects granted.',
                'Pro Membership Activated'
              );
              this.loadProfile();
              this.router.navigate([], { relativeTo: this.route, queryParams: {}, replaceUrl: true });
            } else {
              this.toastService.error('Chapa Pro payment was not completed or failed.', 'Payment Incomplete');
            }
          },
          error: () => {
            this.toastService.error('Failed to verify Chapa Pro payment.', 'Verification Error');
          }
        });
      }
    });
  }

  loadProfile(): void {
    this.loadingProfile = true;
    this.loadError = '';
    this.apiService.getProviderProfile().subscribe({
      next: (p) => {
        this.loadingProfile = false;
        if (p) {
          p.isPro = !!(p.isPro || (p as any).pro);
        }
        this.profile = p;
        this.syncSelectionsFromProfile(p);
      },
      error: (err) => {
        this.loadingProfile = false;
        this.loadError = err?.error?.message || 'Server error loading profile. You can initialize your profile below.';
        // Auto-initialize fallback so the user can immediately see and edit their profile without waiting
        if (!this.profile) {
          this.initializeLocalProfile();
        }
      }
    });
  }

  retryLoadProfile(): void {
    this.loadProfile();
  }

  initializeLocalProfile(): void {
    this.loadError = '';
    this.profile = {
      headline: '',
      bio: '',
      yearsExperience: 1,
      availability: 'FULL_TIME',
      hourlyRate: 500,
      categoryFocus: 'ANY',
      connectsBalance: 20,
      isPro: false,
      skills: []
    } as any;
    this.syncSelectionsFromProfile(this.profile);
  }

  onCvFileSelected(event: any): void {
    const file = event.target.files?.[0];
    if (!file) return;

    this.parsingCv = true;
    this.cvParsedResult = null;
    const formData = new FormData();
    formData.append('file', file);

    this.apiService.parseCvFile(formData).subscribe({
      next: (res) => {
        this.parsingCv = false;
        this.cvParsedResult = res;
        if (res.isValid) {
          this.toastService.success(`Scanned & Verified CV for ${res.detectedCandidateName || 'account holder'}! Found ${res.skills?.length || 0} skills.`, 'CV Verified');
        } else {
          this.toastService.error(res.failureReason || 'CV verification failed. Candidate name does not match registered profile.', 'Verification Failed');
        }
      },
      error: (err) => {
        this.parsingCv = false;
        this.toastService.error(err?.error?.error || 'Failed to parse CV document.');
      }
    });
  }

  applyCvDetectedData(): void {
    if (!this.cvParsedResult || !this.profile) return;

    if (!this.cvParsedResult.isValid) {
      this.toastService.error(this.cvParsedResult.failureReason || 'Cannot apply unverified third-party CV data to your profile.', 'Action Blocked');
      return;
    }

    // 1. Update Years of Experience
    if (this.cvParsedResult.yearsExperience) {
      this.profile.yearsExperience = this.cvParsedResult.yearsExperience;
    }

    // 2. Update Education from CV
    if (this.cvParsedResult.education && this.cvParsedResult.education.length > 0) {
      this.profile.education = this.cvParsedResult.education.join(', ');
    }

    // 3. Update Headline from Category
    if (this.cvParsedResult.category && (!this.profile.headline || this.profile.headline === 'Independent Professional')) {
      this.profile.headline = this.cvParsedResult.category + ' Specialist';
    }

    // 4. Update Bio with AI Professional Summary
    if (this.cvParsedResult.summary) {
      if (!this.profile.bio || this.profile.bio.length < 20) {
        this.profile.bio = this.cvParsedResult.summary;
      } else if (!this.profile.bio.includes(this.cvParsedResult.summary)) {
        this.profile.bio = this.cvParsedResult.summary + ' ' + this.profile.bio;
      }
    }

    // 5. Update Category Focus
    if (this.cvParsedResult.category && (!this.profile.categoryFocus || this.profile.categoryFocus === 'ANY')) {
      this.profile.categoryFocus = this.cvParsedResult.category;
    }

    // 6. Apply detected catalog skills
    if (this.cvParsedResult.skills && this.cvParsedResult.skills.length > 0) {
      if (!this.profile.skills) this.profile.skills = [];
      const existingSkillIds = new Set(this.profile.skills.map(s => s.skillId));

      for (const sk of this.cvParsedResult.skills) {
        if (!existingSkillIds.has(sk.skillId)) {
          this.profile.skills.push({
            skillId: sk.skillId,
            skillName: sk.skillName,
            skillSlug: sk.skillSlug,
            category: sk.category,
            proficiency: 4,
            yearsExperience: this.profile.yearsExperience || 2.0
          });
          existingSkillIds.add(sk.skillId);
        }
      }
    }

    // 7. Auto-save profile so the backend AI matching engine immediately reflects the verified CV
    this.saveProfile();
    this.toastService.success('Applied and saved verified CV! Your profile is now boosted for AI Candidate Matching.', 'AI Candidate Match Boosted');
  }

  private readonly standardAvailabilities = new Set(['FULL_TIME', 'PART_TIME', 'HOURLY', 'ONE_OFF', 'UNAVAILABLE']);

  private syncSelectionsFromProfile(p: any): void {
    this.locationSelectValue = p?.locationId ?? null;
    const avail = p?.availability || 'FULL_TIME';
    if (this.standardAvailabilities.has(avail)) {
      this.availabilitySelectValue = avail;
      this.customAvailability = '';
    } else {
      this.availabilitySelectValue = '__OTHER__';
      this.customAvailability = avail;
    }
  }

  canAddProfileSkill(): boolean {
    if (this.selectedSkillId === '__OTHER__') {
      return this.customSkillInput.trim().length > 0;
    }
    return this.selectedSkillId !== null;
  }

  addSkill(): void {
    if (!this.profile) return;
    if (this.selectedSkillId === '__OTHER__') {
      const name = this.customSkillInput.trim();
      if (!name) return;
      if (!this.profile.skills) this.profile.skills = [];
      const existingByName = this.profile.skills.find(s => (s.skillName || '').toLowerCase() === name.toLowerCase());
      if (existingByName) {
        existingByName.proficiency = this.skillProficiency;
        existingByName.yearsExperience = this.skillYears;
      } else {
        const catalogMatch = this.catalogSkills.find(s => s.name.toLowerCase() === name.toLowerCase());
        this.profile.skills.push({
          skillId: catalogMatch ? catalogMatch.id : (undefined as any),
          customSkillName: catalogMatch ? undefined : name,
          skillName: catalogMatch ? catalogMatch.name : name,
          skillSlug: catalogMatch?.slug || '',
          category: catalogMatch?.category || 'OTHER',
          proficiency: this.skillProficiency,
          yearsExperience: this.skillYears
        } as any);
      }
      this.customSkillInput = '';
      this.selectedSkillId = null;
      return;
    }
    if (!this.selectedSkillId) return;
    const skillObj = this.catalogSkills.find(s => s.id === this.selectedSkillId);
    if (skillObj) {
      if (!this.profile.skills) this.profile.skills = [];
      const existing = this.profile.skills.find(s => s.skillId === skillObj.id);
      if (existing) {
        existing.proficiency = this.skillProficiency;
        existing.yearsExperience = this.skillYears;
      } else {
        this.profile.skills.push({
          skillId: skillObj.id,
          skillName: skillObj.name,
          skillSlug: skillObj.slug,
          category: skillObj.category,
          proficiency: this.skillProficiency,
          yearsExperience: this.skillYears
        });
      }
      this.selectedSkillId = null;
    }
  }

  removeSkill(index: number): void {
    if (this.profile && this.profile.skills) {
      this.profile.skills.splice(index, 1);
    }
  }

  currentPassword = '';
  newPassword = '';
  changingPassword = false;

  updatePassword(): void {
    if (!this.newPassword || this.newPassword.length < 6 || this.changingPassword) {
      this.toastService.error(this.i18n.translate('New password must be at least 6 characters.', 'አዲሱ የይለፍ ቃል ቢያንስ 6 ፊደላት መሆን አለበት።'));
      return;
    }
    this.changingPassword = true;
    this.apiService.changePassword(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.changingPassword = false;
        this.currentPassword = '';
        this.newPassword = '';
        this.toastService.success(this.i18n.translate('Password updated successfully.', 'የይለፍ ቃሉ በተሳካ ሁኔታ ተቀይሯል።'));
      },
      error: (err) => {
        this.changingPassword = false;
        this.toastService.error(err?.error?.message || this.i18n.translate('Could not update password.', 'የይለፍ ቃሉን መቀየር አልተቻለም።'));
      }
    });
  }

  saveProfile(): void {
    if (!this.profile) return;
    if (this.locationSelectValue === '__OTHER__' && !this.customLocationName.trim()) {
      this.toastService.error('Please enter your custom city/location name.');
      return;
    }
    if (this.availabilitySelectValue === '__OTHER__' && !this.customAvailability.trim()) {
      this.toastService.error('Please specify your custom availability.');
      return;
    }

    if (this.selectedSkillId === '__OTHER__' && this.customSkillInput.trim()) {
      this.addSkill();
    }

    this.saving = true;
    this.savedSuccess = false;

    const resolvedAvailability = this.availabilitySelectValue === '__OTHER__'
      ? this.customAvailability.trim()
      : this.availabilitySelectValue;

    this.apiService.updateProviderProfile({
      headline: this.profile.headline,
      bio: this.profile.bio,
      yearsExperience: this.profile.yearsExperience,
      locationId: this.locationSelectValue === '__OTHER__' ? null : this.locationSelectValue,
      customLocationName: this.locationSelectValue === '__OTHER__' ? this.customLocationName.trim() : undefined,
      customLocationRegion: this.locationSelectValue === '__OTHER__' && this.customLocationRegion.trim() ? this.customLocationRegion.trim() : undefined,
      availability: resolvedAvailability,
      hourlyRate: this.profile.hourlyRate,
      categoryFocus: this.profile.categoryFocus,
      avatarUrl: this.profile.avatarUrl,
      portfolioUrl: this.profile.portfolioUrl,
      education: this.profile.education,
      languages: this.profile.languages
    } as any).subscribe({
      next: () => {
        // Now update skills (supporting both catalog IDs and custom skill names)
        const skillsPayload = (this.profile?.skills || []).map((s: any) => ({
          skillId: s.skillId,
          customSkillName: s.customSkillName,
          proficiency: s.proficiency,
          yearsExperience: s.yearsExperience
        }));

        this.apiService.updateProviderSkills(skillsPayload).subscribe({
          next: (withSkills) => {
            this.profile = withSkills;
            this.syncSelectionsFromProfile(withSkills);
            this.customLocationName = '';
            this.customLocationRegion = '';
            this.apiService.getLocations().subscribe(l => this.locations = l || []);
            this.apiService.getSkills().subscribe(s => this.catalogSkills = s || []);
            this.saving = false;
            this.savedSuccess = true;
            setTimeout(() => this.savedSuccess = false, 4000);
          },
          error: () => this.saving = false
        });
      },
      error: () => this.saving = false
    });
  }

  openTopupModal(): void {
    this.showTopupModal = true;
    this.topupSuccess = '';
    this.topupError = '';
  }

  confirmTopup(): void {
    this.submittingTopup = true;
    this.topupError = '';
    this.topupSuccess = '';

    // Route all payment options through the official secure payment gateway (Chapa with Telebirr/CBE Birr rails)
    this.apiService.topUpConnects(this.selectedConnectsAmount, this.selectedPaymentMethod).subscribe({
      next: (res: any) => {
        this.submittingTopup = false;
        const targetUrl = res?.checkoutUrl || res?.checkout_url;
        if (targetUrl) {
          this.toastService.info('Redirecting to secure Ethiopian payment portal (Chapa / Telebirr / CBE)...', 'Payment Gateway');
          window.location.href = targetUrl;
        } else {
          this.topupError = 'Could not generate checkout portal link. Please try again.';
        }
      },
      error: (err: any) => {
        this.submittingTopup = false;
        this.topupError = err.error?.message || 'Payment initiation failed. Please try again.';
      }
    });
  }

  subscribePro(): void {
    this.showProModal = true;
    this.proError = '';
    this.submittingPro = false;
  }

  confirmProUpgrade(): void {
    const method = this.proPaymentMethod || 'CHAPA';
    this.submittingPro = true;
    this.proError = '';

    this.apiService.subscribeToPro(method).subscribe({
      next: (res: any) => {
        this.submittingPro = false;
        const targetUrl = res.checkoutUrl || res.checkout_url;
        if (targetUrl) {
          this.toastService.info('Redirecting to secure Ethiopian payment portal (Chapa / Telebirr / CBE)...', 'Payment Gateway');
          window.location.href = targetUrl;
        } else {
          this.proError = 'Could not generate checkout portal link. Please try again.';
        }
      },
      error: (err: any) => {
        this.submittingPro = false;
        this.proError = err.error?.message || 'Pro subscription initiation failed. Please try again.';
      }
    });
  }

  startAssessmentForSkill(skill: any): void {
    const skillId = skill.skillId;
    if (!skillId) {
      this.toastService.error('Skill ID is missing. Please save your profile first.');
      return;
    }
    this.loadingQuizSkillId = skillId;
    this.apiService.getAssessmentBySkillId(skillId).subscribe({
      next: (quiz) => {
        this.loadingQuizSkillId = null;
        if (!quiz || !quiz.questions || quiz.questions.length === 0) {
          this.toastService.warning(`Generating assessment questions for ${skill.skillName || 'this skill'}... Please try again in a moment.`);
          return;
        }
        this.activeQuiz = quiz;
        this.currentQuestionIndex = 0;
        this.selectedAnswers = {};
        this.quizResult = null;
        this.tabSwitchWarnings = 0;
        this.quizDisqualified = false;
        this.showQuizModal = true;
        this.startQuestionTimer();
      },
      error: () => {
        this.loadingQuizSkillId = null;
        this.toastService.error(`Failed to load assessment for ${skill.skillName || 'this skill'}. Please try again.`);
      }
    });
  }

  openQuiz(assessmentId: string): void {
    this.apiService.getAssessmentForTaking(assessmentId).subscribe({
      next: (quiz) => {
        this.activeQuiz = quiz;
        this.currentQuestionIndex = 0;
        this.selectedAnswers = {};
        this.quizResult = null;
        this.tabSwitchWarnings = 0;
        this.quizDisqualified = false;
        this.showQuizModal = true;
        this.startQuestionTimer();
      },
      error: () => {
        this.toastService.error('Could not load quiz questions.');
      }
    });
  }

  selectQuizAnswer(questionId: number, optionIndex: number): void {
    this.selectedAnswers[questionId] = optionIndex;
  }

  submitQuizAnswers(): void {
    if (!this.activeQuiz || this.submittingQuiz) return;
    this.stopQuestionTimer();
    this.submittingQuiz = true;

    this.apiService.submitAssessment(this.activeQuiz.id, this.selectedAnswers).subscribe({
      next: (res) => {
        this.submittingQuiz = false;
        this.quizResult = res;
        if (res.passed) {
          this.toastService.success(`🎉 Passed with ${res.score}%! Verified Skill Badge awarded.`, 'Assessment Passed');
          this.loadProfile();
        } else {
          this.toastService.warning(`Scored ${res.score}%. Need ${res.passingScore}% to pass.`, 'Keep Practicing');
        }
      },
      error: () => {
        this.submittingQuiz = false;
        this.toastService.error('Failed to submit assessment.');
      }
    });
  }

  closeQuizModal(): void {
    this.stopQuestionTimer();
    this.showQuizModal = false;
    this.activeQuiz = null;
    this.quizResult = null;
    this.selectedAnswers = {};
    this.currentQuestionIndex = 0;
    this.tabSwitchWarnings = 0;
    this.quizDisqualified = false;
  }
}
