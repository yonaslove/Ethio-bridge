import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { ToastService } from '../../services/toast.service';
import { I18nService } from '../../services/i18n.service';

@Component({
  selector: 'app-sandbox-checkout',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="checkout-shell">
      <div class="checkout-card">
        <div class="gateway-header">
          <div class="brand-row">
            <span class="chapa-badge">🛡️ {{ i18n.translate('CHAPA TEST-MODE GATEWAY', 'የቻፓ የሙከራ ክፍያ በር') }}</span>
            <span class="mode-pill">{{ i18n.translate('SANDBOX CHECKOUT', 'የሙከራ ክፍያ') }}</span>
          </div>
          <h2>{{ title || i18n.translate('Complete Payment', 'ክፍያውን ያጠናቅቁ') }}</h2>
          <p class="tx-line">{{ i18n.translate('Transaction Ref:', 'የግብይት መለያ:') }} <code>{{ txRef }}</code></p>
        </div>

        <div class="amount-box">
          <span class="amount-label">{{ i18n.translate('Total Payable', 'ጠቅላላ የሚከፈል') }}</span>
          <div class="amount-value">{{ amount | number:'1.2-2' }} <small>ETB</small></div>
          <span class="rail-tag">{{ i18n.translate('Payment Method:', 'የክፍያ ዘዴ:') }} <strong>{{ formatRail(rail) }}</strong></span>
        </div>

        <div class="step-notice">
          🔒 <strong>{{ i18n.translate('Required Test-Mode Step:', 'የሚፈለግ የሙከራ እርምጃ:') }}</strong> {{ i18n.translate('Enter your Ethiopian test wallet / phone number and OTP below, then click Pay & Confirm to authorize this transaction.', 'የሙከራ ስልክ ቁጥርዎን እና OTP ኮዱን ያስገቡና ክፍያውን ያረጋግጡ።') }}
        </div>

        <div class="form-section">
          <div class="form-group">
            <label>{{ i18n.translate('Test Mobile Number (Telebirr / CBE Birr / M-Pesa)', 'የሙከራ ሞባይል ቁጥር (ቴሌብር / CBE ብር)') }}</label>
            <input type="tel" [(ngModel)]="phoneNumber" class="form-control" placeholder="e.g. 0911223344" />
          </div>

          <div class="form-group">
            <label>{{ i18n.translate('Test Verification PIN / OTP Code', 'የሙከራ ማረጋገጫ OTP ኮድ') }}</label>
            <input type="text" [(ngModel)]="otpCode" class="form-control" placeholder="Enter test OTP (e.g. 1234)" maxlength="8" />
          </div>
        </div>

        <div *ngIf="errorMessage" class="error-banner">
          ⚠️ {{ errorMessage }}
        </div>

        <div class="checkout-actions">
          <button type="button" class="btn-cancel" (click)="cancelPayment()" [disabled]="processing">
            ✕ {{ i18n.translate('Cancel Payment', 'ክፍያውን ሰርዝ') }}
          </button>
          <button type="button" class="btn-pay" (click)="confirmPayment()" [disabled]="processing">
            {{ processing ? i18n.translate('Authorizing Payment...', 'ክፍያ በማረጋገጥ ላይ...') : '✓ ' + i18n.translate('Pay & Confirm', 'ክፈል እና አረጋግጥ') + ' (' + (amount | number:'1.2-2') + ' ETB)' }}
          </button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .checkout-shell {
      min-height: 80vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 2rem 1rem;
      background: linear-gradient(135deg, #F0FDF4 0%, #EFF6FF 100%);
    }
    .checkout-card {
      width: 100%;
      max-width: 480px;
      background: #fff;
      border-radius: 16px;
      box-shadow: 0 20px 45px rgba(15, 23, 42, 0.12);
      border: 1px solid #E2E8F0;
      padding: 1.75rem;
    }
    .brand-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.5rem;
      margin-bottom: 0.85rem;
      flex-wrap: wrap;
    }
    .chapa-badge {
      background: #166534;
      color: #fff;
      font-size: 0.72rem;
      font-weight: 800;
      padding: 0.25rem 0.65rem;
      border-radius: 999px;
      letter-spacing: 0.03em;
    }
    .mode-pill {
      background: #FEF3C7;
      color: #92400E;
      border: 1px solid #FDE68A;
      font-size: 0.7rem;
      font-weight: 700;
      padding: 0.2rem 0.55rem;
      border-radius: 6px;
    }
    .gateway-header h2 {
      margin: 0 0 0.3rem 0;
      font-size: 1.35rem;
      color: #0F172A;
    }
    .tx-line {
      margin: 0;
      font-size: 0.8rem;
      color: #64748B;
    }
    .amount-box {
      margin: 1.25rem 0;
      padding: 1rem;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 12px;
      text-align: center;
    }
    .amount-label {
      font-size: 0.78rem;
      color: #64748B;
      text-transform: uppercase;
      font-weight: 700;
    }
    .amount-value {
      font-size: 2rem;
      font-weight: 800;
      color: #16A34A;
      margin: 0.25rem 0;
    }
    .amount-value small {
      font-size: 1rem;
      color: #334155;
    }
    .rail-tag {
      font-size: 0.8rem;
      color: #475569;
    }
    .step-notice {
      background: #EFF6FF;
      border: 1px solid #BFDBFE;
      color: #1E3A8A;
      font-size: 0.8rem;
      border-radius: 8px;
      padding: 0.65rem 0.8rem;
      margin-bottom: 1rem;
      line-height: 1.45;
    }
    .form-group {
      margin-bottom: 0.9rem;
    }
    .form-group label {
      display: block;
      font-size: 0.8rem;
      font-weight: 700;
      color: #334155;
      margin-bottom: 0.35rem;
    }
    .form-control {
      width: 100%;
      box-sizing: border-box;
      padding: 0.6rem 0.75rem;
      border: 1px solid #CBD5E1;
      border-radius: 8px;
      font-size: 0.92rem;
    }
    .error-banner {
      background: #FEF2F2;
      color: #991B1B;
      border: 1px solid #FECACA;
      padding: 0.55rem 0.75rem;
      border-radius: 8px;
      font-size: 0.82rem;
      margin-bottom: 0.9rem;
    }
    .checkout-actions {
      display: flex;
      gap: 0.75rem;
      margin-top: 1.15rem;
    }
    .btn-cancel {
      flex: 1;
      padding: 0.7rem;
      border-radius: 10px;
      border: 1px solid #CBD5E1;
      background: #fff;
      color: #475569;
      font-weight: 700;
      cursor: pointer;
    }
    .btn-pay {
      flex: 2;
      padding: 0.75rem 1rem;
      border-radius: 10px;
      border: none;
      background: #16A34A;
      color: #fff;
      font-weight: 800;
      cursor: pointer;
      box-shadow: 0 4px 12px rgba(22, 163, 74, 0.28);
    }
    .btn-pay:disabled, .btn-cancel:disabled {
      opacity: 0.65;
      cursor: not-allowed;
    }
  `]
})
export class SandboxCheckoutComponent implements OnInit {
  txRef = '';
  amount = 500;
  rail = 'CHAPA';
  title = 'EthioBridge Payment';
  returnUrl = '';
  phoneNumber = '0911223344';
  otpCode = '1234';
  processing = false;
  errorMessage = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private toastService: ToastService,
    public i18n: I18nService
  ) {}

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      this.txRef = params['tx_ref'] || '';
      this.amount = Number(params['amount']) || 500;
      this.rail = params['rail'] || 'CHAPA';
      this.title = params['title'] || 'EthioBridge Payment';
      this.returnUrl = params['return_url'] || '';
    });
  }

  formatRail(rail: string): string {
    const labels: Record<string, string> = {
      TELEBIRR: 'Telebirr (Test Mode)',
      CBE_BIRR: 'CBEBirr (Test Mode)',
      AWASH_BIRR: 'AwashBirr (Test Mode)',
      AWASH_BANK: 'Awash Bank Direct (Test Mode)',
      COOPAY_EBIRR: 'Coopay-Ebirr (Test Mode)',
      MPESA: 'M-Pesa (Test Mode)',
      CARD: 'Credit / Debit Card (Test Mode)',
      CBE_TRANSFER: 'CBE Bank Transfer (Test Mode)',
      AMOLE: 'Amole - Dashen Bank (Test Mode)',
      ENAT_BANK: 'Enat Bank Direct (Test Mode)',
      AMHARA_BANK: 'Amhara Bank Direct (Test Mode)',
      COOP: 'COOP Bank Direct (Test Mode)',
      PAYPAL: 'PayPal via Chapa (Test Mode)',
      CHAPA: 'Chapa Unified Test Gateway'
    };
    const key = (rail || '').trim().toUpperCase();
    return labels[key] || (rail ? `${rail} (Test Mode)` : 'Chapa Test Mode');
  }

  confirmPayment(): void {
    if (!this.txRef) {
      this.errorMessage = 'Missing transaction reference.';
      return;
    }
    if (!this.phoneNumber || this.phoneNumber.trim().length < 9) {
      this.errorMessage = 'Please enter a valid Ethiopian test phone number (e.g. 0911223344).';
      return;
    }
    if (!this.otpCode || this.otpCode.trim().length < 4) {
      this.errorMessage = 'Please enter the 4-digit test OTP/PIN (e.g. 1234).';
      return;
    }

    this.errorMessage = '';
    this.processing = true;

    this.apiService.confirmSandboxPayment(this.txRef).subscribe({
      next: () => {
        this.processing = false;
        this.toastService.success('Test payment authorized! Returning to verify...', 'Payment Authorized');
        if (this.returnUrl) {
          window.location.href = this.returnUrl;
        } else {
          this.router.navigate(['/listings/my']);
        }
      },
      error: (err) => {
        this.processing = false;
        this.errorMessage = err?.error?.message || 'Could not authorize test payment.';
      }
    });
  }

  private getFallbackCancelRoute(): string {
    if (this.returnUrl.includes('/contracts')) return '/contracts';
    if (this.returnUrl.includes('/profile/provider')) return '/profile/provider';
    return '/listings/my';
  }

  cancelPayment(): void {
    const targetRoute = this.getFallbackCancelRoute();
    if (!this.txRef) {
      this.router.navigate([targetRoute]);
      return;
    }
    this.processing = true;
    this.apiService.cancelSandboxPayment(this.txRef).subscribe({
      next: () => {
        this.processing = false;
        this.toastService.info('Payment was cancelled and no charge was made.', 'Payment Cancelled');
        this.router.navigate([targetRoute]);
      },
      error: () => {
        this.processing = false;
        this.router.navigate([targetRoute]);
      }
    });
  }
}
