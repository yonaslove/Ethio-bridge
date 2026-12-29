import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';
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

      <!-- Change Password -->
      <div class="card form-card" style="margin-top: 1.5rem;">
        <h3 style="margin: 0 0 0.75rem;">{{ i18n.translate('Account Security — Change Password', 'የመለያ ደህንነት — የይለፍ ቃል ቀይር') }}</h3>
        <div style="display: flex; gap: 0.75rem; flex-wrap: wrap; align-items: center;">
          <input type="password" [(ngModel)]="currentPassword" [placeholder]="i18n.translate('Current password', 'የአሁኑ የይለፍ ቃል')" class="form-input" style="flex: 1; min-width: 180px;" />
          <input type="password" [(ngModel)]="newPassword" [placeholder]="i18n.translate('New password (min 6 chars)', 'አዲስ የይለፍ ቃል (ቢያንስ 6 ፊደላት)')" class="form-input" style="flex: 1; min-width: 200px;" />
          <button type="button" (click)="updatePassword()" [disabled]="changingPassword" class="btn btn-outline">
            {{ changingPassword ? i18n.translate('Updating...', 'በማዘመን ላይ...') : i18n.translate('Update Password', 'የይለፍ ቃል አዘምን') }}
          </button>
        </div>
      </div>

      <!-- Organization / Employer Team Seats -->
      <div class="card form-card" style="margin-top: 1.5rem;">
        <div>
          <h3 style="margin: 0 0 0.25rem;">👥 {{ i18n.translate('Organization Team Seats', 'የድርጅት ቡድን አባላት', 'ኣባላት ጋንታ ትካል', 'Miseensota Garee Dhaabbataa') }}</h3>
          <p style="margin: 0; font-size: 0.88rem; color: var(--color-slate);">
            {{ i18n.translate('Invite HR managers, interviewers, or finance approvers under your employer account.', 'የሰው ሃይል እና የፋይናንስ ባለሙያዎችን ወደ አሰሪ አካውንትዎ ይጋብዙ።', 'ናይ ሰብ ሓይልን ፋይናንስን ሰብ ሞያ ናብ ትካልኩም ዓድሙ።', 'Hojjettoota HR fi faayinaansii gara herrega dhaabbata keessaniitti afeeraa.') }}
          </p>
        </div>

        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 0.6rem;">
          <input type="email" [(ngModel)]="inviteEmail" class="form-input" placeholder="colleague@company.et" />
          <input type="text" [(ngModel)]="inviteName" class="form-input" placeholder="Full Name" />
          <select [(ngModel)]="inviteRole" class="form-select">
            <option value="HIRING_MANAGER">Hiring Manager</option>
            <option value="INTERVIEWER">Interviewer</option>
            <option value="FINANCE_APPROVER">Finance Approver</option>
            <option value="ADMIN">Team Admin</option>
          </select>
          <button type="button" (click)="inviteMember()" [disabled]="inviting || !inviteEmail" class="btn btn-primary">
            {{ inviting ? '...' : i18n.translate('Invite Seat', 'አባል ጋብዝ', 'ኣባል ዓድም', 'Afeeri') }}
          </button>
        </div>

        <div *ngIf="teamMembers.length > 0" style="display: flex; flex-direction: column; gap: 0.5rem;">
          <div *ngFor="let m of teamMembers" style="display: flex; justify-content: space-between; align-items: center; padding: 0.65rem 0.85rem; border: 1px solid var(--color-border); border-radius: 8px; flex-wrap: wrap; gap: 0.5rem;">
            <div>
              <strong>{{ m.memberName || m.memberEmail }}</strong>
              <span style="font-size: 0.8rem; color: var(--color-slate); margin-left: 0.5rem;">{{ m.memberEmail }} &bull; {{ m.role }} ({{ m.status }})</span>
            </div>
            <button *ngIf="m.status !== 'REVOKED'" type="button" (click)="revokeMember(m.id)" class="btn btn-outline btn-xs" style="color: #b91c1c; border-color: #fecaca;">
              {{ i18n.translate('Revoke', 'ሰርዝ', 'ሰርዝ', 'Haqi') }}
            </button>
          </div>
        </div>

        <div *ngIf="incomingInvites.length > 0" style="border-top: 1px solid var(--color-border); padding-top: 1rem;">
          <strong style="font-size: 0.88rem;">{{ i18n.translate('Workspace Invitations Received', 'የቀረቡልዎ የቡድን ግብዣዎች') }}</strong>
          <div *ngFor="let inv of incomingInvites" style="display: flex; justify-content: space-between; align-items: center; margin-top: 0.5rem; padding: 0.6rem 0.8rem; background: #f8fafc; border-radius: 8px;">
            <span><strong>{{ inv.ownerName || inv.ownerEmail }}</strong> ({{ inv.role }} &bull; {{ inv.status }})</span>
            <button *ngIf="inv.status === 'INVITED'" type="button" (click)="acceptInvite(inv.id)" class="btn btn-primary btn-xs">
              ✓ {{ i18n.translate('Accept Seat', 'ግብዣ ተቀበል', 'ዕድመ ተቐበል', 'Afeerraa Fudhadhu') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Active Security Sessions -->
      <div class="card form-card" style="margin-top: 1.5rem;">
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
          <div>
            <h3 style="margin: 0 0 0.2rem;">🔐 {{ i18n.translate('Active Security Sessions', 'ንቁ የመግቢያ ክፍለ-ጊዜዎች', 'ንጡፋት ሰዓታት መእተዊ', 'Yeroo Seensaa Hojii Irra Jiru') }}</h3>
            <p style="margin: 0; font-size: 0.85rem; color: var(--color-slate);">{{ activeSessions.length }} {{ i18n.translate('active device session(s)', 'ንቁ መግቢያ(ዎች)') }}</p>
          </div>
          <button type="button" (click)="revokeOtherSessions()" class="btn btn-outline btn-sm">
            🚪 {{ i18n.translate('Sign Out Other Devices', 'ሌሎች መሳሪያዎችን አውጣ', 'ካልኦት መሳርሕታት ኣውጽእ', 'Meeshaalee Biroo Baasi') }}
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
  teamMembers: any[] = [];
  incomingInvites: any[] = [];
  activeSessions: any[] = [];
  inviteEmail = '';
  inviteName = '';
  inviteRole = 'HIRING_MANAGER';
  inviting = false;

  constructor(
    private apiService: ApiService,
    private authService: AuthService,
    private toastService: ToastService,
    public i18n: I18nService
  ) {}

  ngOnInit(): void {
    this.apiService.getLocations().subscribe(l => this.locations = l || []);
    this.apiService.getSeekerProfile().subscribe(p => {
      this.profile = p;
      this.locationSelectValue = p?.locationId ?? null;
    });
    this.loadTeamAndSessions();
  }

  loadTeamAndSessions(): void {
    this.apiService.getTeamMembers().subscribe({ next: d => this.teamMembers = d || [], error: () => {} });
    this.apiService.getMyTeamMemberships().subscribe({ next: d => this.incomingInvites = d || [], error: () => {} });
    this.authService.getMySessions().subscribe({ next: s => this.activeSessions = s || [], error: () => {} });
  }

  inviteMember(): void {
    if (!this.inviteEmail.trim()) return;
    this.inviting = true;
    this.apiService.inviteTeamMember({ email: this.inviteEmail.trim(), name: this.inviteName.trim(), role: this.inviteRole }).subscribe({
      next: () => {
        this.inviting = false;
        this.inviteEmail = '';
        this.inviteName = '';
        this.toastService.success('Team invitation sent.');
        this.loadTeamAndSessions();
      },
      error: (err) => {
        this.inviting = false;
        this.toastService.error(err?.error?.message || 'Could not invite team member.');
      }
    });
  }

  acceptInvite(id: string): void {
    this.apiService.acceptTeamInvitation(id).subscribe({
      next: () => {
        this.toastService.success('Team seat activated.');
        this.loadTeamAndSessions();
      },
      error: (err) => this.toastService.error(err?.error?.message || 'Failed to accept invitation.')
    });
  }

  revokeMember(id: string): void {
    this.apiService.revokeTeamMember(id).subscribe({
      next: () => {
        this.toastService.info('Team seat revoked.');
        this.loadTeamAndSessions();
      },
      error: (err) => this.toastService.error(err?.error?.message || 'Failed to revoke seat.')
    });
  }

  revokeOtherSessions(): void {
    this.authService.revokeOtherSessions(false).subscribe({
      next: (res) => {
        this.toastService.success(res.message || 'Signed out other sessions.');
        this.loadTeamAndSessions();
      },
      error: () => this.toastService.error('Could not revoke sessions.')
    });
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
