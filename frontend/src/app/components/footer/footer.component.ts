import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <footer class="footer">
      <div class="container footer-content">
        <div class="footer-brand">
          <div class="footer-title">{{ i18n.t('nav.brandTitle') }}</div>
          <p class="footer-desc">
            {{ i18n.t('footer.desc') }}
          </p>
        </div>

        <div class="footer-links">
          <div class="footer-col">
            <h4>{{ i18n.translate('Marketplace', 'የስራ ገበያ') }}</h4>
            <a routerLink="/browse" [queryParams]="{type: 'JOB'}">{{ i18n.translate('Employment', 'መደበኛ ቅጥር') }}</a>
            <a routerLink="/browse" [queryParams]="{type: 'FREELANCE_PROJECT'}">{{ i18n.translate('Freelance Projects', 'የፍሪላንስ ፕሮጀክቶች') }}</a>
            <a routerLink="/browse" [queryParams]="{type: 'LOCAL_SERVICE_REQUEST'}">{{ i18n.translate('Local Services', 'የአካባቢ አገልግሎቶች') }}</a>
          </div>

          <div class="footer-col">
            <h4>{{ i18n.translate('Resources', 'መርጃዎች') }}</h4>
            <a href="javascript:void(0)" (click)="openSupportModal('Help & Support')">{{ i18n.translate('Help & support', 'እገዛ እና ድጋፍ') }}</a>
            <a href="javascript:void(0)" (click)="openSupportModal('Contact Us')">{{ i18n.translate('Contact us', 'ያግኙን') }}</a>
          </div>

          <div class="footer-col">
            <h4>{{ i18n.translate('Company & Legal', 'ድርጅት እና ህጋዊ') }}</h4>
            <a href="javascript:void(0)" (click)="showAboutModal = true">{{ i18n.translate('About us', 'ስለ እኛ') }}</a>
            <a routerLink="/verification">{{ i18n.translate('Trust, safety & security', 'እምነት እና ደህንነት') }}</a>
            <a routerLink="/terms">{{ i18n.translate('Terms of Service', 'የአገልግሎት ውል') }}</a>
            <a routerLink="/privacy">{{ i18n.translate('Privacy Policy', 'የግላዊነት ፖሊሲ') }}</a>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <div class="container footer-bottom-inner">
          <div>&copy; {{ currentYear }} EthioBridge. {{ i18n.translate('All rights reserved.', 'መብቱ በህግ የተጠበቀ ነው።') }}</div>
        </div>
      </div>

      <!-- Help & Contact Modal -->
      <div *ngIf="showSupportModal" style="position:fixed;inset:0;background:rgba(15,23,42,0.7);display:flex;align-items:center;justify-content:center;z-index:9999;padding:1rem;">
        <div class="card" style="max-width:460px;width:100%;padding:1.5rem;background:var(--color-surface,#fff);color:var(--color-text,#0f172a);border-radius:12px;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:1rem;">
            <h3 style="margin:0;">{{ supportTitle }}</h3>
            <button type="button" (click)="showSupportModal = false" style="background:none;border:none;font-size:1.25rem;cursor:pointer;color:inherit;">✕</button>
          </div>
          <div style="display:flex;flex-direction:column;gap:0.75rem;">
            <input type="email" [(ngModel)]="supportEmail" [placeholder]="i18n.translate('Your email address', 'የእርስዎ ኢሜይል')" class="form-input" />
            <input type="text" [(ngModel)]="supportSubject" [placeholder]="i18n.translate('Subject', 'ርዕስ')" class="form-input" />
            <textarea [(ngModel)]="supportMessage" rows="4" [placeholder]="i18n.translate('How can we help you?', 'እንዴት ልንረዳዎ እንችላለን?')" class="form-textarea"></textarea>
            <div style="display:flex;justify-content:flex-end;gap:0.5rem;margin-top:0.5rem;">
              <button type="button" (click)="showSupportModal = false" class="btn btn-outline">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
              <button type="button" (click)="submitSupport()" class="btn btn-primary">{{ i18n.translate('Send Message', 'መልእክት ላክ') }}</button>
            </div>
          </div>
        </div>
      </div>

      <!-- About Us Modal -->
      <div *ngIf="showAboutModal" style="position:fixed;inset:0;background:rgba(15,23,42,0.7);display:flex;align-items:center;justify-content:center;z-index:9999;padding:1rem;">
        <div class="card" style="max-width:480px;width:100%;padding:1.5rem;background:var(--color-surface,#fff);color:var(--color-text,#0f172a);border-radius:12px;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem;">
            <h3 style="margin:0;">{{ i18n.translate('About EthioBridge', 'ስለ ኢትዮብሪጅ') }}</h3>
            <button type="button" (click)="showAboutModal = false" style="background:none;border:none;font-size:1.25rem;cursor:pointer;color:inherit;">✕</button>
          </div>
          <p style="line-height:1.6;margin-bottom:1rem;">
            {{ i18n.translate('EthioBridge connects Ethiopian businesses, clients, and verified professionals with milestone-based escrow protection, Chapa/Telebirr local payments, and AI-assisted talent matching.', 'ኢትዮብሪጅ የኢትዮጵያን አሰሪዎች እና የተረጋገጡ ባለሙያዎችን በአስተማማኝ የእስክሮው ክፍያ እና በAI እገዛ ያገናኛል።') }}
          </p>
          <div style="display:flex;justify-content:flex-end;">
            <button type="button" (click)="showAboutModal = false" class="btn btn-primary">{{ i18n.translate('Close', 'ዝጋ') }}</button>
          </div>
        </div>
      </div>
    </footer>
  `,
  styles: [`
    .footer {
      background-color: var(--color-charcoal);
      color: var(--color-mist);
      margin-top: auto;
      border-top: 1px solid rgba(216, 207, 208, 0.2);
    }
    .footer-content {
      padding: 3.5rem 1.5rem 2.5rem;
      display: flex;
      justify-content: space-between;
      gap: 3rem;
      flex-wrap: wrap;
    }
    .footer-brand {
      max-width: 380px;
    }
    .footer-title {
      font-size: 1.5rem;
      font-weight: 800;
      color: #FFFFFF;
      margin-bottom: 0.75rem;
    }
    .footer-desc {
      color: var(--color-taupe);
      font-size: 0.9375rem;
      line-height: 1.6;
    }
    .footer-links {
      display: flex;
      gap: 3rem;
      flex-wrap: wrap;
    }
    .footer-col h4 {
      color: #FFFFFF;
      font-size: 0.9375rem;
      margin-bottom: 1rem;
      text-transform: uppercase;
      letter-spacing: 0.05em;
    }
    .footer-col a {
      display: block;
      color: var(--color-taupe);
      margin-bottom: 0.5rem;
      font-size: 0.875rem;
      text-decoration: none;
      transition: color 0.15s ease;
    }
    .footer-col a:hover {
      color: var(--color-cyan);
    }
    .footer-bottom {
      border-top: 1px solid rgba(255, 255, 255, 0.08);
      padding: 1.25rem 0;
      font-size: 0.875rem;
      color: var(--color-taupe);
    }
    .footer-bottom-inner {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 0.75rem;
    }
  `]
})
export class FooterComponent {
  currentYear = new Date().getFullYear();
  showSupportModal = false;
  showAboutModal = false;
  supportTitle = 'Help & Support';
  supportEmail = '';
  supportSubject = '';
  supportMessage = '';

  constructor(public i18n: I18nService, private toastService: ToastService) {}

  openSupportModal(title: string): void {
    this.supportTitle = title;
    this.showSupportModal = true;
  }

  submitSupport(): void {
    if (!this.supportEmail.trim() || !this.supportMessage.trim()) {
      this.toastService.error(this.i18n.translate('Please enter your email and message.', 'እባክዎ ኢሜይል እና መልእክትዎን ያስገቡ።'));
      return;
    }
    this.showSupportModal = false;
    this.supportEmail = '';
    this.supportSubject = '';
    this.supportMessage = '';
    this.toastService.success(this.i18n.translate('Your support request has been sent! Our team will reply shortly.', 'የድጋፍ መልእክትዎ ተልኳል። ቡድናችን በቅርቡ ይመልስልዎታል።'));
  }
}
