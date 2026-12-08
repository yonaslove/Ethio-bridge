import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-wallet',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="container wallet-page">
      <div class="page-header">
        <div>
          <h1>💰 {{ i18n.translate('Wallet, Payouts & ETB Receipts', 'ዋሌት፣ ክፍያ እና ደረሰኞች', 'ዋሌት፣ ክፍሊትን ደረሰኛትን', 'Kiisha, Kaffaltii & Nagaheewwan ETB') }}</h1>
          <p class="subtitle">
            {{ i18n.translate('Manage your Telebirr / CBE payout account and download verified ETB PDF receipts.', 'የቴሌብር / ሲቢኢ የክፍያ መለያዎን ያስተዳድሩ እና የብር ደረሰኞችን ያውርዱ።', 'ናይ ቴሌብር / CBE ኣካውንትኹም ኣመሓድሩን ደረሰኛት PDF ኣውርዱን።', 'Herrega kaffaltii Telebirr / CBE keessan bulchaa akkasumas nagahee PDF buufadhaa.') }}
          </p>
        </div>
        <a routerLink="/contracts" class="btn btn-outline">
          ← {{ i18n.translate('Escrow & Contracts', 'ውሎች እና እስክሮው', 'ውዕላትን ኢስክሮውን', 'Waliigaltee & Escrow') }}
        </a>
      </div>

      <!-- KPI Summary -->
      <div class="kpi-grid">
        <div class="kpi-card">
          <span class="kpi-label">{{ i18n.translate('Net Settled Earnings', 'የተጣራ ገቢ', 'ዝተረኽበ ጽሩይ እቶት', 'Galii Qulqulluu Kaffalame') }}</span>
          <strong class="kpi-value text-teal">{{ totalNetEarnings | number:'1.2-2' }} ETB</strong>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">{{ i18n.translate('Platform Service Fees (10%)', 'የመድረክ አገልግሎት ክፍያ (10%)', 'ክፍሊት ኣገልግሎት መድረኽ (10%)', 'Kaffaltii Tajaajilaa (10%)') }}</span>
          <strong class="kpi-value">{{ totalFeesDeducted | number:'1.2-2' }} ETB</strong>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">{{ i18n.translate('Total Checkout Deposits', 'ጠቅላላ የተከፈለ', 'ጠቕላላ ዝተኸፈለ', 'Waliigala Kaffalame') }}</span>
          <strong class="kpi-value">{{ totalPaidDeposits | number:'1.2-2' }} ETB</strong>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">{{ i18n.translate('Available to Withdraw', 'ለማውጣት ዝግጁ ቀሪ ሂሳብ', 'ንምውጻእ ድሉው ዘሎ', 'Maallaqa Baafachuuf Qophaa\'e') }}</span>
          <strong class="kpi-value text-teal">{{ availableBalance | number:'1.2-2' }} ETB</strong>
          <small class="kpi-sub">{{ i18n.translate('Withdrawn:', 'የወጣ:', 'ዝወጸ:', 'Kan bahe:') }} {{ totalWithdrawn | number:'1.2-2' }} ETB</small>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">{{ i18n.translate('Active Payout Rail', 'የተመረጠ የክፍያ መንገድ', 'ዝተመርጸ መንገዲ ክፍሊት', 'Karaa Kaffaltii Filatame') }}</span>
          <strong class="kpi-value">{{ payoutMethod }}</strong>
          <small class="kpi-sub">{{ payoutAccount || 'Not set yet' }}</small>
        </div>
      </div>

      <!-- Direct Withdrawal Card -->
      <div class="card payout-card">
        <div class="card-header-row">
          <div>
            <h3>💸 {{ i18n.translate('Withdraw Funds to Telebirr / Bank', 'ገንዘብ ወደ ቴሌብር / ባንክ አውጣ', 'ገንዘብ ናብ ቴሌብር / ባንኪ ኣውጽእ', 'Maallaqa Gara Telebirr / Baankiitti Baasi') }}</h3>
            <p class="hint">
              {{ i18n.translate('Minimum withdrawal: 10.00 ETB. Instant PDF receipt issued with Ethiopian Calendar date.', 'ዝቅተኛ መጠን: 10.00 ብር። ወዲያውኑ የብር ደረሰኝ ይዘጋጃል።', 'ዝተሓተ መጠን: 10.00 ETB።', 'Hamma xiqqaa: 10.00 ETB.') }}
            </p>
          </div>
          <span class="badge badge-verified">ETB {{ availableBalance | number:'1.2-2' }}</span>
        </div>

        <form (ngSubmit)="submitWithdrawal()" style="display: flex; gap: 0.75rem; align-items: flex-end; flex-wrap: wrap;">
          <div class="form-group" style="flex: 1; min-width: 220px;">
            <label class="form-label">{{ i18n.translate('Withdrawal Amount (ETB)', 'የሚወጣው የገንዘብ መጠን (ብር)', 'መጠን ዝወጽእ ገንዘብ (ETB)', 'Hamma Baafamu (ETB)') }}</label>
            <input type="number" [(ngModel)]="withdrawAmount" name="withdrawAmount" min="10" [max]="availableBalance" step="0.01" class="form-input" placeholder="e.g. 500" />
          </div>
          <button type="submit" [disabled]="withdrawing || withdrawAmount < 10 || withdrawAmount > availableBalance" class="btn btn-primary">
            {{ withdrawing ? i18n.translate('Processing...', 'በሂደት ላይ...') : '💸 ' + i18n.translate('Request Withdrawal', 'ገንዘብ አውጣ', 'ገንዘብ ኣውጽእ', 'Baafachuu Gaafadhu') }}
          </button>
        </form>

        <div *ngIf="withdrawals.length > 0" class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>{{ i18n.translate('Transfer Ref', 'መለያ') }}</th>
                <th>{{ i18n.translate('Date', 'ቀን') }}</th>
                <th>{{ i18n.translate('Destination', 'መድረሻ') }}</th>
                <th>{{ i18n.translate('Amount', 'መጠን') }}</th>
                <th>{{ i18n.translate('Status', 'ሁኔታ') }}</th>
                <th>{{ i18n.translate('Receipt', 'ደረሰኝ') }}</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let w of withdrawals">
                <td class="mono">{{ w.transferRef }}</td>
                <td>{{ (w.settledAt || w.createdAt) | date:'short' }}</td>
                <td><strong>{{ w.payoutMethod }}</strong> &bull; {{ w.payoutAccount }}</td>
                <td class="text-teal"><strong>{{ w.amount | number:'1.2-2' }} ETB</strong></td>
                <td>
                  <span class="status-pill" [ngClass]="w.status === 'SETTLED' ? 'status-success' : (w.status === 'FAILED' ? 'status-failed' : 'status-pending')">
                    {{ w.status }}
                  </span>
                </td>
                <td>
                  <button type="button" class="btn btn-outline btn-xs" (click)="downloadReceipt(w.transferRef)">📄 PDF</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Payout Account Setup Card -->
      <div class="card payout-card">
        <div class="card-header-row">
          <div>
            <h3>🏦 {{ i18n.translate('Provider Payout Destination Setup', 'የባለሙያ ክፍያ መቀበያ አድራሻ', 'ኣድራሻ መቐበሊ ክፍሊት ሰብ ሞያ', 'Teessoo Kaffaltii Fudhannaa Ogeessaa') }}</h3>
            <p class="hint">
              {{ i18n.translate('Escrow milestone releases automatically route 90% net payout to this verified account.', 'አሰሪው ክፍያ ሲለቅ 90% የተጣራ ክፍያ በቀጥታ ወደዚህ መለያ ይላካል።', 'ክፍያ ምስ ተለቀቐ 90% ናብዚ ኣካውንት ብቐጥታ ይኣቱ።', 'Yeroo Escrow gad-lakkifamu %90 kallattiin gara herrega kanaatti ergama.') }}
            </p>
          </div>
          <span class="badge" [ngClass]="payoutVerified ? 'badge-verified' : 'badge-pending'">
            {{ payoutVerified ? '✓ ' + i18n.translate('Identity Verified', 'መታወቂያው የተረጋገጠ') : i18n.translate('Standard Payout Rail', 'መደበኛ የክፍያ መንገድ') }}
          </span>
        </div>

        <form (ngSubmit)="savePayoutSettings()" class="payout-form">
          <div class="form-row-grid">
            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Payout Method / Rail', 'የክፍያ አይነት', 'ዓይነት ክፍሊት', 'Gosa Kaffaltii') }}</label>
              <select [(ngModel)]="payoutMethod" name="payoutMethod" class="form-input">
                <option value="TELEBIRR">Telebirr Mobile Wallet (ቴሌብር)</option>
                <option value="CBE_BIRR">CBE Birr Mobile Wallet</option>
                <option value="CBE_BANK">Commercial Bank of Ethiopia (CBE Account)</option>
                <option value="AWASH">Awash Bank / AwashBirr</option>
                <option value="MPESA">Safaricom M-Pesa Ethiopia</option>
              </select>
            </div>

            <div class="form-group">
              <label class="form-label">
                {{ payoutMethod === 'TELEBIRR' || payoutMethod === 'CBE_BIRR' || payoutMethod === 'MPESA'
                  ? i18n.translate('Mobile Number (09... or 07...)', 'የሞባይል ቁጥር (09... ወይም 07...)', 'ቁጽሪ ሞባይል (09... ወይ 07...)', 'Lakkoofsa Bilbilaa (09... ykn 07...)')
                  : i18n.translate('Bank Account Number', 'የባንክ ሂሳብ ቁጥር', 'ቁጽሪ ሕሳብ ባንኪ', 'Lakkoofsa Herrega Baankii') }} *
              </label>
              <input
                type="text"
                [(ngModel)]="payoutAccount"
                name="payoutAccount"
                class="form-input"
                [placeholder]="payoutMethod === 'CBE_BANK' ? 'e.g. 1000234567891' : 'e.g. 0911223344'"
                required />
            </div>

            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Account Holder Full Name', 'የሂሳብ ባለቤት ሙሉ ስም', 'ምሉእ ስም በዓል ሕሳብ', 'Maqaa Guutuu Abbaa Herregaa') }} *</label>
              <input type="text" [(ngModel)]="payoutAccountName" name="payoutAccountName" class="form-input" placeholder="e.g. Dawit Tadesse" required />
            </div>

            <div class="form-group" *ngIf="payoutMethod === 'CBE_BANK' || payoutMethod === 'AWASH'">
              <label class="form-label">{{ i18n.translate('Bank / Branch Name', 'የባንክ / ቅርንጫፍ ስም', 'ስም ባንኪ / ጨንፈር', 'Maqaa Baankii / Damee') }}</label>
              <input type="text" [(ngModel)]="bankName" name="bankName" class="form-input" placeholder="e.g. Commercial Bank of Ethiopia - Bole" />
            </div>
          </div>

          <div class="form-actions">
            <button type="submit" [disabled]="savingSettings" class="btn btn-primary">
              {{ savingSettings ? i18n.translate('Saving...', 'በማስቀመጥ ላይ...') : i18n.translate('Save Payout Settings', 'የክፍያ መለያ አስቀምጥ') }}
            </button>
          </div>
        </form>
      </div>

      <!-- Escrow Payouts Received (Providers) -->
      <div class="card section-card">
        <h3>📥 {{ i18n.translate('Escrow Earnings & Payout Ledger', 'የእስክሮው ገቢ እና ክፍያዎች', 'ዝተረኽበ እቶት ኢስክሮው', 'Galii & Kaffaltii Escrow') }}</h3>
        <div *ngIf="loading" class="empty-msg">Loading ledger...</div>
        <div *ngIf="!loading && payouts.length === 0" class="empty-msg">
          {{ i18n.translate('No escrow payouts settled yet. Payouts appear automatically when clients release milestones.', 'እስካሁን የተለቀቀ ክፍያ የለም።', 'ክሳብ ሕጂ ዝተለቀቐ ክፍሊት የለን።', 'Hanga ammaatti kaffaltiin gad-lakkifame hin jiru.') }}
        </div>
        <div *ngIf="!loading && payouts.length > 0" class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>{{ i18n.translate('Reference', 'መለያ ቁጥር') }}</th>
                <th>{{ i18n.translate('Date', 'ቀን') }}</th>
                <th>{{ i18n.translate('Rail / Account', 'መንገድ / መለያ') }}</th>
                <th>{{ i18n.translate('Gross (ETB)', 'ጠቅላላ (ብር)') }}</th>
                <th>{{ i18n.translate('Fee (10%)', 'ክፍያ (10%)') }}</th>
                <th>{{ i18n.translate('Net Settled', 'የተጣራ ክፍያ') }}</th>
                <th>{{ i18n.translate('Status', 'ሁኔታ') }}</th>
                <th>{{ i18n.translate('Receipt', 'ደረሰኝ') }}</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let p of payouts">
                <td class="mono">{{ p.payoutReference }}</td>
                <td>{{ (p.settledAt || p.createdAt) | date:'mediumDate' }}</td>
                <td>
                  <strong>{{ p.payoutMethod }}</strong>
                  <div class="small-muted">{{ p.payoutAccount }}</div>
                </td>
                <td>{{ p.grossAmount | number:'1.2-2' }}</td>
                <td class="text-muted">-{{ p.feeAmount | number:'1.2-2' }}</td>
                <td class="text-teal"><strong>{{ p.netAmount | number:'1.2-2' }} ETB</strong></td>
                <td><span class="status-pill status-success">{{ p.status }}</span></td>
                <td>
                  <button type="button" class="btn btn-outline btn-xs" (click)="downloadReceipt(p.payoutReference)">
                    📄 PDF
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Checkout & Deposit Transactions -->
      <div class="card section-card">
        <h3>🧾 {{ i18n.translate('Payments, Deposits & Chapa Checkout History', 'የክፍያ እና የቻፓ ግብይት ታሪክ', 'ታሪኽ ክፍሊትን ቻፓን', 'Seenaa Kaffaltii & Chapa') }}</h3>
        <div *ngIf="!loading && payments.length === 0" class="empty-msg">
          {{ i18n.translate('No payment transactions recorded yet.', 'እስካሁን ምንም የክፍያ ግብይት የለም።') }}
        </div>
        <div *ngIf="!loading && payments.length > 0" class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>{{ i18n.translate('Transaction Ref', 'የግብይት መለያ') }}</th>
                <th>{{ i18n.translate('Date', 'ቀን') }}</th>
                <th>{{ i18n.translate('Method', 'ዘዴ') }}</th>
                <th>{{ i18n.translate('Amount (ETB)', 'መጠን (ብር)') }}</th>
                <th>{{ i18n.translate('Status', 'ሁኔታ') }}</th>
                <th>{{ i18n.translate('Receipt', 'ደረሰኝ') }}</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let tx of payments">
                <td class="mono">{{ tx.transactionRef }}</td>
                <td>{{ tx.createdAt | date:'short' }}</td>
                <td><strong>{{ tx.paymentMethod }}</strong></td>
                <td><strong>{{ tx.amount | number:'1.2-2' }} {{ tx.currency || 'ETB' }}</strong></td>
                <td>
                  <span class="status-pill" [ngClass]="tx.status === 'SUCCESS' ? 'status-success' : (tx.status === 'FAILED' ? 'status-failed' : 'status-pending')">
                    {{ tx.status }}
                  </span>
                </td>
                <td>
                  <button type="button" class="btn btn-outline btn-xs" (click)="downloadReceipt(tx.transactionRef)">
                    📄 PDF
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .wallet-page { padding: 2rem 1.5rem 4rem; max-width: 1120px; }
    .page-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.5rem; flex-wrap: wrap; }
    .subtitle { color: var(--color-slate); margin-top: 0.25rem; }
    .kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 1rem; margin-bottom: 1.5rem; }
    .kpi-card { background: #fff; border: 1px solid var(--color-border); border-radius: 12px; padding: 1.1rem 1.25rem; display: flex; flex-direction: column; gap: 0.35rem; }
    .kpi-label { font-size: 0.78rem; color: var(--color-slate); font-weight: 600; text-transform: uppercase; letter-spacing: 0.03em; }
    .kpi-value { font-size: 1.35rem; color: var(--color-charcoal); }
    .kpi-sub { font-size: 0.8rem; color: var(--color-slate); }
    .text-teal { color: #0E7F8F; }
    .text-muted { color: var(--color-slate); }
    .payout-card, .section-card { padding: 1.5rem; margin-bottom: 1.5rem; }
    .card-header-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.25rem; flex-wrap: wrap; }
    .hint { color: var(--color-slate); font-size: 0.88rem; margin: 0.25rem 0 0; }
    .badge { padding: 0.3rem 0.75rem; border-radius: 20px; font-size: 0.78rem; font-weight: 700; }
    .badge-verified { background: #DCFCE7; color: #166534; }
    .badge-pending { background: #E0F2FE; color: #075985; }
    .form-row-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1rem; }
    .form-actions { margin-top: 1.25rem; display: flex; justify-content: flex-end; }
    .table-wrap { overflow-x: auto; margin-top: 1rem; }
    .data-table { width: 100%; border-collapse: collapse; font-size: 0.9rem; }
    .data-table th, .data-table td { text-align: left; padding: 0.75rem; border-bottom: 1px solid var(--color-border); }
    .data-table th { font-size: 0.78rem; color: var(--color-slate); text-transform: uppercase; }
    .mono { font-family: monospace; font-size: 0.82rem; }
    .small-muted { font-size: 0.78rem; color: var(--color-slate); }
    .status-pill { padding: 0.2rem 0.6rem; border-radius: 12px; font-size: 0.75rem; font-weight: 700; }
    .status-success { background: #DCFCE7; color: #166534; }
    .status-pending { background: #FEF3C7; color: #92400E; }
    .status-failed { background: #FEE2E2; color: #991B1B; }
    .btn-xs { padding: 0.3rem 0.65rem; font-size: 0.8rem; }
    .empty-msg { padding: 1.5rem 0; color: var(--color-slate); }
  `]
})
export class WalletComponent implements OnInit {
  loading = true;
  savingSettings = false;

  payoutMethod = 'TELEBIRR';
  payoutAccount = '';
  payoutAccountName = '';
  bankName = '';
  payoutVerified = false;

  payouts: any[] = [];
  payments: any[] = [];
  withdrawals: any[] = [];
  availableBalance = 0;
  totalWithdrawn = 0;
  withdrawAmount = 0;
  withdrawing = false;

  get totalNetEarnings(): number {
    return this.payouts.reduce((sum, p) => sum + Number(p.netAmount || 0), 0);
  }
  get totalFeesDeducted(): number {
    return this.payouts.reduce((sum, p) => sum + Number(p.feeAmount || 0), 0);
  }
  get totalPaidDeposits(): number {
    return this.payments.filter(tx => tx.status === 'SUCCESS').reduce((sum, tx) => sum + Number(tx.amount || 0), 0);
  }

  constructor(
    private apiService: ApiService,
    private authService: AuthService,
    public i18n: I18nService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    const user = this.authService.currentUser;
    if (user && !this.payoutAccountName) {
      this.payoutAccountName = user.fullName || '';
    }
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.apiService.getPayoutSettings().subscribe({
      next: (s) => {
        if (s) {
          this.payoutMethod = s.payoutMethod || 'TELEBIRR';
          this.payoutAccount = s.payoutAccount || '';
          this.payoutAccountName = s.payoutAccountName || this.payoutAccountName;
          this.bankName = s.bankName || '';
          this.payoutVerified = !!s.verified;
        }
      },
      error: () => {}
    });

    this.apiService.getMyProviderPayouts().subscribe({
      next: (data) => {
        this.payouts = data || [];
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });

    this.apiService.getMyPaymentHistory().subscribe({
      next: (data) => this.payments = data || [],
      error: () => {}
    });

    this.apiService.getWalletSummary().subscribe({
      next: (s) => {
        if (s) {
          this.availableBalance = Number(s.availableBalance || 0);
          this.totalWithdrawn = Number(s.totalWithdrawn || 0);
          if (!this.withdrawAmount && this.availableBalance >= 10) {
            this.withdrawAmount = this.availableBalance;
          }
        }
      },
      error: () => {}
    });

    this.apiService.getMyWithdrawals().subscribe({
      next: (list) => this.withdrawals = list || [],
      error: () => {}
    });
  }

  submitWithdrawal(): void {
    if (this.withdrawAmount < 10) {
      this.toastService.warning('Minimum withdrawal amount is 10.00 ETB.');
      return;
    }
    this.withdrawing = true;
    this.apiService.requestWithdrawal({ amount: this.withdrawAmount }).subscribe({
      next: (w) => {
        this.withdrawing = false;
        this.toastService.success(`Withdrawal ${w.transferRef} (${w.status}) created.`);
        this.loadData();
      },
      error: (err) => {
        this.withdrawing = false;
        this.toastService.error(err?.error?.message || 'Withdrawal request could not be processed.');
      }
    });
  }

  savePayoutSettings(): void {
    if (!this.payoutAccount.trim() || !this.payoutAccountName.trim()) {
      this.toastService.warning('Please enter both payout account/phone and holder name.');
      return;
    }
    this.savingSettings = true;
    this.apiService.updatePayoutSettings({
      payoutMethod: this.payoutMethod,
      payoutAccount: this.payoutAccount.trim(),
      payoutAccountName: this.payoutAccountName.trim(),
      bankName: this.bankName.trim()
    }).subscribe({
      next: (res) => {
        this.savingSettings = false;
        this.payoutVerified = !!res.verified;
        this.toastService.success('Your Telebirr / Bank payout destination is saved.', 'Payout Settings Updated');
      },
      error: (err) => {
        this.savingSettings = false;
        this.toastService.error(err.error?.message || 'Could not update payout settings.');
      }
    });
  }

  downloadReceipt(ref: string): void {
    if (!ref) return;
    this.apiService.downloadPaymentReceiptPdf(ref).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `EthioBridge-Receipt-${ref}.pdf`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
      },
      error: () => {
        this.toastService.error('Could not download PDF receipt right now.');
      }
    });
  }
}
