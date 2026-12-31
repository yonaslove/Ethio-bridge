import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, Router, ActivatedRoute } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';
import { ContractItem } from '../../models/models';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-contracts',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="container contracts-page">
      <div class="contracts-header">
        <div>
          <h2>{{ i18n.t('contracts.escrowTitle') }}</h2>
          <p class="subtitle">{{ i18n.translate('Legally binding service agreements secured via Telebirr, CBE Birr & national banking rails.', 'በቴሌብር፣ በሲቢኢ ብር እና በሀገር ውስጥ የባንክ አሰራር የተረጋገጠ ህጋዊ የስራ እና የክፍያ ውል።') }}</p>
        </div>
        <div class="header-actions" *ngIf="isSeekerRole()">
          <button type="button" class="btn btn-primary" (click)="openCreateContractModal()" style="display: inline-flex; align-items: center; gap: 0.4rem;">
            ➕ {{ i18n.translate('Create New Escrow Contract', 'አዲስ የዋስትና ውል ፍጠር') }}
          </button>
        </div>
      </div>

      <div *ngIf="loading" class="loading-state">{{ i18n.translate('Loading agreements...', 'ውሎችን በመጫን ላይ...') }}</div>

      <div *ngIf="!loading && contracts.length === 0" class="empty-contracts">
        <div class="empty-icon">📜</div>
        <h3>{{ i18n.translate('No Contracts Created Yet', 'እስካሁን ምንም የተፈጠረ ውል የለም') }}</h3>
        <p>{{ i18n.translate('Ready to start work with a candidate? Create a formal escrow contract or send an offer directly from Chat.', 'ከባለሙያው ጋር ስራ ለመጀመር ዝግጁ ነዎት? እዚህ አዲስ የዋስትና ውል ይፍጠሩ ወይም ከውይይቱ (Chat) ላይ በቀጥታ ውል ይላኩ።') }}</p>
        <div style="display: flex; gap: 0.75rem; justify-content: center; margin-top: 1.25rem; flex-wrap: wrap;">
          <button *ngIf="isSeekerRole()" type="button" class="btn btn-primary" (click)="openCreateContractModal()">
            ➕ {{ i18n.translate('Create Escrow Contract Now', 'አሁን አዲስ ውል ፍጠር') }}
          </button>
          <a routerLink="/messages" class="btn btn-outline">
            💬 {{ i18n.translate('Go to Messages & Send Offer', 'ወደ ውይይት ሂድና ውል ላክ') }}
          </a>
          <a routerLink="/browse" class="btn btn-outline">{{ i18n.translate('Browse Active Listings', 'ክፍት ስራዎችን ያስሱ') }}</a>
        </div>
      </div>

      <div *ngIf="!loading && contracts.length > 0" class="contracts-grid">
        <div *ngFor="let c of contracts" class="contract-card">
          <div class="card-top">
            <div class="title-group">
              <span class="status-badge" [ngClass]="'status-' + c.status.toLowerCase()">{{ c.status }}</span>
              <h3>{{ c.title }}</h3>
              <p class="parties">
                <strong>{{ i18n.translate('Seeker:', 'አሰሪ:') }}</strong> {{ c.seekerName }} &bull;
                <strong>{{ i18n.translate('Provider:', 'ባለሙያ:') }}</strong> {{ c.providerName }}
                <span *ngIf="c.providerVerified" class="verified-pill">{{ i18n.translate('✓ Verified', '✓ የተረጋገጠ') }}</span>
              </p>
              <div class="parties-chat-row" style="margin-top: 0.5rem;">
                <button
                  type="button"
                  (click)="openChatWithParty(c)"
                  class="btn btn-outline btn-sm btn-contract-msg"
                  title="Direct messaging with contract party">
                  💬 {{ isSeeker(c) ? (i18n.translate('Message Provider: ', 'ባለሙያውን ያነጋግሩ: ') + c.providerName) : (i18n.translate('Message Seeker: ', 'አሰሪውን ያነጋግሩ: ') + c.seekerName) }}
                </button>
                <button
                  *ngIf="c.status === 'COMPLETED' && c.listingId"
                  type="button"
                  (click)="openReviewModal(c)"
                  class="btn btn-outline btn-sm"
                  style="border-color: #f59e0b; color: #b45309;">
                  ⭐ {{ i18n.translate('Rate Partner', 'ግምገማ ይስጡ', 'ገምጋም ሃቡ', 'Madaallii Kenni') }}
                </button>
                <button
                  *ngIf="canDeleteContract(c)"
                  type="button"
                  (click)="deleteContract(c)"
                  class="btn btn-outline btn-sm text-danger"
                  style="border-color: rgba(239, 68, 68, 0.4); color: #ef4444;">
                  {{ i18n.translate('Delete Contract', 'ውሉን ሰርዝ') }}
                </button>
              </div>
            </div>
            <div class="amount-badge">
              <span class="currency">ETB</span>
              <span class="value">{{ c.totalAmount | number:'1.2-2' }}</span>
            </div>
          </div>

          <div *ngIf="c.terms" class="contract-terms">
            <strong>{{ i18n.translate('Scope & Terms:', 'የስራ ዝርዝር እና ውል:') }}</strong> {{ c.terms }}
          </div>

          <!-- Milestones Section -->
          <div class="milestones-container">
            <h4>{{ i18n.translate('Escrow Deliverables & Milestones', 'የውል ደረጃዎች እና የዋስትና ክፍያዎች') }}</h4>
            <div class="milestone-list">
              <div *ngFor="let m of c.milestones" class="milestone-item">
                <div class="m-info">
                  <div class="m-title-row">
                    <span class="m-title">{{ m.title }}</span>
                    <span class="m-status-badge" [ngClass]="'m-status-' + m.status.toLowerCase()">{{ m.status }}</span>
                  </div>
                  <p *ngIf="m.description" class="m-desc">{{ m.description }}</p>
                  <div class="m-meta">
                    <span>{{ i18n.translate('Due:', 'የማጠናቀቂያ ቀን:') }} {{ m.dueDate ? (m.dueDate | date:'mediumDate') : i18n.translate('On Delivery', 'ስራው ሲደርስ') }}</span>
                    <span *ngIf="m.fundedAt">{{ i18n.translate('Funded:', 'ክፍያ የተያዘለት:') }} {{ m.fundedAt | date:'shortDate' }}</span>
                    <span *ngIf="m.deliveredAt">{{ i18n.translate('Delivered:', 'ስራ የቀረበበት:') }} {{ m.deliveredAt | date:'shortDate' }}</span>
                    <span *ngIf="m.releasedAt">{{ i18n.translate('Released:', 'የተለቀቀ:') }} {{ m.releasedAt | date:'shortDate' }}</span>
                  </div>

                  <!-- Deliverable Box if delivered or has notes -->
                  <div class="m-delivery-box" *ngIf="m.deliveryNotes">
                    <div class="delivery-box-header" [class.delivery-released-header]="m.status === 'RELEASED'">
                      <span>
                        <strong *ngIf="m.status !== 'RELEASED'">📦 {{ i18n.translate('Submitted Deliverable for Review:', 'የቀረበው የስራ ውጤት:') }}</strong>
                        <strong *ngIf="m.status === 'RELEASED'" style="color: #15803D;">🎉 {{ i18n.translate('Approved Deliverables & Released Assets (Escrow Funds Released ✓):', 'የተረከቧቸው እና ክፍያ የተለቀቀባቸው የስራ ውጤቶች:') }}</strong>
                      </span>
                      <small *ngIf="m.releasedAt || m.deliveredAt">{{ (m.releasedAt || m.deliveredAt) | date:'medium' }}</small>
                    </div>
                    <ng-container *ngIf="parseDeliveryNotes(m.deliveryNotes) as deliv">
                      <p class="delivery-notes" *ngIf="deliv.notes">{{ deliv.notes }}</p>

                      <div class="deliv-link-row" *ngIf="deliv.link">
                        <a [href]="deliv.link" target="_blank" rel="noopener noreferrer" class="deliverable-url-btn">
                          🔗 {{ i18n.translate('Open Deliverable URL / Repository:', 'የስራ ማስረጃ ሊንክ:') }} <span>{{ deliv.link }}</span> ↗
                        </a>
                      </div>

                      <!-- Deliverable media items preview & download -->
                      <ng-container *ngIf="deliv.attachments && deliv.attachments.length > 0">
                        <ng-container *ngTemplateOutlet="deliverableAttachmentsList; context: { deliv: deliv, contract: c, milestone: m }"></ng-container>
                      </ng-container>
                    </ng-container>
                  </div>

                  <!-- 10% Platform Take Rate Financial Breakdown (Upwork Model) -->
                  <div class="m-fee-pill" *ngIf="m.status === 'FUNDED' || m.status === 'DELIVERED' || m.status === 'RELEASED'">
                    <span>Gross: <strong>{{ m.amount | number:'1.2-2' }} ETB</strong></span>
                    <span>•</span>
                    <span class="fee-deduction">10% Platform Fee: <strong>-{{ (m.platformFeeAmount || (m.amount * 0.10)) | number:'1.2-2' }} ETB</strong></span>
                    <span>•</span>
                    <span class="fee-net">Net to Provider: <strong>{{ (m.netPayoutAmount || (m.amount * 0.90)) | number:'1.2-2' }} ETB</strong></span>
                  </div>
                </div>

                <div class="m-action-col">
                  <span class="m-amount">{{ m.amount | number:'1.2-2' }} ETB</span>

                  <!-- State: PENDING -->
                  <ng-container *ngIf="m.status === 'PENDING'">
                    <div *ngIf="isSeeker(c)" class="escrow-pay-buttons">
                      <button (click)="payMilestoneDirectWithChapa(m, c)"
                              class="btn btn-chapa-direct btn-sm"
                              [disabled]="chapaCheckoutLoading">
                        💳 {{ i18n.translate('Pay with Chapa', 'በቻፓ ይክፈሉ') }}
                      </button>
                      <button (click)="openFundModal(m, c)"
                              class="btn btn-outline btn-sm">
                        {{ i18n.translate('Other Rails (Telebirr/CBE)', 'ሌሎች አማራጮች') }}
                      </button>
                    </div>
                    <span *ngIf="isProvider(c)" class="badge-unfunded">
                      {{ i18n.translate('🔒 Deposit Pending', '🔒 ክፍያ በመጠበቅ ላይ') }}
                    </span>
                  </ng-container>

                  <!-- State: FUNDED -->
                  <ng-container *ngIf="m.status === 'FUNDED'">
                    <div style="display: flex; gap: 0.5rem; align-items: center; flex-wrap: wrap;">
                      <button *ngIf="isProvider(c)"
                              (click)="openDeliverModal(m, c)"
                              class="btn btn-primary btn-sm">
                        {{ i18n.translate('Submit Work / Deliver 📤', 'ስራውን አስረክብ 📤') }}
                      </button>
                      <span *ngIf="isSeeker(c)" class="badge-in-progress" style="background: #E0F2FE; color: #0369A1; font-weight: 700; padding: 0.35rem 0.65rem; border-radius: 6px;">
                        {{ i18n.translate('🔒 Escrow Funded & Locked', '🔒 ክፍያ በታማኝነት ተይዟል') }}
                      </span>
                      <button *ngIf="isSeeker(c)"
                              (click)="releaseMilestone(m, c)"
                              class="btn btn-primary btn-sm"
                              style="background: #10B981; border-color: #10B981; color: white; font-weight: 700;">
                        💰 {{ i18n.translate('Approve & Release Funds', 'ስራውን አጽድቅና ክፍያ ልቀቅ') }}
                      </button>
                    </div>
                  </ng-container>

                  <!-- State: DELIVERED -->
                  <ng-container *ngIf="m.status === 'DELIVERED'">
                    <div *ngIf="isSeeker(c)" class="delivery-action-btns">
                      <button (click)="openInspectReleaseModal(m, c)"
                              class="btn btn-success btn-sm">
                        {{ i18n.translate('Inspect & Release ✓', 'መርምረህ ክፍያውን ልቀቅ ✓') }}
                      </button>
                      <button (click)="openRevisionModal(m, c)"
                              class="btn btn-outline btn-sm">
                        {{ i18n.translate('Revision ↺', 'ማሻሻያ ↺') }}
                      </button>
                    </div>
                    <span *ngIf="isProvider(c)" class="badge-under-review">
                      {{ i18n.translate('📤 Under Seeker Review', '📤 በመገምገም ላይ') }}
                    </span>
                  </ng-container>

                  <!-- State: RELEASED -->
                  <ng-container *ngIf="m.status === 'RELEASED'">
                    <div style="display: flex; flex-direction: column; gap: 0.35rem; align-items: flex-end;">
                      <span class="badge-released">
                        {{ i18n.translate('✓ Released', '✓ ተለቋል') }}
                      </span>
                      <button *ngIf="m.deliveryNotes"
                              (click)="openViewDeliverablesModal(m, c)"
                              class="btn btn-outline-cyan btn-xs"
                              style="display: inline-flex; align-items: center; gap: 0.25rem;">
                        📥 {{ i18n.translate('Download Files', 'ፋይሎችን አውርድ') }}
                      </button>
                    </div>
                  </ng-container>

                  <!-- Both: Dispute -->
                  <button *ngIf="m.status === 'FUNDED' || m.status === 'DELIVERED'"
                          (click)="openDisputeModal(c)"
                          class="btn-dispute-link">
                    {{ i18n.translate('Dispute', 'ቅሬታ ያቅርቡ') }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Telebirr / CBE Birr Funding Modal -->
      <div *ngIf="fundingModalMilestone" class="modal-backdrop">
        <div class="modal-window">
          <div class="modal-header">
            <h3>Fund Escrow Milestone</h3>
            <button (click)="fundingModalMilestone = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <div class="payment-summary">
              <div class="summary-line">
                <span>Milestone:</span>
                <strong>{{ fundingModalMilestone.title }}</strong>
              </div>
              <div class="summary-line">
                <span>Total Escrow Amount:</span>
                <strong class="highlight-amount">{{ fundingModalMilestone.amount | number:'1.2-2' }} ETB</strong>
              </div>
            </div>

            <label class="form-label" style="display: flex; justify-content: space-between; align-items: center;">
              <span>Select Payment Method (Chapa Gateway)</span>
              <span class="badge" style="background: #E8F5E9; color: #166534; font-size: 0.72rem; font-weight: 700;">🧪 TEST MODE ACTIVE</span>
            </label>
            <div class="rail-options" style="max-height: 280px; overflow-y: auto; padding-right: 0.25rem;">
              <label *ngFor="let m of availablePaymentRails" class="rail-card" [class.selected]="selectedRail === m.id" style="margin-bottom: 0.4rem;">
                <input type="radio" [(ngModel)]="selectedRail" name="rail" [value]="m.id" />
                <div class="rail-icon" [ngClass]="getRailIconClass(m.id)">{{ getRailIconText(m.id) }}</div>
                <div class="rail-text" style="flex: 1;">
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <strong>{{ m.name }}</strong>
                    <span class="badge" style="font-size: 0.65rem; background: #F1F5F9; color: #475569;">{{ m.type }}</span>
                  </div>
                  <small>{{ m.description }}</small>
                </div>
              </label>
            </div>

            <div *ngIf="selectedRail === 'CHAPA'" class="chapa-test-banner" style="margin-top: 1rem; background: #E8F5E9; border: 1px dashed #2E7D32; padding: 0.75rem; border-radius: 6px; font-size: 0.85rem; color: #1B5E20;">
              <div style="margin-bottom: 0.4rem;">
                💳 <strong>Chapa Sandbox Test Mode:</strong> Active test secret key configured. Supports Visa / Mastercard, Awash, Dashen, and Telebirr.
              </div>
              <button type="button" (click)="testChapaHostedCheckout()" class="btn btn-outline btn-sm" [disabled]="chapaCheckoutLoading" style="font-size: 0.75rem; background: #fff;">
                {{ chapaCheckoutLoading ? 'Connecting to Chapa Gateway...' : '↗ Test Hosted Chapa Payment Page (New Window)' }}
              </button>
              <div *ngIf="chapaHostedUrl" style="margin-top: 0.35rem; font-size: 0.75rem; word-break: break-all;">
                Hosted URL: <a [href]="chapaHostedUrl" target="_blank" style="color: #0072BC; font-weight: 600;">{{ chapaHostedUrl }}</a>
              </div>
            </div>

            <div class="escrow-notice">
              🛡️ <strong>EthioBridge Guarantee:</strong> Funds remain securely locked in platform escrow until you inspect and approve the completed deliverable.
            </div>
          </div>

          <div class="modal-footer">
            <button (click)="fundingModalMilestone = null" class="btn btn-outline" [disabled]="processingPayment">Cancel</button>
            <button (click)="confirmFunding()" class="btn btn-primary" [disabled]="processingPayment">
              {{ processingPayment ? 'Connecting Payment Rail...' : 'Authorize ' + fundingModalMilestone.amount + ' ETB' }}
            </button>
          </div>
        </div>
      </div>

      <!-- Provider Submit Deliverables Modal -->
      <div *ngIf="deliverModalMilestone" class="modal-backdrop">
        <div class="modal-window deliver-modal-window">
          <div class="modal-header">
            <h3>{{ i18n.translate('Submit Milestone Deliverable', 'የስራውን ውጤት ያስረክቡ') }}</h3>
            <button (click)="deliverModalMilestone = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <div class="payment-summary">
              <div class="summary-line">
                <span>{{ i18n.translate('Milestone:', 'ደረጃ:') }}</span>
                <strong>{{ deliverModalMilestone.title }}</strong>
              </div>
              <div class="summary-line">
                <span>{{ i18n.translate('Escrow Funds Locked:', 'በዋስትና የተያዘ በጀት:') }}</span>
                <strong class="highlight-amount">{{ deliverModalMilestone.amount | number:'1.2-2' }} ETB</strong>
              </div>
              <div class="summary-line">
                <span>{{ i18n.translate('Net Payout to You (after 10% platform fee):', 'የእርስዎ የተጣራ ክፍያ (10% የሲስተም ክፍያ ተቀንሶ):') }}</span>
                <strong style="color: #0E7F8F;">{{ (deliverModalMilestone.amount * 0.90) | number:'1.2-2' }} ETB</strong>
              </div>
            </div>

            <div class="form-group" style="margin-top: 1rem;">
              <label class="form-label">{{ i18n.translate('Completion Summary / Work Notes *', 'የተከናወነው ስራ ማጠቃለያ *') }}</label>
              <textarea [(ngModel)]="deliveryNotes" rows="3" class="form-control"
                        [placeholder]="i18n.translate('Describe what was built, features completed, and instructions for the seeker to review...', 'የተጠናቀቀውን ስራ ዝርዝር እና አሰሪው የሚመለከትበትን ሁኔታ ያብራሩ...')"></textarea>
            </div>

            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Deliverable Link / Attachment URL (Optional)', 'የስራው ማስረጃ ሊንክ (አማራጭ)') }}</label>
              <input type="text" [(ngModel)]="deliveryLink" class="form-control"
                     [placeholder]="i18n.translate('e.g. https://github.com/... or Figma / Google Drive link', 'ለምሳሌ https://github.com/... ወይም የፊግማ ሊንክ')" />
            </div>

            <!-- Deliverable Files Upload Dropzone (Supports Images, Videos, Voice, PDF/Docs, EXE, ZIP) -->
            <div class="form-group deliverable-upload-section">
              <label class="form-label deliverable-section-label">
                <span>📎 <strong>{{ i18n.translate('Attach Deliverables & Proof of Work', 'የስራ ማስረጃ ፋይሎችን ያያይዙ') }}</strong></span>
                <span class="file-limit-pill">{{ i18n.translate('Up to 100 MB per file', 'እስከ 100 ሜባ በፋይል') }}</span>
              </label>

              <!-- Upload Drag/Drop Box & Action Bar -->
              <div class="deliverable-dropzone">
                <input #fileInput type="file" multiple (change)="onDeliverableFilesSelected($event)"
                       accept=".png,.jpg,.jpeg,.webp,.gif,.svg,.mp4,.webm,.mov,.mkv,.avi,.mp3,.wav,.ogg,.m4a,.pdf,.docx,.doc,.txt,.csv,.xlsx,.exe,.zip,.rar,.7z,.tar,.gz,.apk,.jar,.bin"
                       style="display: none;" />

                <div class="dropzone-buttons">
                  <button type="button" class="btn btn-outline-cyan btn-sm" (click)="fileInput.click()" [disabled]="uploadingDeliverables || isRecordingVoice">
                    📁 {{ i18n.translate('Browse Files (Image, Video, PDF, EXE, ZIP)', 'ፋይል ምረጥ (ምስል፣ ቪዲዮ፣ ፒዲኤፍ፣ EXE...)') }}
                  </button>

                  <button *ngIf="!isRecordingVoice" type="button" class="btn btn-outline-amber btn-sm" (click)="startVoiceRecording()" [disabled]="uploadingDeliverables">
                    🎙️ {{ i18n.translate('Record Voice Note', 'የድምፅ መልእክት ቅረፅ') }}
                  </button>

                  <!-- Direct Audio / Voice file upload fallback -->
                  <input #audioFileInput type="file" (change)="onAudioFileSelected($event)"
                         accept="audio/*,.mp3,.wav,.ogg,.m4a,.webm,.aac,.flac"
                         style="display: none;" />
                  <button *ngIf="!isRecordingVoice" type="button" class="btn btn-outline-purple btn-sm" (click)="audioFileInput.click()" [disabled]="uploadingDeliverables">
                    🎵 {{ i18n.translate('Upload Voice / Audio File', 'የተቀረፀ ድምፅ ስቀል') }}
                  </button>

                  <!-- Live Recording UI -->
                  <div *ngIf="isRecordingVoice" class="recording-live-bar">
                    <span class="recording-pulse-dot"></span>
                    <span class="recording-timer">● REC {{ formatRecordingTime(recordingSeconds) }}</span>
                    <button type="button" class="btn btn-success btn-xs" (click)="stopVoiceRecording()">
                      ✓ {{ i18n.translate('Attach', 'ያያይዙ') }}
                    </button>
                    <button type="button" class="btn btn-outline-danger btn-xs" (click)="cancelVoiceRecording()">
                      ✕ {{ i18n.translate('Discard', 'ይቅር') }}
                    </button>
                  </div>
                </div>

                <!-- Microphone Permission Error & Guide Banner -->
                <div *ngIf="micPermissionError" class="mic-permission-help">
                  <div class="mic-help-header">
                    <span>⚠️ <strong>{{ i18n.translate('Microphone Access Notice', 'የማይክሮፎን ፈቃድ ማስታወቂያ') }}</strong></span>
                    <button type="button" class="btn-close-sm" (click)="micPermissionError = ''">&times;</button>
                  </div>
                  <p class="mic-help-body">{{ micPermissionError }}</p>
                  <div class="mic-help-steps">
                    <span>1. {{ i18n.translate('To record live: Click the 🎚️ Settings / Lock icon in your browser URL bar (left of ethiobridge.onrender.com) and set Microphone to "Allow".', 'በቀጥታ ለመቅረፅ፡ በብሮውዘሩ URL አሞሌ በስተግራ ያለውን የቅንብሮች ምልክት ተጭነው ማይክሮፎንን "Allow" ያድርጉ።') }}</span>
                    <span>2. {{ i18n.translate('Or click "🎵 Upload Voice / Audio File" above to directly attach a recorded voice file (.m4a, .mp3, .wav).', 'ወይም ከላይ ያለውን "🎵 የተቀረፀ ድምፅ ስቀል" ቁልፍ በመጫን ማንኛውንም የድምፅ ፋይል (.m4a, .mp3, .wav) በቀጥታ ያያይዙ።') }}</span>
                  </div>
                </div>

                <div class="dropzone-hint">
                  {{ i18n.translate('Supported: 🖼️ Images (PNG, JPG, SVG) • 🎥 Videos (MP4, WebM) • 🎙️ Voice Notes • 📄 Documents (PDF, DOCX) • ⚙️ Executables & Code (.exe, .zip, .apk)', 'የሚደገፉ: 🖼️ ምስሎች • 🎥 ቪዲዮዎች • 🎙️ የድምፅ ማብራሪያ • 📄 ፒዲኤፍ/ሰነዶች • ⚙️ የኮምፒውተር ፕሮግራሞች (.exe, .zip)') }}
                </div>
              </div>

              <!-- Uploading progress spinner -->
              <div *ngIf="uploadingDeliverables" class="deliverable-upload-spinner">
                <span class="spinner-dot"></span>
                <span>{{ uploadProgressText || i18n.translate('Uploading deliverable file...', 'ፋይሉ በመጫን ላይ ነው...') }}</span>
              </div>

              <!-- List of attached deliverables -->
              <div *ngIf="deliverableAttachments.length > 0" class="deliverable-attachments-list">
                <div *ngFor="let att of deliverableAttachments; let i = index" class="deliverable-att-item">
                  <div class="att-info">
                    <span class="att-icon">{{ getFileIcon(att.category, att.name) }}</span>
                    <span class="att-name" [title]="att.name">{{ att.name }}</span>
                    <span class="att-badge" [ngClass]="'badge-' + att.category.toLowerCase()">{{ att.category }}</span>
                    <span class="att-size" *ngIf="att.size">{{ formatBytes(att.size) }}</span>
                  </div>
                  <button type="button" class="btn-remove-att" (click)="removeDeliverableAttachment(i)" title="Remove file">&times;</button>
                </div>
              </div>
            </div>

            <div class="escrow-notice">
              🛡️ <strong>{{ i18n.translate('Upwork Escrow Protection:', 'የስራ ዋስትና ከለላ:') }}</strong>
              {{ i18n.translate('The seeker must inspect and approve this delivery to release the escrow payout of ' + ((deliverModalMilestone.amount * 0.90) | number:'1.2-2') + ' ETB.', 'አሰሪው ስራዎን መርምሮ ሲያፀድቅ የተጣራ ክፍያ ' + ((deliverModalMilestone.amount * 0.90) | number:'1.2-2') + ' ብር ወዲያውኑ ይለቀቃል።') }}
            </div>
          </div>
          <div class="modal-footer">
            <button (click)="deliverModalMilestone = null" class="btn btn-outline" [disabled]="submittingDelivery">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
            <button (click)="confirmDelivery()" class="btn btn-primary" [disabled]="submittingDelivery || uploadingDeliverables || (!deliveryNotes.trim() && deliverableAttachments.length === 0)">
              {{ submittingDelivery ? i18n.translate('Submitting...', 'በማስረከብ ላይ...') : i18n.translate('Submit Work for Inspection 📤', 'ስራውን አስረክብ 📤') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Seeker Inspect & Release Modal / Completed Deliverables Download Modal -->
      <div *ngIf="inspectReleaseMilestone" class="modal-backdrop">
        <div class="modal-window deliver-modal-window">
          <div class="modal-header">
            <h3 *ngIf="inspectReleaseMilestone.status !== 'RELEASED'">{{ i18n.translate('Inspect Deliverables & Release Payout', 'የቀረበውን ስራ መርምረው ክፍያ ይልቀቁ') }}</h3>
            <h3 *ngIf="inspectReleaseMilestone.status === 'RELEASED'">🎉 {{ i18n.translate('Completed Deliverables & Downloads (Escrow Released ✓)', 'የተጠናቀቁ የስራ ውጤቶች እና ማውረጃዎች (ክፍያ ተለቋል ✓)') }}</h3>
            <button (click)="inspectReleaseMilestone = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <div class="delivery-review-card" *ngIf="parseDeliveryNotes(inspectReleaseMilestone.deliveryNotes) as deliv">
              <div class="review-title">
                <span *ngIf="inspectReleaseMilestone.status !== 'RELEASED'">📦 {{ i18n.translate('Provider Deliverable Submission', 'የቀረበው የስራ ውጤት') }}</span>
                <span *ngIf="inspectReleaseMilestone.status === 'RELEASED'" style="color: #15803D;">🎉 {{ i18n.translate('Approved Deliverables (Permanent Access)', 'የፀደቁ የስራ ማስረጃዎች') }}</span>
              </div>

              <!-- Escrow inspection protection banner before release -->
              <div *ngIf="!canDownloadDeliverables(inspectReleaseContract, inspectReleaseMilestone)" class="inspection-lock-banner">
                <div class="lock-banner-icon">🛡️</div>
                <div class="lock-banner-content">
                  <strong>{{ i18n.translate('Inspection & Review Mode (Escrow Protected)', 'የስራ መመርመሪያ እና የግምገማ ሁኔታ (በዋስትና የተጠበቀ)') }}</strong>
                  <p>{{ i18n.translate('You can review the submitted work summary, inspect demo videos, preview images, and listen to voice notes. Direct file downloads (.exe, .zip, source code, archives) are locked until you verify the work and click "Approve & Release Funds ✓".', 'የቀረበውን ስራ ማጠቃለያ፣ ማሳያ ቪዲዮዎችን፣ ምስሎችን እና የድምፅ ማብራሪያዎችን መመልከት ይችላሉ። ፕሮግራሞች (.exe)፣ የተጨመቁ ፋይሎች (.zip) እና ኦርጅናል ሰነዶች የሚወርዱት ስራውን አይተው "አፅድቀህ ክፍያውን ልቀቅ ✓" ሲጫኑ ብቻ ነው።') }}</p>
                </div>
              </div>
              
              <!-- Work Notes Summary -->
              <div class="review-notes" *ngIf="deliv.notes">{{ deliv.notes }}</div>

              <!-- External URL Link -->
              <div class="deliv-link-row" *ngIf="deliv.link">
                <a [href]="deliv.link" target="_blank" rel="noopener noreferrer" class="deliverable-url-btn">
                  🔗 {{ i18n.translate('Open Deliverable URL / Repository:', 'የስራ ማስረጃ ሊንክ:') }} <span>{{ deliv.link }}</span> ↗
                </a>
              </div>

              <!-- Deliverable media items preview & download -->
              <ng-container *ngIf="deliv.attachments && deliv.attachments.length > 0">
                <ng-container *ngTemplateOutlet="deliverableAttachmentsList; context: { deliv: deliv, contract: inspectReleaseContract, milestone: inspectReleaseMilestone }"></ng-container>
              </ng-container>

              <div class="review-meta" *ngIf="inspectReleaseMilestone.deliveredAt">
                {{ i18n.translate('Delivered on:', 'የቀረበበት ቀን:') }} {{ inspectReleaseMilestone.deliveredAt | date:'medium' }}
              </div>
            </div>

            <div class="payment-summary" style="margin-top: 1.25rem;">
              <div class="summary-line">
                <span>{{ i18n.translate('Milestone:', 'ደረጃ:') }}</span>
                <strong>{{ inspectReleaseMilestone.title }}</strong>
              </div>
              <div class="summary-line">
                <span>{{ i18n.translate('Total Escrow Deposited:', 'የተያዘው ጠቅላላ ዋስትና:') }}</span>
                <strong class="highlight-amount">{{ inspectReleaseMilestone.amount | number:'1.2-2' }} ETB</strong>
              </div>
              <div class="summary-line">
                <span>{{ i18n.translate('10% EthioBridge Service Fee:', '10% የኢትዮብሪጅ አገልግሎት ክፍያ:') }}</span>
                <strong class="fee-deduction">-{{ (inspectReleaseMilestone.amount * 0.10) | number:'1.2-2' }} ETB</strong>
              </div>
              <div class="summary-line">
                <span>{{ i18n.translate('Net Transferred to Provider:', 'ለባለሙያው የሚተላለፍ የተጣራ ክፍያ:') }}</span>
                <strong class="fee-net">{{ (inspectReleaseMilestone.amount * 0.90) | number:'1.2-2' }} ETB</strong>
              </div>
            </div>

            <div class="escrow-notice" style="margin-top: 1rem;" *ngIf="inspectReleaseMilestone.status !== 'RELEASED'">
              ⚖️ <strong>{{ i18n.translate('Professional Upwork-Style Escrow Settlement:', 'ህጋዊ የዋስትና ክፍያ ማጠናቀቂያ:') }}</strong>
              {{ i18n.translate('Releasing funds marks this deliverable as successfully fulfilled and automatically transfers payout to provider account via the Chapa / Telebirr rail.', 'ክፍያ ሲለቁ ስራው በአግባቡ መጠናቀቁ ተረጋግጦ የተጣራው ገንዘብ በቻፓ ወይም በቴሌብር ወደ ባለሙያው ሂሳብ ይተላለፋል።') }}
            </div>
            <div class="escrow-notice" style="margin-top: 1rem; background: #F0FDF4; color: #166534; border: 1px solid #BBF7D0;" *ngIf="inspectReleaseMilestone.status === 'RELEASED'">
              ✓ <strong>{{ i18n.translate('Escrow Funds Settled:', 'የዋስትና ክፍያው ተጠናቋል:') }}</strong>
              {{ i18n.translate('The funds for this milestone have been successfully released to the provider. You maintain permanent lifetime access to inspect and download all deliverables above.', 'ለዚህ ደረጃ የተያዘው ገንዘብ ለባለሙያው በተሳካ ሁኔታ ተላልፏል። ከላይ የቀረቡትን ሁሉንም የስራ ፋይሎች በማንኛውም ጊዜ ማውረድ እና መጠቀም ይችላሉ።') }}
            </div>
          </div>
          <div class="modal-footer" *ngIf="inspectReleaseMilestone.status === 'RELEASED'">
            <button (click)="inspectReleaseMilestone = null" class="btn btn-primary">
              {{ i18n.translate('Close', 'ዝጋ') }}
            </button>
          </div>
          <div class="modal-footer" *ngIf="inspectReleaseMilestone.status !== 'RELEASED'">
            <button (click)="openRevisionModal(inspectReleaseMilestone, inspectReleaseContract)" class="btn btn-outline" [disabled]="releasingPayout">
              {{ i18n.translate('Request Revisions ↺', 'ማሻሻያ ይጠይቁ ↺') }}
            </button>
            <button (click)="confirmRelease()" class="btn btn-success" [disabled]="releasingPayout">
              {{ releasingPayout ? i18n.translate('Releasing Escrow...', 'ክፍያ በመልቀቅ ላይ...') : i18n.translate('Approve & Release Funds ✓', 'አፅድቀህ ክፍያውን ልቀቅ ✓') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Seeker Request Revision Modal -->
      <div *ngIf="revisionModalMilestone" class="modal-backdrop">
        <div class="modal-window">
          <div class="modal-header">
            <h3>{{ i18n.translate('Request Deliverable Revisions', 'የስራ ማሻሻያ ይጠይቁ') }}</h3>
            <button (click)="revisionModalMilestone = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <p>{{ i18n.translate('Specify what parts of the deliverable need adjustment before escrow funds are released.', 'ክፍያው ከመለቀቁ በፊት በስራው ላይ ምን መስተካከል እንዳለበት በዝርዝር ያብራሩ።') }}</p>
            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Revision Instructions *', 'የማሻሻያ መመሪያዎች *') }}</label>
              <textarea [(ngModel)]="revisionReason" rows="4" class="form-control"
                        [placeholder]="i18n.translate('Describe changes required...', 'የሚፈለጉትን ለውጦች ይግለጹ...')"></textarea>
            </div>
            <div class="escrow-notice">
              🛡️ {{ i18n.translate('Escrow funds will remain safely locked. The provider will be notified to revise and re-submit the deliverable.', 'የዋስትና ገንዘቡ እንደተጠበቀ ይቆያል። ባለሙያው ማሻሻያ አድርጎ በድጋሚ እንዲያስረክብ ማሳሰቢያ ይደርሰዋል።') }}
            </div>
          </div>
          <div class="modal-footer">
            <button (click)="revisionModalMilestone = null" class="btn btn-outline" [disabled]="submittingRevision">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
            <button (click)="confirmRevision()" class="btn btn-danger" [disabled]="submittingRevision || !revisionReason.trim()">
              {{ submittingRevision ? i18n.translate('Sending...', 'በመላክ ላይ...') : i18n.translate('Send Revision Request', 'የማሻሻያ ጥያቄ ላክ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Dispute Modal -->
      <div *ngIf="disputeModalContract" class="modal-backdrop">
        <div class="modal-window">
          <div class="modal-header">
            <h3>Open Mediation Dispute</h3>
            <button (click)="disputeModalContract = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <p>If deliverables do not match agreed specifications, our compliance arbitration team will review milestones, message logs, and submit a binding settlement.</p>
            <div class="form-group">
              <label class="form-label">Dispute Reason</label>
              <select [(ngModel)]="disputeReason" class="form-control">
                <option value="Incomplete Deliverable">Incomplete Deliverable</option>
                <option value="Quality Divergence">Quality Divergence from Scope</option>
                <option value="Missed Deadline">Unresponsive / Missed Deadline</option>
                <option value="Other">Other Conflict</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Detailed Explanation</label>
              <textarea [(ngModel)]="disputeDetails" rows="4" class="form-control" placeholder="Provide concrete evidence or milestone deficiencies..."></textarea>
            </div>
            <div class="form-group">
              <label class="form-label">Supporting Evidence File (PDF, DOCX, JPG, PNG)</label>
              <div style="display: flex; gap: 0.5rem; align-items: center;">
                <input type="file" (change)="onDisputeEvidenceFileSelected($event)" accept=".pdf,.docx,.jpg,.jpeg,.png" class="form-control" [disabled]="uploadingEvidence" />
                <span *ngIf="uploadingEvidence" style="font-size: 0.8rem; color: #2563EB;">Uploading...</span>
              </div>
              <small *ngIf="uploadedEvidenceFilename" style="color: #059669; font-weight: 600;">✓ Attached: {{ uploadedEvidenceFilename }}</small>
            </div>
            <div class="form-group">
              <label class="form-label">Evidence URL / Reference Document</label>
              <input type="text" [(ngModel)]="disputeEvidenceUrl" class="form-control" placeholder="Direct link or uploaded file URL" />
            </div>
          </div>
          <div class="modal-footer">
            <button (click)="disputeModalContract = null" class="btn btn-outline">Cancel</button>
            <button (click)="submitDispute()" class="btn btn-danger" [disabled]="!disputeDetails.trim()">
              Submit Dispute
            </button>
          </div>
        </div>
      </div>

      <!-- Create New Direct Contract Modal -->
      <div *ngIf="showCreateContractModal" class="modal-backdrop">
        <div class="modal-window" style="max-width: 540px;">
          <div class="modal-header">
            <h3>📜 {{ i18n.translate('Create Escrow Contract Agreement', 'የእስክሮው ስራ ውል ይፍጠሩ') }}</h3>
            <button (click)="showCreateContractModal = false" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <p class="modal-sub" style="font-size: 0.85rem; color: var(--color-slate); margin-bottom: 1rem;">
              {{ i18n.translate('Create a legally binding milestone contract for agreed work. Funds will be deposited securely into Escrow before work begins.', 'የተስማሙበትን ስራ ህጋዊ ውል ያዘጋጁ። ስራው ከመጀመሩ በፊት ገንዘቡ በዋስትና (Escrow) ይያዛል።') }}
            </p>

            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">
                {{ i18n.translate('Select Talent / Professional', 'ባለሙያውን ይምረጡ') }} *
              </label>
              <select [(ngModel)]="newContractForm.providerUserId" class="form-control" required>
                <option value="" disabled>{{ i18n.translate('Choose professional...', 'ባለሙያ ይምረጡ...') }}</option>
                <option *ngFor="let p of candidateOptions" [value]="p.userId">
                  {{ p.name }} {{ p.verified ? '✓ (Verified)' : '' }} - {{ p.role || 'Provider' }}
                </option>
              </select>
              <small *ngIf="candidateOptions.length === 0" style="color: var(--color-slate); font-size: 0.75rem;">
                {{ i18n.translate('No chat candidates found. Start a conversation in Messages first or browse talent.', 'እስካሁን ያወያዩት ባለሙያ የለም። መጀመሪያ በመልዕክት ውይይት ይጀምሩ።') }}
              </small>
            </div>

            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">
                {{ i18n.translate('Contract / Job Title', 'የስራው ርዕስ') }} *
              </label>
              <input type="text" [(ngModel)]="newContractForm.title" class="form-control" placeholder="e.g. AI Agent System Development" required />
            </div>

            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">
                {{ i18n.translate('Total Project Budget (ETB)', 'አጠቃላይ ክፍያ (በብር)') }} *
              </label>
              <input type="number" [(ngModel)]="newContractForm.totalAmount" class="form-control" placeholder="e.g. 15000" min="100" required />
            </div>

            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">
                {{ i18n.translate('Initial Milestone Title', 'የመጀመሪያው ምዕራፍ ርዕስ') }}
              </label>
              <input type="text" [(ngModel)]="newContractForm.milestoneTitle" class="form-control" placeholder="e.g. Milestone 1: Core Architecture & Setup" />
            </div>

            <div class="form-group" style="margin-bottom: 0.85rem;">
              <label class="form-label" style="font-weight: 700; font-size: 0.85rem;">
                {{ i18n.translate('Terms of Engagement & Deliverables', 'የስራው ዝርዝር እና መመሪያ') }}
              </label>
              <textarea [(ngModel)]="newContractForm.terms" class="form-control" rows="3" placeholder="Describe agreed deliverables, deadlines, and milestone scope..."></textarea>
            </div>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-outline" (click)="showCreateContractModal = false">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>
            <button type="button" class="btn btn-primary" (click)="submitCreateContract()" [disabled]="creatingContract || !newContractForm.providerUserId || !newContractForm.title.trim() || !newContractForm.totalAmount">
              {{ creatingContract ? i18n.translate('Creating Contract...', 'ውሉን በመፍጠር ላይ...') : i18n.translate('Create & Draft Contract 📜', 'ውል ፍጠርና አዘጋጅ 📜') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Fullscreen Image Preview Lightbox Modal -->
      <div *ngIf="previewImageUrl" class="modal-backdrop" (click)="closeImagePreview()">
        <div class="image-lightbox-window" (click)="$event.stopPropagation()">
          <button (click)="closeImagePreview()" class="btn-close-lightbox">&times;</button>
          <img *ngIf="!previewImageAttachment?._unavailable" [src]="previewImageUrl" alt="Deliverable Preview" class="lightbox-img" (error)="onPreviewImageError()" (contextmenu)="!previewImageCanDownload ? $event.preventDefault() : null" />
          <div *ngIf="previewImageAttachment?._unavailable" class="lightbox-unavailable-msg">
            <span style="font-size: 2rem;">🖼️</span>
            <strong>{{ i18n.translate('Image could not be loaded from server', 'ምስሉን ከሰርቨር ማምጣት አልተቻለም') }}</strong>
            <small>{{ i18n.translate('This file was uploaded before persistent storage was enabled and was cleared during a server restart. Please ask the provider to re-upload it.', 'ይህ ፋይል ከሰርቨር ዳግም ማስጀመር በፊት የተሰቀለ ስለሆነ ጠፍቷል። እባክዎ ባለሙያው እንደገና እንዲጭነው ይጠይቁ።') }}</small>
          </div>
          <div class="lightbox-toolbar">
            <a *ngIf="previewImageCanDownload && !previewImageAttachment?._unavailable" [href]="previewImageUrl" target="_blank" class="btn btn-outline-cyan btn-sm">↗ {{ i18n.translate('Open Full Resolution in New Tab', 'በአዲስ ታብ ሙሉ ምስሉን ክፈት') }}</a>
            <span *ngIf="!previewImageCanDownload" class="escrow-review-pill">
              🔒 {{ i18n.translate('Preview Only — Approve & Release ✓ to download full file', 'ለእይታ ብቻ — ለማውረድ ክፍያውን ይልቀቁ ✓') }}
            </span>
          </div>
        </div>
      </div>

      <!-- Shared Deliverable Attachments List Template -->
      <ng-template #deliverableAttachmentsList let-deliv="deliv" let-contract="contract" let-milestone="milestone">
        <div class="deliv-media-list">
          <div class="deliv-assets-bar">
            <span class="assets-count">📎 <strong>{{ deliv.attachments.length }} {{ i18n.translate('Deliverable file(s) available:', 'የስራ ማስረጃ ፋይሎች:') }}</strong></span>
            <button *ngIf="canDownloadDeliverables(contract, milestone)" type="button" class="btn btn-xs btn-download-all" (click)="downloadAllDeliverables(deliv.attachments)">
              📥 {{ i18n.translate('Download All Files (' + deliv.attachments.length + ')', 'ሁሉንም ፋይሎች አውርድ (' + deliv.attachments.length + ')') }}
            </button>
            <span *ngIf="!canDownloadDeliverables(contract, milestone)" class="escrow-review-pill">
              🛡️ {{ i18n.translate('Review Mode: View all files now • Downloads unlock after Inspect & Release ✓', 'የግምገማ ሁኔታ፡ ሁሉንም ፋይሎች ማየት ይችላሉ • ማውረድ ከክፍያ መልቀቅ በኋላ ይከፈታል') }}
            </span>
          </div>

          <ng-container *ngFor="let att of deliv.attachments">
            <!-- Image -->
            <div *ngIf="att.category === 'IMAGE'" class="deliv-img-thumb-container">
              <div class="deliv-img-thumb" (click)="openImagePreview(att, canDownloadDeliverables(contract, milestone))" (contextmenu)="!canDownloadDeliverables(contract, milestone) ? $event.preventDefault() : null">
                <img *ngIf="!att._unavailable" [src]="getDeliverableFileUrl(att)" [alt]="att.name" loading="lazy" (error)="onDeliverableMediaError(att)" />
                <div *ngIf="att._unavailable" class="deliv-img-missing">
                  ⚠️ {{ i18n.translate('Image unavailable (ask provider to re-upload)', 'ምስሉ አይገኝም — ባለሙያው እንደገና እንዲጭነው ይጠይቁ') }}
                </div>
                <span class="deliv-chip-name">🖼️ {{ att.name }}</span>
              </div>
              <div class="deliv-inline-actions">
                <button type="button" (click)="openImagePreview(att, canDownloadDeliverables(contract, milestone))" class="btn btn-xs btn-view-doc">
                  👁️ {{ i18n.translate('View Image', 'ምስሉን እይ') }}
                </button>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-xs btn-outline-cyan">
                  📥 {{ i18n.translate('Download Image', 'ምስል አውርድ') }}
                </a>
                <span *ngIf="!canDownloadDeliverables(contract, milestone)" class="badge-review-only">
                  🔒 {{ i18n.translate('View Only Until Release', 'እስኪለቀቅ ድረስ ለእይታ ብቻ') }}
                </span>
              </div>
            </div>

            <!-- Video -->
            <div *ngIf="att.category === 'VIDEO' && !(att.name || '').toLowerCase().startsWith('voice-note')" class="deliv-video-box">
              <div class="media-title-bar">
                <span>🎥 {{ att.name }} <span class="att-sz" *ngIf="att.size">({{ formatBytes(att.size) }})</span></span>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-xs btn-outline-cyan">
                  📥 {{ i18n.translate('Download Video', 'ቪዲዮ አውርድ') }}
                </a>
                <span *ngIf="!canDownloadDeliverables(contract, milestone)" class="badge-review-only">
                  👁️ {{ i18n.translate('Watch Only Until Release', 'እስኪለቀቅ ድረስ ለእይታ ብቻ') }}
                </span>
              </div>
              <video controls controlsList="nodownload" disablePictureInPicture (error)="onDeliverableMediaError(att)" (contextmenu)="!canDownloadDeliverables(contract, milestone) ? $event.preventDefault() : null" preload="metadata" class="deliv-video-player" [src]="getDeliverableFileUrl(att)"></video>
            </div>

            <!-- Audio / Voice -->
            <div *ngIf="att.category === 'AUDIO' || (att.name || '').toLowerCase().startsWith('voice-note')" class="deliv-audio-box">
              <div class="media-title-bar">
                <span>🎙️ {{ att.name }} <span class="att-sz" *ngIf="att.size">({{ formatBytes(att.size) }})</span></span>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-xs btn-outline-amber">
                  📥 {{ i18n.translate('Download Audio', 'ድምፅ አውርድ') }}
                </a>
                <span *ngIf="!canDownloadDeliverables(contract, milestone)" class="badge-review-only">
                  👂 {{ i18n.translate('Listen Only Until Release', 'እስኪለቀቅ ድረስ ለማዳመጥ ብቻ') }}
                </span>
              </div>
              <audio controls preload="auto" controlsList="nodownload" (error)="onDeliverableMediaError(att)" (contextmenu)="!canDownloadDeliverables(contract, milestone) ? $event.preventDefault() : null" class="deliv-audio-player" [src]="getDeliverableFileUrl(att)"></audio>
            </div>

            <!-- Executable (.exe, .apk, .bin) -->
            <div *ngIf="att.category === 'EXECUTABLE'" class="deliv-download-card exe-card">
              <div class="file-meta">
                <span class="file-icon">💻</span>
                <div>
                  <span class="file-title">{{ att.name }}</span>
                  <small class="file-desc">{{ i18n.translate('Executable / Binary', 'የኮምፒውተር ፕሮግራም') }} • {{ formatBytes(att.size) }}</small>
                </div>
              </div>
              <div class="deliv-card-btns">
                <button type="button" (click)="openFileViewer(att, contract, milestone)" class="btn btn-sm btn-view-doc">
                  👁️ {{ i18n.translate('Inspect File', 'ፋይሉን እይ') }}
                </button>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-sm btn-download-exe">
                  📥 {{ i18n.translate('Download (.exe)', 'አውርድ (.exe)') }}
                </a>
                <div *ngIf="!canDownloadDeliverables(contract, milestone)" class="deliv-locked-badge">
                  <span class="lock-icon">🔒</span>
                  <div>
                    <span class="lock-title">{{ i18n.translate('Download Locked', 'ማውረድ ተቆልፏል') }}</span>
                    <small class="lock-desc">{{ i18n.translate('Release payout to unlock', 'ክፍያው ሲለቀቅ ይከፈታል') }}</small>
                  </div>
                </div>
              </div>
            </div>

            <!-- Archive (.zip, .rar, .7z) -->
            <div *ngIf="att.category === 'ARCHIVE'" class="deliv-download-card archive-card">
              <div class="file-meta">
                <span class="file-icon">📦</span>
                <div>
                  <span class="file-title">{{ att.name }}</span>
                  <small class="file-desc">{{ i18n.translate('Archive / Code Package', 'የተጨመቀ ዚፕ ፋይል') }} • {{ formatBytes(att.size) }}</small>
                </div>
              </div>
              <div class="deliv-card-btns">
                <button type="button" (click)="openFileViewer(att, contract, milestone)" class="btn btn-sm btn-view-doc">
                  👁️ {{ i18n.translate('View Contents', 'ውስጡን እይ') }}
                </button>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-sm btn-download-archive">
                  📥 {{ i18n.translate('Download (.zip)', 'አውርድ (.zip)') }}
                </a>
                <div *ngIf="!canDownloadDeliverables(contract, milestone)" class="deliv-locked-badge">
                  <span class="lock-icon">🔒</span>
                  <div>
                    <span class="lock-title">{{ i18n.translate('Download Locked', 'ማውረድ ተቆልፏል') }}</span>
                    <small class="lock-desc">{{ i18n.translate('Release payout to unlock', 'ክፍያው ሲለቀቅ ይከፈታል') }}</small>
                  </div>
                </div>
              </div>
            </div>

            <!-- Document / PDF -->
            <div *ngIf="att.category === 'PDF' || att.category === 'DOCUMENT'" class="deliv-download-card doc-card">
              <div class="file-meta">
                <span class="file-icon">{{ att.category === 'PDF' ? '📄' : '📝' }}</span>
                <div>
                  <span class="file-title">{{ att.name }}</span>
                  <small class="file-desc">{{ att.category }} • {{ formatBytes(att.size) }}</small>
                </div>
              </div>
              <div class="deliv-card-btns">
                <button type="button" (click)="openFileViewer(att, contract, milestone)" class="btn btn-sm btn-view-doc">
                  👁️ {{ att.category === 'PDF' ? i18n.translate('View PDF', 'PDF እይ') : i18n.translate('View Document', 'ሰነዱን እይ') }}
                </button>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-sm btn-download-file">
                  📥 {{ i18n.translate('Download', 'አውርድ') }}
                </a>
                <span *ngIf="!canDownloadDeliverables(contract, milestone)" class="badge-lock-inline">
                  🔒 {{ i18n.translate('Download Unlocks upon Release', 'ሲለቀቅ ይወርዳል') }}
                </span>
              </div>
            </div>

            <!-- Generic File -->
            <div *ngIf="att.category !== 'IMAGE' && att.category !== 'VIDEO' && att.category !== 'AUDIO' && att.category !== 'EXECUTABLE' && att.category !== 'ARCHIVE' && att.category !== 'PDF' && att.category !== 'DOCUMENT'" class="deliv-download-card generic-card">
              <div class="file-meta">
                <span class="file-icon">📎</span>
                <div>
                  <span class="file-title">{{ att.name }}</span>
                  <small class="file-desc">{{ formatBytes(att.size) }}</small>
                </div>
              </div>
              <div class="deliv-card-btns">
                <button type="button" (click)="openFileViewer(att, contract, milestone)" class="btn btn-sm btn-view-doc">
                  👁️ {{ i18n.translate('View File', 'ፋይሉን እይ') }}
                </button>
                <a *ngIf="canDownloadDeliverables(contract, milestone)" [href]="getDeliverableDownloadUrl(att)" download [attr.download]="att.name" class="btn btn-sm btn-download-file">
                  📥 {{ i18n.translate('Download File', 'ፋይሉን አውርድ') }}
                </a>
                <div *ngIf="!canDownloadDeliverables(contract, milestone)" class="deliv-locked-badge">
                  <span class="lock-icon">🔒</span>
                  <span class="lock-desc">{{ i18n.translate('Unlocks on Release', 'ሲለቀቅ ይወርዳል') }}</span>
                </div>
              </div>
            </div>
          </ng-container>
        </div>
      </ng-template>

      <!-- In-App Read-Only File Viewer / Inspector Modal -->
      <div *ngIf="viewerAttachment" class="modal-backdrop" (click)="closeFileViewer()">
        <div class="modal-window viewer-modal-window" (click)="$event.stopPropagation()" (contextmenu)="!viewerCanDownload ? $event.preventDefault() : null">
          <div class="modal-header">
            <h3 style="display: flex; align-items: center; gap: 0.5rem; margin: 0;">
              <span>{{ getFileIcon(viewerAttachment.category, viewerAttachment.name) }}</span>
              <span style="word-break: break-all;">{{ viewerAttachment.name }}</span>
              <span class="att-sz" *ngIf="viewerAttachment.size">({{ formatBytes(viewerAttachment.size) }})</span>
            </h3>
            <button (click)="closeFileViewer()" class="btn-close">&times;</button>
          </div>
          <div class="modal-body">
            <div *ngIf="!viewerCanDownload" class="viewer-lock-strip">
              👁️ <strong>{{ i18n.translate('Read-Only Inspection View:', 'ለእይታ እና ለግምገማ ብቻ:') }}</strong>
              {{ i18n.translate('You can inspect this file safely inside EthioBridge. Downloading is locked until you click Approve & Release Funds ✓.', 'ፋይሉን እዚህ መመልከት እና መገምገም ይችላሉ። ማውረድ የሚቻለው ክፍያውን ካፀደቁ እና ከለቀቁ በኋላ ነው።') }}
            </div>

            <div *ngIf="viewerLoading" class="viewer-loading">
              ⏳ {{ i18n.translate('Loading file preview...', 'ፋይሉን በመክፈት ላይ...') }}
            </div>

            <div *ngIf="!viewerLoading && viewerError" class="viewer-error-box">
              ⚠️ {{ viewerError }}
            </div>

            <!-- PDF Embedded Preview (#toolbar=0 hides browser PDF download icon when locked) -->
            <ng-container *ngIf="!viewerLoading && !viewerError && viewerPdfSafeUrl">
              <div class="viewer-meta-pills" *ngIf="viewerData">
                <span class="meta-pill">📄 {{ viewerData.formatLabel || 'PDF Document' }}</span>
                <span class="meta-pill" *ngIf="viewerData.estimatedPages">📑 ~{{ viewerData.estimatedPages }} {{ i18n.translate('page(s)', 'ገጽ') }}</span>
                <span class="meta-pill" *ngIf="viewerData.sha256">🔐 SHA-256: {{ viewerData.sha256 | slice:0:16 }}...</span>
              </div>
              <div class="pdf-frame-wrapper" (contextmenu)="!viewerCanDownload ? $event.preventDefault() : null">
                <iframe [src]="viewerPdfSafeUrl" class="pdf-viewer-frame" title="PDF Deliverable Preview"></iframe>
              </div>
            </ng-container>

            <!-- Text / DOCX / Code Preview -->
            <ng-container *ngIf="!viewerLoading && !viewerError && !viewerPdfSafeUrl && (viewerData?.previewMode === 'TEXT' || viewerData?.previewMode === 'DOCX')">
              <div class="viewer-meta-pills">
                <span class="meta-pill">{{ viewerData.previewMode === 'DOCX' ? '📝 Word Document Preview' : '📄 Text / Code Preview' }}</span>
                <span class="meta-pill" *ngIf="viewerData.lineCount">{{ viewerData.lineCount }} {{ i18n.translate('lines', 'መስመሮች') }}</span>
                <span class="meta-pill" *ngIf="viewerData.sha256">🔐 SHA-256: {{ viewerData.sha256 | slice:0:16 }}...</span>
              </div>
              <pre class="file-text-preview">{{ viewerData.textContent }}</pre>
              <div *ngIf="viewerData.truncated" class="viewer-truncated-note">
                ℹ️ {{ i18n.translate('Preview shows the first section of a large file. Full file unlocks after escrow release.', 'ትልቅ ፋይል ስለሆነ የመጀመሪያው ክፍል ብቻ ታይቷል። ሙሉው ፋይል ክፍያ ሲለቀቅ ይወርዳል።') }}
              </div>
            </ng-container>

            <!-- Archive File Tree & Entry Preview -->
            <ng-container *ngIf="!viewerLoading && !viewerError && viewerData?.previewMode === 'ARCHIVE'">
              <div class="viewer-meta-pills">
                <span class="meta-pill">📦 {{ viewerData.formatLabel || 'Compressed Archive' }}</span>
                <span class="meta-pill">📄 {{ viewerData.totalFiles }} {{ i18n.translate('files', 'ፋይሎች') }}</span>
                <span class="meta-pill">📁 {{ viewerData.totalDirectories }} {{ i18n.translate('folders', 'ፎልደሮች') }}</span>
                <span class="meta-pill" *ngIf="viewerData.totalUncompressedSize">💾 {{ formatBytes(viewerData.totalUncompressedSize) }} {{ i18n.translate('uncompressed', 'ያልተጨመቀ') }}</span>
              </div>

              <div *ngIf="viewerArchiveEntryName" class="archive-entry-viewer">
                <div class="archive-entry-bar">
                  <button type="button" class="btn btn-xs btn-outline" (click)="backToArchiveTree()">← {{ i18n.translate('Back to Archive Files', 'ወደ ፋይሎች ዝርዝር ተመለስ') }}</button>
                  <strong style="font-size: 0.82rem;">📄 {{ viewerArchiveEntryName }}</strong>
                </div>
                <pre class="file-text-preview">{{ viewerArchiveEntryText }}</pre>
              </div>

              <div *ngIf="!viewerArchiveEntryName" class="archive-tree-box">
                <div *ngFor="let entry of viewerData.entries" class="archive-entry-row" [class.is-dir]="entry.directory">
                  <div class="archive-entry-info">
                    <span>{{ entry.directory ? '📁' : '📄' }}</span>
                    <span class="archive-entry-name">{{ entry.name }}</span>
                  </div>
                  <div class="archive-entry-actions">
                    <span *ngIf="!entry.directory" class="entry-size">{{ formatBytes(entry.size) }}</span>
                    <button *ngIf="entry.previewable" type="button" class="btn btn-xs btn-view-doc" (click)="inspectArchiveEntry(entry.name)">
                      👁️ {{ i18n.translate('Read', 'አንብብ') }}
                    </button>
                  </div>
                </div>
                <div *ngIf="!viewerData.entries || viewerData.entries.length === 0" style="padding: 1rem; color: #64748B;">
                  {{ viewerData.entryError || i18n.translate('No inspectable entries found in this archive.', 'በዚህ ፋይል ውስጥ የሚታዩ ዝርዝሮች አልተገኙም።') }}
                </div>
              </div>
            </ng-container>

            <!-- Binary / Executable (.exe, .msi, .bin, unknown) Inspection Card -->
            <ng-container *ngIf="!viewerLoading && !viewerError && viewerData?.previewMode === 'BINARY'">
              <div class="binary-inspect-card">
                <div class="bin-row"><span>{{ i18n.translate('Detected Format:', 'የፋይል አይነት:') }}</span><strong>{{ viewerData.formatLabel }}</strong></div>
                <div class="bin-row"><span>{{ i18n.translate('File Size:', 'የፋይል መጠን:') }}</span><strong>{{ formatBytes(viewerData.size) }} ({{ viewerData.size | number }} bytes)</strong></div>
                <div class="bin-row"><span>{{ i18n.translate('MIME Type:', 'MIME አይነት:') }}</span><strong>{{ viewerData.contentType }}</strong></div>
                <div class="bin-row"><span>{{ i18n.translate('SHA-256 Checksum:', 'SHA-256 ማረጋገጫ:') }}</span><code>{{ viewerData.sha256 }}</code></div>
              </div>

              <div *ngIf="viewerData.extractedStrings && viewerData.extractedStrings.length > 0" style="margin-top: 0.9rem;">
                <strong style="font-size: 0.82rem; display: block; margin-bottom: 0.4rem;">🔍 {{ i18n.translate('Embedded Binary Metadata / Readable Strings:', 'በፋይሉ ውስጥ የተገኙ የመረጃ ጽሁፎች:') }}</strong>
                <div class="bin-strings-list">
                  <code *ngFor="let s of viewerData.extractedStrings" class="bin-string-chip">{{ s }}</code>
                </div>
              </div>

              <div *ngIf="viewerData.hexHeader" style="margin-top: 0.9rem;">
                <strong style="font-size: 0.82rem; display: block; margin-bottom: 0.4rem;">🧬 {{ i18n.translate('Binary Header Signature (First 64 Bytes):', 'የፋይል መለያ (Hex Header):') }}</strong>
                <pre class="file-text-preview" style="max-height: 110px;">{{ viewerData.hexHeader }}</pre>
              </div>
            </ng-container>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-outline" (click)="closeFileViewer()">
              {{ i18n.translate('Close', 'ዝጋ') }}
            </button>
            <a *ngIf="viewerCanDownload" [href]="getDeliverableDownloadUrl(viewerAttachment)" download [attr.download]="viewerAttachment.name" class="btn btn-success">
              📥 {{ i18n.translate('Download File', 'ፋይሉን አውርድ') }}
            </a>
            <span *ngIf="!viewerCanDownload" class="badge-lock-inline">
              🔒 {{ i18n.translate('Download Locked Until Release', 'ክፍያው ሲለቀቅ ማውረድ ይቻላል') }}
            </span>
          </div>
        </div>
      </div>

      <!-- Verified Two-Way Contract Rating Modal -->
      <div *ngIf="reviewModalContract" class="modal-backdrop">
        <div class="modal-window" style="max-width: 460px;">
          <div class="modal-header">
            <h3>⭐ {{ i18n.translate('Rate Completed Engagement', 'የተጠናቀቀውን ስራ ይገምግሙ', 'ዝተዛዘመ ስራሕ ገምግሙ', 'Hojii Xumurame Madaali') }}</h3>
            <button (click)="reviewModalContract = null" class="btn-close">&times;</button>
          </div>
          <div class="modal-body" style="display: flex; flex-direction: column; gap: 1rem;">
            <p style="margin: 0; font-size: 0.9rem; color: var(--color-slate);">
              {{ i18n.translate('Contract:', 'ውል:') }} <strong>{{ reviewModalContract.title }}</strong>
            </p>
            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Rating (1-5 Stars)', 'ደረጃ (1-5 ኮከቦች)') }}</label>
              <select [(ngModel)]="reviewRating" class="form-select">
                <option [ngValue]="5">⭐⭐⭐⭐⭐ 5 - Excellent</option>
                <option [ngValue]="4">⭐⭐⭐⭐ 4 - Very Good</option>
                <option [ngValue]="3">⭐⭐⭐ 3 - Satisfactory</option>
                <option [ngValue]="2">⭐⭐ 2 - Needs Improvement</option>
                <option [ngValue]="1">⭐ 1 - Poor</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">{{ i18n.translate('Verified Feedback Comment', 'የግምገማ አስተያየት') }}</label>
              <textarea [(ngModel)]="reviewComment" rows="3" class="form-textarea" [placeholder]="i18n.translate('Share your experience working together...', 'አብረው ስለሰሩት ስራ አስተያየትዎን ያጋሩ...')"></textarea>
            </div>
          </div>
          <div class="modal-footer">
            <button type="button" (click)="reviewModalContract = null" class="btn btn-outline">{{ i18n.translate('Cancel', 'ይቅር') }}</button>
            <button type="button" (click)="submitContractReview()" [disabled]="submittingReview" class="btn btn-primary">
              {{ submittingReview ? '...' : i18n.translate('Submit Verified Review', 'ግምገማውን ላክ') }}
            </button>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .contracts-page {
      padding: 2rem 1rem 4rem 1rem;
    }
    .contracts-header {
      margin-bottom: 2rem;
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 1rem;
    }
    .contracts-header h2 {
      font-size: 1.35rem;
      font-weight: 800;
      color: var(--color-charcoal);
    }
    .subtitle {
      color: var(--color-slate);
      font-size: 0.85rem;
    }
    .contracts-grid {
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .contract-card {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 10px;
      padding: 1.25rem;
      box-shadow: 0 2px 8px rgba(65, 63, 61, 0.04);
    }
    .card-top {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 0.85rem;
    }
    .title-group h3 {
      font-size: 1.05rem;
      font-weight: 800;
      margin: 0.25rem 0;
      color: var(--color-charcoal);
    }
    .parties {
      font-size: 0.875rem;
      color: var(--color-slate);
      margin: 0;
    }
    .verified-pill {
      background: rgba(28, 184, 205, 0.15);
      color: #0E7F8F;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.15rem 0.45rem;
      border-radius: 10px;
      margin-left: 0.35rem;
    }
    .amount-badge {
      text-align: right;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.5rem 1rem;
      border-radius: 8px;
    }
    .currency {
      font-size: 0.75rem;
      color: var(--color-slate);
      display: block;
      font-weight: 700;
      letter-spacing: 0.04em;
    }
    .value {
      font-size: 1.5rem;
      font-weight: 800;
      color: var(--color-charcoal);
    }
    .contract-terms {
      background: var(--color-surface-elevated, var(--color-surface));
      border-left: 3px solid var(--color-cyan);
      padding: 0.75rem 1rem;
      font-size: 0.875rem;
      line-height: 1.55;
      color: var(--color-slate);
      margin-bottom: 1.5rem;
      border-radius: 0 6px 6px 0;
    }
    .status-badge {
      font-size: 0.75rem;
      font-weight: 800;
      text-transform: uppercase;
      letter-spacing: 0.025em;
      padding: 0.2rem 0.55rem;
      border-radius: 4px;
      display: inline-block;
    }
    .status-active { background: #E8F5E9; color: #2E7D32; }
    .status-completed { background: #E1F5FE; color: #0288D1; }
    .status-disputed { background: #FFEBEE; color: #D32F2F; }
    .milestones-container h4 {
      font-size: 1.125rem;
      font-weight: 800;
      margin-bottom: 1rem;
      color: var(--color-charcoal);
    }
    .milestone-list {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
    }
    .milestone-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      padding: 1rem;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 8px;
    }
    @media (max-width: 768px) {
      .milestone-item {
        flex-direction: column;
        align-items: flex-start;
      }
      .m-title-row {
        flex-wrap: wrap;
      }
    }
    .m-title-row {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      margin-bottom: 0.25rem;
    }
    .m-title {
      font-weight: 700;
      font-size: 1rem;
      color: var(--color-charcoal);
    }
    .m-desc {
      font-size: 0.875rem;
      line-height: 1.45;
      color: var(--color-slate);
      margin: 0.2rem 0;
    }
    .m-meta {
      display: flex;
      gap: 1rem;
      font-size: 0.75rem;
      color: var(--color-slate);
    }
    .m-fee-pill {
      display: flex;
      gap: 0.5rem;
      align-items: center;
      font-size: 0.75rem;
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 4px;
      padding: 0.25rem 0.6rem;
      margin-top: 0.4rem;
      color: var(--color-charcoal);
    }
    .fee-deduction {
      color: #E65100;
      font-weight: 700;
    }
    .fee-net {
      color: #2E7D32;
      font-weight: 700;
    }
    .m-status-badge {
      font-size: 0.75rem;
      font-weight: 800;
      padding: 0.15rem 0.5rem;
      border-radius: 4px;
      text-transform: uppercase;
      letter-spacing: 0.025em;
    }
    .m-status-pending { background: #FFF3E0; color: #E65100; }
    .m-status-funded { background: #E0F7FA; color: #006064; }
    .m-status-delivered { background: #EDE7F6; color: #4527A0; }
    .m-status-released { background: #E8F5E9; color: #2E7D32; }
    .m-status-disputed { background: #FFEBEE; color: #C62828; }
    .m-delivery-box {
      background: rgba(14, 127, 143, 0.05);
      border-left: 3px solid var(--color-cyan);
      padding: 0.65rem 0.85rem;
      border-radius: 4px;
      margin-top: 0.5rem;
    }
    .delivery-box-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 0.8rem;
      margin-bottom: 0.25rem;
      color: var(--color-charcoal);
    }
    .delivery-notes {
      font-size: 0.85rem;
      color: #333333;
      white-space: pre-wrap;
      margin: 0;
      line-height: 1.45;
    }
    .delivery-action-btns {
      display: flex;
      gap: 0.4rem;
      align-items: center;
    }
    .badge-unfunded {
      background: #FFF3E0;
      color: #E65100;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.3rem 0.6rem;
      border-radius: 4px;
      display: inline-block;
    }
    .badge-in-progress {
      background: #E0F7FA;
      color: #006064;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.3rem 0.6rem;
      border-radius: 4px;
      display: inline-block;
    }
    .badge-under-review {
      background: #EDE7F6;
      color: #4527A0;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.3rem 0.6rem;
      border-radius: 4px;
      display: inline-block;
    }
    .badge-released {
      background: #E8F5E9;
      color: #2E7D32;
      font-size: 0.75rem;
      font-weight: 700;
      padding: 0.3rem 0.6rem;
      border-radius: 4px;
      display: inline-block;
    }
    .delivery-review-card {
      background: #F9FAFB;
      border: 1px solid var(--color-border);
      border-radius: 8px;
      padding: 1rem;
    }
    .review-title {
      font-weight: 700;
      font-size: 0.9rem;
      color: var(--color-charcoal);
      margin-bottom: 0.4rem;
    }
    .review-notes {
      font-size: 0.875rem;
      color: #333;
      white-space: pre-wrap;
      line-height: 1.5;
    }
    .review-meta {
      font-size: 0.75rem;
      color: var(--color-slate);
      margin-top: 0.5rem;
      border-top: 1px dashed var(--color-border);
      padding-top: 0.35rem;
    }
    .m-action-col {
      display: flex;
      align-items: center;
      gap: 0.85rem;
    }
    .m-amount {
      font-weight: 800;
      font-size: 1.05rem;
      color: var(--color-charcoal);
    }
    .btn-telebirr {
      background: #0072BC;
      color: #FFFFFF;
      border: none;
      font-weight: 700;
      border-radius: 6px;
      padding: 0.45rem 0.85rem;
      cursor: pointer;
    }
    .btn-telebirr:hover {
      background: #005c99;
    }
    .btn-dispute-link {
      background: none;
      border: none;
      color: #D32F2F;
      font-size: 0.78rem;
      font-weight: 600;
      cursor: pointer;
      text-decoration: underline;
    }
    .modal-backdrop {
      position: fixed;
      inset: 0;
      background: rgba(0,0,0,0.5);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 1000;
    }
    .modal-window {
      background: #FFFFFF;
      border-radius: 12px;
      width: 90%;
      max-width: 520px;
      padding: 1.5rem;
      box-shadow: 0 10px 30px rgba(0,0,0,0.2);
    }
    .modal-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 1.25rem;
    }
    .modal-header h3 {
      font-size: 1.2rem;
      font-weight: 800;
      margin: 0;
    }
    .btn-close {
      background: none;
      border: none;
      font-size: 1.5rem;
      cursor: pointer;
    }
    .payment-summary {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 8px;
      padding: 0.85rem 1rem;
      margin-bottom: 1.25rem;
    }
    .summary-line {
      display: flex;
      justify-content: space-between;
      font-size: 0.88rem;
      margin-bottom: 0.35rem;
    }
    .highlight-amount {
      color: var(--color-cyan);
      font-size: 1.15rem;
    }
    .rail-options {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      margin-bottom: 1.25rem;
    }
    .rail-card {
      display: flex;
      align-items: center;
      gap: 1rem;
      border: 2px solid var(--color-border);
      padding: 0.85rem 1rem;
      border-radius: 8px;
      cursor: pointer;
      transition: all 0.2s ease;
    }
    .rail-card.selected {
      border-color: var(--color-cyan);
      background: rgba(28, 184, 205, 0.05);
    }
    .rail-icon {
      width: 40px;
      height: 40px;
      border-radius: 8px;
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 0.85rem;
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
    .rail-text {
      display: flex;
      flex-direction: column;
    }
    .rail-text small {
      color: var(--color-slate);
      font-size: 0.75rem;
    }
    .escrow-notice {
      background: #E8F5E9;
      color: #2E7D32;
      font-size: 0.8rem;
      padding: 0.75rem 1rem;
      border-radius: 6px;
      margin-bottom: 1.25rem;
    }
    .modal-footer {
      display: flex;
      justify-content: flex-end;
      gap: 0.75rem;
    }
    .escrow-pay-buttons {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
    }
    .btn-chapa-direct {
      background: linear-gradient(135deg, #00A651 0%, #00843D 100%);
      color: #FFFFFF !important;
      border: none;
      font-weight: 700;
      box-shadow: 0 2px 6px rgba(0, 166, 81, 0.3);
      transition: all 0.2s ease;
    }
    .btn-chapa-direct:hover {
      background: linear-gradient(135deg, #00843D 0%, #00662F 100%);
      box-shadow: 0 4px 10px rgba(0, 166, 81, 0.4);
      transform: translateY(-1px);
    }

    /* Deliverable Attachments & Media Styles */
    .deliver-modal-window {
      max-width: 660px;
      width: 94%;
      max-height: 90vh;
      overflow-y: auto;
    }
    .deliverable-upload-section {
      margin-top: 1rem;
    }
    .deliverable-section-label {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.5rem;
      font-size: 0.88rem;
    }
    .file-limit-pill {
      background: #E0F2FE;
      color: #0369A1;
      font-size: 0.72rem;
      font-weight: 700;
      padding: 0.2rem 0.55rem;
      border-radius: 999px;
    }
    .deliverable-dropzone {
      border: 2px dashed #CBD5E1;
      background: #F8FAFC;
      border-radius: 10px;
      padding: 1rem;
      text-align: center;
      transition: all 0.2s ease;
    }
    .deliverable-dropzone:hover {
      border-color: var(--color-cyan);
      background: #F0FDF4;
    }
    .dropzone-buttons {
      display: flex;
      gap: 0.6rem;
      justify-content: center;
      align-items: center;
      flex-wrap: wrap;
      margin-bottom: 0.5rem;
    }
    .dropzone-hint {
      font-size: 0.74rem;
      color: #64748B;
      line-height: 1.4;
    }
    .recording-live-bar {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      background: #FEF2F2;
      border: 1px solid #FCA5A5;
      padding: 0.25rem 0.65rem;
      border-radius: 20px;
    }
    .recording-pulse-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #EF4444;
      animation: pulseDot 1s infinite alternate;
    }
    @keyframes pulseDot {
      from { opacity: 0.4; transform: scale(0.9); }
      to { opacity: 1; transform: scale(1.1); }
    }
    .recording-timer {
      font-size: 0.78rem;
      font-weight: 700;
      color: #DC2626;
    }
    .btn-xs {
      padding: 0.2rem 0.5rem;
      font-size: 0.72rem;
      border-radius: 4px;
    }
    .deliverable-upload-spinner {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      color: var(--color-cyan);
      font-size: 0.8rem;
      font-weight: 600;
      padding: 0.5rem 0;
    }
    .spinner-dot {
      width: 14px;
      height: 14px;
      border: 2px solid #0E7F8F;
      border-top-color: transparent;
      border-radius: 50%;
      animation: spinDot 0.8s linear infinite;
      display: inline-block;
    }
    @keyframes spinDot {
      to { transform: rotate(360deg); }
    }
    .deliverable-attachments-list {
      display: flex;
      flex-direction: column;
      gap: 0.45rem;
      margin-top: 0.75rem;
    }
    .deliverable-att-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: #FFFFFF;
      border: 1px solid #E2E8F0;
      padding: 0.45rem 0.75rem;
      border-radius: 6px;
    }
    .att-info {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-size: 0.82rem;
      overflow: hidden;
    }
    .att-name {
      font-weight: 600;
      color: #1E293B;
      max-width: 240px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .att-badge {
      font-size: 0.68rem;
      font-weight: 800;
      padding: 0.15rem 0.45rem;
      border-radius: 4px;
      text-transform: uppercase;
    }
    .badge-image { background: #E0F2FE; color: #0284C7; }
    .badge-video { background: #EDE9FE; color: #7C3AED; }
    .badge-audio { background: #FEF3C7; color: #D97706; }
    .badge-executable { background: #DCFCE7; color: #15803D; font-weight: 900; }
    .badge-archive { background: #FCE7F3; color: #BE185D; }
    .badge-pdf, .badge-document { background: #FEE2E2; color: #B91C1C; }
    .badge-file, .badge-other { background: #F1F5F9; color: #475569; }
    .att-size {
      font-size: 0.72rem;
      color: #64748B;
    }
    .btn-remove-att {
      background: none;
      border: none;
      color: #94A3B8;
      font-size: 1.15rem;
      cursor: pointer;
      padding: 0 0.3rem;
      line-height: 1;
    }
    .btn-remove-att:hover {
      color: #EF4444;
    }
    .deliv-link-row {
      margin: 0.5rem 0;
    }
    .deliverable-url-btn {
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      background: #F0FDF4;
      border: 1px solid #86EFAC;
      color: #15803D;
      font-size: 0.82rem;
      font-weight: 600;
      padding: 0.4rem 0.75rem;
      border-radius: 6px;
      text-decoration: none;
      word-break: break-all;
    }
    .deliverable-url-btn:hover {
      background: #DCFCE7;
      text-decoration: none;
    }
    .deliv-media-list {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      margin-top: 0.75rem;
    }
    .deliv-img-thumb {
      border-radius: 8px;
      overflow: hidden;
      border: 1px solid #E2E8F0;
      max-width: 320px;
      cursor: pointer;
      position: relative;
      background: #111827;
      box-shadow: 0 2px 4px rgba(0,0,0,0.06);
    }
    .deliv-img-thumb img {
      width: 100%;
      height: auto;
      max-height: 220px;
      object-fit: contain;
      display: block;
    }
    .deliv-chip-name {
      display: block;
      background: rgba(0, 0, 0, 0.75);
      color: #fff;
      font-size: 0.72rem;
      padding: 0.25rem 0.55rem;
      text-overflow: ellipsis;
      overflow: hidden;
      white-space: nowrap;
    }
    .deliv-video-box, .deliv-audio-box {
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      padding: 0.65rem;
    }
    .media-title-bar {
      font-size: 0.8rem;
      font-weight: 700;
      color: #334155;
      margin-bottom: 0.35rem;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .att-sz {
      font-weight: normal;
      color: #64748B;
      font-size: 0.72rem;
    }
    .deliv-video-player {
      width: 100%;
      max-height: 280px;
      border-radius: 6px;
      background: #000;
    }
    .deliv-audio-player {
      width: 100%;
      height: 38px;
      margin-top: 0.2rem;
    }
    .deliv-download-card {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0.75rem 1rem;
      border-radius: 8px;
      border: 1px solid;
      flex-wrap: wrap;
      gap: 0.5rem;
    }
    .exe-card { background: #F0FDF4; border-color: #86EFAC; }
    .archive-card { background: #FDF4FF; border-color: #F0ABFC; }
    .doc-card { background: #FFF1F2; border-color: #FECDD3; }
    .generic-card { background: #F8FAFC; border-color: #E2E8F0; }
    .file-meta {
      display: flex;
      align-items: center;
      gap: 0.75rem;
    }
    .file-icon {
      font-size: 1.6rem;
    }
    .file-title {
      font-weight: 700;
      font-size: 0.88rem;
      color: #1E293B;
      display: block;
    }
    .file-desc {
      font-size: 0.75rem;
      color: #64748B;
    }
    .btn-download-exe {
      background: #16A34A;
      color: #fff !important;
      font-weight: 700;
      border: none;
      padding: 0.45rem 0.9rem;
      border-radius: 6px;
      display: inline-flex;
      align-items: center;
      gap: 0.35rem;
      text-decoration: none;
      box-shadow: 0 2px 4px rgba(22, 163, 74, 0.25);
    }
    .btn-download-exe:hover {
      background: #15803D;
      transform: translateY(-1px);
      text-decoration: none;
    }
    .btn-download-archive {
      background: #A21CAF;
      color: #fff !important;
      font-weight: 700;
      border: none;
      padding: 0.45rem 0.9rem;
      border-radius: 6px;
      text-decoration: none;
    }
    .btn-download-archive:hover {
      background: #86198F;
      text-decoration: none;
    }
    .btn-view-doc {
      background: #E11D48;
      color: #fff !important;
      font-weight: 700;
      border: none;
      padding: 0.45rem 0.9rem;
      border-radius: 6px;
      text-decoration: none;
    }
    .btn-view-doc:hover {
      background: #BE123C;
      text-decoration: none;
    }
    .btn-download-file {
      background: #475569;
      color: #fff !important;
      font-weight: 700;
      border: none;
      padding: 0.45rem 0.9rem;
      border-radius: 6px;
      text-decoration: none;
    }
    .review-attachments-header {
      font-size: 0.85rem;
      color: #1E293B;
      margin-top: 0.85rem;
      margin-bottom: 0.4rem;
    }
    .image-lightbox-window {
      max-width: 90vw;
      max-height: 90vh;
      background: #000;
      border-radius: 8px;
      position: relative;
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 1.5rem 1rem 1rem 1rem;
    }
    .lightbox-img {
      max-width: 85vw;
      max-height: 75vh;
      object-fit: contain;
    }
    .btn-close-lightbox {
      position: absolute;
      top: 0.4rem;
      right: 0.75rem;
      color: #fff;
      background: none;
      border: none;
      font-size: 2rem;
      cursor: pointer;
      line-height: 1;
    }
    .lightbox-toolbar {
      margin-top: 0.75rem;
    }
    .btn-outline-cyan {
      border: 1px solid var(--color-cyan);
      color: var(--color-cyan);
      background: transparent;
      font-weight: 600;
    }
    .btn-outline-cyan:hover {
      background: rgba(28, 184, 205, 0.1);
    }
    .btn-outline-amber {
      border: 1px solid #D97706;
      color: #D97706;
      background: transparent;
      font-weight: 600;
    }
    .btn-outline-amber:hover {
      background: #FEF3C7;
    }
    .btn-outline-purple {
      border: 1px solid #7C3AED;
      color: #7C3AED;
      background: transparent;
      font-weight: 600;
    }
    .btn-outline-purple:hover {
      background: #F5F3FF;
    }
    .mic-permission-help {
      background: #FFFBEB;
      border: 1px solid #FCD34D;
      border-radius: 8px;
      padding: 0.75rem 1rem;
      margin-top: 0.65rem;
      text-align: left;
    }
    .mic-help-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 0.82rem;
      color: #92400E;
      margin-bottom: 0.35rem;
    }
    .btn-close-sm {
      background: none;
      border: none;
      font-size: 1.15rem;
      cursor: pointer;
      color: #92400E;
      line-height: 1;
    }
    .mic-help-body {
      font-size: 0.78rem;
      color: #B45309;
      margin: 0 0 0.4rem 0;
      line-height: 1.4;
    }
    .mic-help-steps {
      display: flex;
      flex-direction: column;
      gap: 0.25rem;
      font-size: 0.74rem;
      color: #78350F;
      background: rgba(255, 255, 255, 0.75);
      padding: 0.5rem;
      border-radius: 6px;
    }
    .delivery-released-header {
      border-bottom: 1px solid #BBF7D0;
      padding-bottom: 0.35rem;
    }
    .deliv-assets-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: #F0FDF4;
      border: 1px solid #BBF7D0;
      border-radius: 6px;
      padding: 0.45rem 0.75rem;
      margin-bottom: 0.65rem;
      flex-wrap: wrap;
      gap: 0.4rem;
    }
    .assets-count {
      font-size: 0.8rem;
      color: #166534;
    }
    .btn-download-all {
      background: #16A34A;
      color: #fff !important;
      font-weight: 700;
      border: none;
      border-radius: 4px;
      padding: 0.25rem 0.65rem;
      text-decoration: none;
      cursor: pointer;
      box-shadow: 0 1px 3px rgba(22, 163, 74, 0.3);
    }
    .btn-download-all:hover {
      background: #15803D;
    }
    .deliv-img-thumb-container {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
      max-width: 320px;
    }
    .deliv-inline-actions {
      display: flex;
      gap: 0.35rem;
    }
    .inspection-lock-banner {
      display: flex;
      align-items: flex-start;
      gap: 0.65rem;
      background: linear-gradient(135deg, #EFF6FF 0%, #F0FDF4 100%);
      border: 1px solid #93C5FD;
      border-left: 4px solid #2563EB;
      border-radius: 8px;
      padding: 0.75rem 0.9rem;
      margin-bottom: 0.85rem;
    }
    .lock-banner-icon {
      font-size: 1.3rem;
      line-height: 1.2;
      flex-shrink: 0;
    }
    .lock-banner-content strong {
      display: block;
      font-size: 0.85rem;
      color: #1E3A8A;
      margin-bottom: 0.2rem;
    }
    .lock-banner-content p {
      margin: 0;
      font-size: 0.78rem;
      color: #334155;
      line-height: 1.45;
    }
    .escrow-review-pill {
      display: inline-flex;
      align-items: center;
      gap: 0.3rem;
      background: #FEF3C7;
      color: #92400E;
      border: 1px solid #FDE68A;
      font-size: 0.73rem;
      font-weight: 600;
      padding: 0.25rem 0.6rem;
      border-radius: 999px;
    }
    .badge-review-only {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
      background: #E0F2FE;
      color: #0369A1;
      border: 1px solid #BAE6FD;
      font-size: 0.72rem;
      font-weight: 600;
      padding: 0.18rem 0.55rem;
      border-radius: 999px;
    }
    .badge-lock-inline {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
      background: #F1F5F9;
      color: #475569;
      border: 1px solid #CBD5E1;
      font-size: 0.74rem;
      font-weight: 600;
      padding: 0.3rem 0.6rem;
      border-radius: 6px;
    }
    .deliv-locked-badge {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      background: #F8FAFC;
      border: 1px dashed #94A3B8;
      border-radius: 8px;
      padding: 0.4rem 0.7rem;
      color: #475569;
      flex-shrink: 0;
    }
    .deliv-locked-badge .lock-icon {
      font-size: 1rem;
      line-height: 1;
    }
    .deliv-locked-badge .lock-title {
      display: block;
      font-size: 0.78rem;
      font-weight: 700;
      color: #334155;
      line-height: 1.2;
    }
    .deliv-locked-badge .lock-desc {
      display: block;
      font-size: 0.7rem;
      color: #64748B;
      line-height: 1.2;
    }
    .deliv-card-btns {
      display: flex;
      align-items: center;
      gap: 0.45rem;
      flex-wrap: wrap;
    }
    .viewer-modal-window {
      max-width: 860px;
      width: 94vw;
    }
    .viewer-lock-strip {
      background: #EFF6FF;
      border: 1px solid #BFDBFE;
      color: #1E3A8A;
      border-radius: 8px;
      padding: 0.6rem 0.85rem;
      font-size: 0.8rem;
      margin-bottom: 0.85rem;
      line-height: 1.45;
    }
    .viewer-loading, .viewer-error-box {
      padding: 1.5rem;
      text-align: center;
      border-radius: 8px;
      background: #F8FAFC;
      color: #475569;
      font-weight: 600;
    }
    .viewer-error-box {
      background: #FEF2F2;
      color: #991B1B;
    }
    .viewer-meta-pills {
      display: flex;
      flex-wrap: wrap;
      gap: 0.45rem;
      margin-bottom: 0.7rem;
    }
    .meta-pill {
      background: #F1F5F9;
      border: 1px solid #E2E8F0;
      border-radius: 999px;
      padding: 0.2rem 0.65rem;
      font-size: 0.75rem;
      font-weight: 600;
      color: #334155;
    }
    .pdf-frame-wrapper {
      border: 1px solid #CBD5E1;
      border-radius: 8px;
      overflow: hidden;
      background: #1E293B;
    }
    .pdf-viewer-frame {
      width: 100%;
      height: 64vh;
      border: none;
      display: block;
    }
    .file-text-preview {
      background: #0F172A;
      color: #E2E8F0;
      padding: 0.9rem 1rem;
      border-radius: 8px;
      font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
      font-size: 0.8rem;
      line-height: 1.5;
      max-height: 55vh;
      overflow: auto;
      white-space: pre-wrap;
      word-break: break-word;
      margin: 0;
    }
    .viewer-truncated-note {
      margin-top: 0.5rem;
      font-size: 0.76rem;
      color: #64748B;
    }
    .archive-tree-box {
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      max-height: 52vh;
      overflow-y: auto;
      background: #fff;
    }
    .archive-entry-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0.45rem 0.75rem;
      border-bottom: 1px solid #F1F5F9;
      font-size: 0.8rem;
      gap: 0.5rem;
    }
    .archive-entry-row.is-dir {
      background: #F8FAFC;
      font-weight: 600;
      color: #334155;
    }
    .archive-entry-info {
      display: flex;
      align-items: center;
      gap: 0.4rem;
      min-width: 0;
    }
    .archive-entry-name {
      word-break: break-all;
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 0.77rem;
    }
    .archive-entry-actions {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      flex-shrink: 0;
    }
    .entry-size {
      font-size: 0.74rem;
      color: #64748B;
    }
    .archive-entry-bar {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      margin-bottom: 0.5rem;
      flex-wrap: wrap;
    }
    .binary-inspect-card {
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      padding: 0.85rem 1rem;
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }
    .bin-row {
      display: flex;
      justify-content: space-between;
      gap: 0.75rem;
      font-size: 0.82rem;
      border-bottom: 1px dashed #E2E8F0;
      padding-bottom: 0.35rem;
      flex-wrap: wrap;
    }
    .bin-row:last-child {
      border-bottom: none;
      padding-bottom: 0;
    }
    .bin-row span {
      color: #64748B;
    }
    .bin-row code {
      font-size: 0.74rem;
      color: #0F172A;
      word-break: break-all;
    }
    .bin-strings-list {
      display: flex;
      flex-wrap: wrap;
      gap: 0.35rem;
      max-height: 150px;
      overflow-y: auto;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      padding: 0.6rem;
    }
    .bin-string-chip {
      background: #fff;
      border: 1px solid #CBD5E1;
      border-radius: 4px;
      padding: 0.15rem 0.45rem;
      font-size: 0.73rem;
      color: #334155;
    }
    .deliv-img-missing {
      padding: 1rem 0.75rem;
      background: #FEF2F2;
      color: #991B1B;
      font-size: 0.76rem;
      text-align: center;
      border-bottom: 1px solid #FECACA;
    }
    .lightbox-unavailable-msg {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 0.5rem;
      color: #F8FAFC;
      text-align: center;
      padding: 1.5rem 2rem;
      max-width: 440px;
    }
    .lightbox-unavailable-msg small {
      color: #CBD5E1;
      line-height: 1.45;
    }
  `]
})
export class ContractsComponent implements OnInit, OnDestroy {
  contracts: any[] = [];
  loading = true;
  fundingModalMilestone: any = null;
  fundingModalContract: any = null;
  selectedRail = 'TELEBIRR';
  processingPayment = false;

  deliverModalMilestone: any = null;
  deliverModalContract: any = null;
  deliveryNotes = '';
  deliveryLink = '';
  submittingDelivery = false;

  deliverableAttachments: Array<{
    name: string;
    url: string;
    signedUrl?: string;
    category: string;
    size: number;
    type: string;
    uploading?: boolean;
    error?: string;
  }> = [];
  uploadingDeliverables = false;
  uploadProgressText = '';

  isRecordingVoice = false;
  recordingSeconds = 0;
  private mediaRecorder: any = null;
  private audioChunks: any[] = [];
  private recordingInterval: any = null;

  previewImageUrl: string | null = null;
  previewImageCanDownload = false;
  previewImageAttachment: any = null;
  micPermissionError = '';
  private createdObjectUrls: string[] = [];

  reviewModalContract: any = null;
  reviewRating = 5;
  reviewComment = '';
  submittingReview = false;

  viewerAttachment: any = null;
  viewerCanDownload = false;
  viewerLoading = false;
  viewerError = '';
  viewerData: any = null;
  viewerPdfSafeUrl: SafeResourceUrl | null = null;
  private viewerBlobObjectUrl: string | null = null;
  viewerArchiveEntryName: string | null = null;
  viewerArchiveEntryText = '';
  private parsedDeliveryCache = new Map<string, { notes: string; link: string; attachments: any[] }>();

  inspectReleaseMilestone: any = null;
  inspectReleaseContract: any = null;
  releasingPayout = false;

  revisionModalMilestone: any = null;
  revisionModalContract: any = null;
  revisionReason = '';
  submittingRevision = false;

  chapaCheckoutLoading = false;
  chapaHostedUrl: string | null = null;

  disputeModalContract: any = null;
  disputeReason = 'Incomplete Deliverable';
  disputeDetails = '';
  disputeEvidenceUrl = '';
  uploadingEvidence = false;
  uploadedEvidenceFilename: string | null = null;

  showCreateContractModal = false;
  creatingContract = false;
  candidateOptions: Array<{ userId: string; name: string; verified?: boolean; role?: string }> = [];
  newContractForm = {
    providerUserId: '',
    title: '',
    totalAmount: 5000,
    milestoneTitle: 'Milestone 1: Project Deliverables',
    terms: 'Work to be delivered per agreed milestones. Funds held in Escrow and released upon client inspection and approval.'
  };

  constructor(
    private apiService: ApiService,
    private authService: AuthService,
    public i18n: I18nService,
    private toastService: ToastService,
    private router: Router,
    private route: ActivatedRoute,
    private sanitizer: DomSanitizer
  ) {}

  ngOnDestroy(): void {
    this.revokeViewerBlobUrl();
    for (const u of this.createdObjectUrls) {
      URL.revokeObjectURL(u);
    }
    this.createdObjectUrls = [];
  }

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

  getRailIconText(id: string): string {
    switch (id) {
      case 'TELEBIRR': return 'TB';
      case 'CBE_BIRR': return 'CBE';
      case 'AWASH_BIRR': return 'AWB';
      case 'AWASH_BANK': return 'AWK';
      case 'COOPAY_EBIRR': return 'CPY';
      case 'MPESA': return 'MPS';
      case 'CARD': return '💳';
      case 'CBE_TRANSFER': return 'CBT';
      case 'AMOLE': return 'AML';
      case 'ENAT_BANK': return 'ENT';
      case 'AMHARA_BANK': return 'AMH';
      case 'COOP': return 'COP';
      case 'PAYPAL': return 'PP';
      default: return 'CH';
    }
  }

  private resolveRailLabel(rail: string): string {
    const key = (rail || '').trim().toUpperCase();
    const matched = this.availablePaymentRails?.find((m: any) => String(m.id || '').toUpperCase() === key);
    if (matched?.name) return matched.name;
    return key ? key.replace(/_/g, ' ') : 'Chapa Gateway';
  }

  extractQueryValue(urlOrSearch: string, key: string): string | null {
    if (!urlOrSearch) return null;
    const match = urlOrSearch.match(new RegExp('(?:[?&]|&amp;)' + key + '=([^&]+)'));
    return match ? decodeURIComponent(match[1]) : null;
  }

  ngOnInit(): void {
    this.apiService.getPaymentMethods().subscribe({
      next: (methods) => {
        if (methods && methods.length > 0) {
          this.availablePaymentRails = methods;
        }
      },
      error: () => {}
    });
    this.loadContracts();
    this.loadCandidateOptions();

    this.route.queryParams.subscribe(params => {
      // Robustly extract tx_ref and chapa_milestone across both clean '&' and Chapa-escaped '&amp;' query params
      const searchStr = typeof window !== 'undefined' ? (window.location.search || window.location.href) : '';
      const txRef = params['tx_ref'] || params['amp;tx_ref'] || this.extractQueryValue(searchStr, 'tx_ref');
      const isMilestonePayment = params['chapa_milestone'] || params['amp;chapa_milestone'] || searchStr.includes('chapa_milestone');

      if (isMilestonePayment && txRef) {
        const rawRail = (params['rail'] || params['amp;rail'] || this.extractQueryValue(searchStr, 'rail') || '').toUpperCase();
        const railName = this.resolveRailLabel(rawRail);
        this.toastService.info(`Verifying ${railName} escrow deposit for ${txRef}...`, 'Escrow Payment');
        this.apiService.verifyChapaPayment(txRef).subscribe({
          next: (res) => {
            if (res && res.status === 'SUCCESS') {
              this.toastService.success(
                `🎉 Payment verified via ${railName}! Escrow milestone is now FUNDED and locked in platform vault.`,
                'Escrow Funded'
              );
              this.loadContracts();
            } else {
              this.toastService.warning(`Payment verification is pending or incomplete.`, 'Payment Verification');
              this.loadContracts();
            }
            this.router.navigate([], { relativeTo: this.route, queryParams: {}, replaceUrl: true });
          },
          error: () => {
            // Even if verify errored, reload contracts in case webhook already updated it
            this.loadContracts();
            this.router.navigate([], { relativeTo: this.route, queryParams: {}, replaceUrl: true });
          }
        });
      }
    });
  }

  isSeekerRole(): boolean {
    const u = this.authService.currentUser;
    return u ? (u.roles?.includes('SEEKER') || (u as any).role === 'SEEKER' || !this.isProviderRole()) : true;
  }

  isProviderRole(): boolean {
    const u = this.authService.currentUser;
    return u ? (u.roles?.includes('PROVIDER') || (u as any).role === 'PROVIDER') : false;
  }

  openCreateContractModal(preselectedUserId?: string): void {
    this.loadCandidateOptions();
    this.newContractForm = {
      providerUserId: preselectedUserId || (this.candidateOptions[0]?.userId || ''),
      title: 'Direct Project Agreement',
      totalAmount: 5000,
      milestoneTitle: 'Milestone 1: Project Deliverables',
      terms: 'Work to be delivered per agreed milestones. Funds held in Escrow and released upon client inspection and approval.'
    };
    this.showCreateContractModal = true;
  }

  loadCandidateOptions(): void {
    this.apiService.getMyThreads().subscribe({
      next: (threads) => {
        const map = new Map<string, { userId: string; name: string; verified?: boolean; role?: string }>();
        const currentUserId = this.authService.currentUser?.userId || (this.authService.currentUser as any)?.id;
        if (threads && Array.isArray(threads)) {
          threads.forEach(t => {
            const targetId = t.participant1UserId === currentUserId ? t.participant2UserId : t.participant1UserId;
            const targetName = t.otherUserName || 'Candidate';
            if (targetId && !map.has(targetId)) {
              map.set(targetId, {
                userId: targetId,
                name: targetName,
                verified: t.otherUserVerified,
                role: 'Talent Provider'
              });
            }
          });
        }
        this.candidateOptions = Array.from(map.values());
        if (this.candidateOptions.length > 0 && !this.newContractForm.providerUserId) {
          this.newContractForm.providerUserId = this.candidateOptions[0].userId;
        }
      }
    });
  }

  submitCreateContract(): void {
    if (!this.newContractForm.providerUserId || !this.newContractForm.title.trim() || !this.newContractForm.totalAmount || this.creatingContract) return;

    this.creatingContract = true;
    const payload = {
      providerUserId: this.newContractForm.providerUserId,
      title: this.newContractForm.title.trim(),
      totalAmount: this.newContractForm.totalAmount,
      terms: this.newContractForm.terms,
      milestones: [
        {
          title: this.newContractForm.milestoneTitle.trim() || 'Milestone 1: Project Deliverables',
          description: this.newContractForm.terms,
          amount: this.newContractForm.totalAmount
        }
      ]
    };

    this.apiService.createContract(payload).subscribe({
      next: (created) => {
        this.creatingContract = false;
        this.showCreateContractModal = false;
        this.toastService.success('Formal Escrow Contract created successfully! You can now deposit funds into Escrow via Chapa or Telebirr.', 'Contract Created');
        this.loadContracts();
      },
      error: (err) => {
        this.creatingContract = false;
        this.toastService.error('Failed to create contract: ' + (err?.error?.message || 'Server error'));
      }
    });
  }

  payMilestoneDirectWithChapa(milestone: any, contract: any): void {
    this.chapaCheckoutLoading = true;
    this.apiService.initializeChapaCheckout(
      milestone.amount,
      contract.id,
      milestone.id,
      `Escrow deposit for milestone: ${milestone.title}`
    ).subscribe({
      next: (res) => {
        this.chapaCheckoutLoading = false;
        const targetUrl = res?.checkoutUrl || res?.checkout_url;
        if (targetUrl) {
          window.location.href = targetUrl;
        } else {
          this.toastService.info(`Chapa sandbox reference generated: ${res.txRef}`, 'Chapa Gateway');
        }
      },
      error: (err) => {
        this.chapaCheckoutLoading = false;
        this.toastService.error('Could not initialize Chapa payment: ' + (err?.error?.message || 'Network error'));
      }
    });
  }

  openChatWithParty(c: ContractItem): void {
    const targetUserId = this.isSeeker(c) ? c.providerUserId : c.seekerUserId;
    if (!targetUserId) {
      this.router.navigate(['/messages']);
      return;
    }
    this.apiService.createOrGetThread(
      targetUserId,
      c.listingId,
      `Contract: ${c.title}`
    ).subscribe({
      next: (thread) => this.router.navigate(['/messages'], { queryParams: { threadId: thread.id } }),
      error: () => this.router.navigate(['/messages'])
    });
  }

  loadContracts(): void {
    this.apiService.getMyContracts().subscribe({
      next: (data) => {
        this.parsedDeliveryCache.clear();
        this.contracts = data || [];
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  isSeeker(contract: any): boolean {
    const user = this.authService.currentUser;
    return user ? contract.seekerUserId === user.userId : false;
  }

  isProvider(contract: any): boolean {
    const user = this.authService.currentUser;
    return user ? contract.providerUserId === user.userId : false;
  }

  /**
   * Before "Inspect & Release ✓" is approved (milestone status === 'RELEASED'),
   * the seeker can preview and review deliverables in-browser, while raw file downloads
   * remain locked under escrow protection. The provider who authored the files can always
   * download their own uploaded deliverables.
   */
  canDownloadDeliverables(contract: any, milestone: any): boolean {
    if (!milestone) return false;
    if (milestone.status === 'RELEASED') return true;
    if (contract && this.isProvider(contract)) return true;
    return false;
  }

  openFundModal(milestone: any, contract: any): void {
    this.fundingModalMilestone = milestone;
    this.fundingModalContract = contract;
    this.chapaHostedUrl = null;
  }

  testChapaHostedCheckout(): void {
    if (!this.fundingModalMilestone) return;
    this.chapaCheckoutLoading = true;
    this.chapaHostedUrl = null;

    this.apiService.initializeChapaCheckout(
      this.fundingModalMilestone.amount,
      this.fundingModalContract?.id,
      this.fundingModalMilestone.id,
      `Escrow deposit for: ${this.fundingModalMilestone.title}`
    ).subscribe({
      next: (res) => {
        this.chapaCheckoutLoading = false;
        if (res && res.checkout_url) {
          this.chapaHostedUrl = res.checkout_url;
          window.open(res.checkout_url, '_blank');
          this.toastService.info('Opened live Chapa hosted checkout in a new window.', 'Chapa Gateway');
        } else {
          this.toastService.info(`Chapa sandbox reference generated: ${res.txRef}`, 'Chapa Sandbox');
        }
      },
      error: (err) => {
        this.chapaCheckoutLoading = false;
        this.toastService.error('Could not initialize Chapa checkout: ' + (err?.error?.message || 'Network error'));
      }
    });
  }

  confirmFunding(): void {
    if (!this.fundingModalMilestone) return;

    this.processingPayment = true;
    const milestone = this.fundingModalMilestone;
    const contract = this.fundingModalContract;
    const rail = this.selectedRail;

    this.apiService.initializeChapaCheckout(
      milestone.amount,
      contract?.id,
      milestone.id,
      `Escrow deposit for: ${milestone.title}`,
      rail
    ).subscribe({
      next: (res) => {
        this.processingPayment = false;
        this.fundingModalMilestone = null;
        const targetUrl = res?.checkoutUrl || res?.checkout_url;
        if (targetUrl) {
          window.location.href = targetUrl;
        } else {
          const railTitle = this.resolveRailLabel(rail);
          this.toastService.info(`${railTitle} payment reference generated: ${res.txRef}`, 'Escrow Payment');
        }
      },
      error: (err) => {
        this.processingPayment = false;
        this.toastService.error('Could not initialize payment: ' + (err?.error?.message || 'Network error'));
      }
    });
  }

  openDeliverModal(milestone: any, contract: any): void {
    this.deliverModalMilestone = milestone;
    this.deliverModalContract = contract;
    this.deliveryNotes = '';
    this.deliveryLink = '';
    this.deliverableAttachments = [];
    this.micPermissionError = '';
    this.cancelVoiceRecording();
  }

  onAudioFileSelected(event: any): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;
    const file = input.files[0];
    input.value = '';
    this.micPermissionError = '';
    this.uploadSingleDeliverableFile(file, true);
  }

  openViewDeliverablesModal(milestone: any, contract: any): void {
    this.inspectReleaseMilestone = milestone;
    this.inspectReleaseContract = contract;
  }

  getDeliverableDownloadUrl(attachment: any): string {
    const base = this.getDeliverableFileUrl(attachment);
    if (!base) return '';
    return base.includes('?') ? `${base}&download=true` : `${base}?download=true`;
  }

  downloadAllDeliverables(attachments: any[]): void {
    if (!attachments || attachments.length === 0) return;
    this.toastService.info(`Starting download of ${attachments.length} file(s)...`, 'Download Started');
    attachments.forEach((att, idx) => {
      setTimeout(() => {
        const url = this.getDeliverableDownloadUrl(att);
        const a = document.createElement('a');
        a.href = url;
        a.download = att.name || 'deliverable';
        a.target = '_blank';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
      }, idx * 400);
    });
  }

  onDeliverableFilesSelected(event: any): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;

    const files = Array.from(input.files);
    input.value = '';

    for (const file of files) {
      if (file.size > 100 * 1024 * 1024) {
        this.toastService.error(`File "${file.name}" exceeds 100 MB limit.`, 'File Too Large');
        continue;
      }
      this.uploadSingleDeliverableFile(file);
    }
  }

  uploadSingleDeliverableFile(file: File, isVoice = false): void {
    this.uploadingDeliverables = true;
    this.uploadProgressText = `Uploading ${file.name}...`;

    const formData = new FormData();
    formData.append('file', file);
    formData.append('category', 'DELIVERABLE');

    this.apiService.uploadFile(formData).subscribe({
      next: (res) => {
        this.uploadingDeliverables = false;
        this.uploadProgressText = '';
        const detectedCategory = res?.fileType || this.detectFileCategory(file.name);
        this.deliverableAttachments.push({
          name: file.name,
          url: res.fileUrl || res.url,
          signedUrl: res.signedUrl,
          category: detectedCategory,
          size: file.size || res.size || 0,
          type: file.type || res.contentType || ''
        });
        this.toastService.success(`Attached ${file.name} (${this.formatBytes(file.size)})`, 'File Attached');
      },
      error: (err) => {
        this.uploadingDeliverables = false;
        this.uploadProgressText = '';
        this.toastService.error(`Failed to upload "${file.name}": ${err?.error?.message || 'Upload error'}`);
      }
    });
  }

  removeDeliverableAttachment(index: number): void {
    if (index >= 0 && index < this.deliverableAttachments.length) {
      this.deliverableAttachments.splice(index, 1);
    }
  }

  async startVoiceRecording(): Promise<void> {
    this.micPermissionError = '';
    try {
      if (typeof navigator === 'undefined' || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        this.micPermissionError = this.i18n.translate(
          'Live microphone recording is not supported in this browser. Please use "Upload Voice / Audio File" to attach your recording.',
          'ይህ ብሮውዘር የቀጥታ ድምፅ መቅረፅን አይደግፍም። እባክዎ "የተቀረፀ ድምፅ ስቀል" የሚለውን ቁልፍ በመጠቀም የድምፅ ፋይል ያያይዙ።'
        );
        return;
      }

      let stream: MediaStream;
      try {
        stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      } catch (e1: any) {
        try {
          stream = await navigator.mediaDevices.getUserMedia({
            audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false }
          });
        } catch (e2) {
          throw e1;
        }
      }

      this.audioChunks = [];
      const types = ['audio/webm;codecs=opus', 'audio/webm', 'audio/ogg;codecs=opus', 'audio/mp4', 'audio/aac'];
      let selectedMime = '';
      const MR = (window as any).MediaRecorder;
      if (MR && MR.isTypeSupported) {
        for (const t of types) {
          if (MR.isTypeSupported(t)) {
            selectedMime = t;
            break;
          }
        }
      }

      try {
        this.mediaRecorder = selectedMime ? new MR(stream, { mimeType: selectedMime }) : new MR(stream);
      } catch (e) {
        this.mediaRecorder = new MR(stream);
      }

      this.mediaRecorder.ondataavailable = (event: any) => {
        if (event.data && event.data.size > 0) {
          this.audioChunks.push(event.data);
        }
      };

      this.mediaRecorder.onstop = () => {
        const mime = this.mediaRecorder?.mimeType || selectedMime || 'audio/webm';
        const audioBlob = new Blob(this.audioChunks, { type: mime });
        const ext = mime.includes('ogg') ? 'ogg' : (mime.includes('mp4') ? 'm4a' : 'webm');
        const voiceFileName = `voice-note-${Date.now()}.${ext}`;
        const voiceFile = new File([audioBlob], voiceFileName, { type: mime });
        this.uploadSingleDeliverableFile(voiceFile, true);

        try {
          stream.getTracks().forEach((track: any) => track.stop());
        } catch (e) {}
      };

      this.mediaRecorder.start(250);
      this.isRecordingVoice = true;
      this.recordingSeconds = 0;
      if (this.recordingInterval) clearInterval(this.recordingInterval);
      this.recordingInterval = setInterval(() => {
        this.recordingSeconds++;
      }, 1000);

    } catch (err: any) {
      console.warn('Microphone access denied:', err);
      this.isRecordingVoice = false;
      const errName = err?.name || '';
      if (errName === 'NotAllowedError' || errName === 'PermissionDeniedError') {
        this.micPermissionError = this.i18n.translate(
          'Microphone permission was blocked by your browser. Click the Site Settings/Lock icon in your browser URL bar (left of ethiobridge.onrender.com), set Microphone to "Allow", and reload.',
          'የማይክሮፎን ፈቃድ በብሮውዘሩ ተዘግቷል። በአድራሻው (URL) አሞሌ በስተግራ ያለውን የቅንብሮች ምልክት ተጭነው ማይክሮፎንን "Allow" ያድርጉ።'
        );
        this.toastService.error('Microphone blocked by browser. You can also upload an audio file directly.', 'Microphone Blocked');
      } else if (errName === 'NotFoundError' || errName === 'DevicesNotFoundError') {
        this.micPermissionError = this.i18n.translate(
          'No microphone hardware was detected on your computer. Please connect a microphone or use "Upload Voice / Audio File" above to attach a recording.',
          'በኮምፒውተርዎ ላይ ማይክሮፎን አልተገኘም። እባክዎ ማይክሮፎን ያገናኙ ወይም ከላይ ባለው ቁልፍ የድምፅ ፋይል በቀጥታ ይስቀሉ።'
        );
        this.toastService.warning('No microphone found on this device. You can upload an audio file.', 'No Microphone');
      } else {
        this.micPermissionError = this.i18n.translate(
          'Could not access microphone: ' + (err.message || errName) + '. You can attach an audio file directly using the button above.',
          'ማይክሮፎን ማግኘት አልተቻለም። ከላይ ባለው ቁልፍ የድምፅ ፋይል በቀጥታ ማያያዝ ይችላሉ።'
        );
        this.toastService.error('Could not access microphone. You can upload an audio file directly.', 'Voice Note');
      }
    }
  }

  stopVoiceRecording(): void {
    if (this.mediaRecorder && this.mediaRecorder.state !== 'inactive') {
      this.mediaRecorder.stop();
    }
    this.isRecordingVoice = false;
    if (this.recordingInterval) {
      clearInterval(this.recordingInterval);
      this.recordingInterval = null;
    }
  }

  cancelVoiceRecording(): void {
    if (this.mediaRecorder && this.mediaRecorder.state !== 'inactive') {
      try {
        if (this.mediaRecorder.stream) {
          this.mediaRecorder.stream.getTracks().forEach((track: any) => track.stop());
        }
      } catch (e) {}
      this.mediaRecorder.stop();
    }
    this.audioChunks = [];
    this.isRecordingVoice = false;
    if (this.recordingInterval) {
      clearInterval(this.recordingInterval);
      this.recordingInterval = null;
    }
  }

  formatRecordingTime(seconds: number): string {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
  }

  detectFileCategory(filename: string): string {
    const ext = filename.split('.').pop()?.toLowerCase() || '';
    if (['jpg', 'jpeg', 'png', 'webp', 'gif', 'svg', 'bmp'].includes(ext)) return 'IMAGE';
    const lowerName = (filename || '').toLowerCase();
    if (lowerName.startsWith('voice-note') || ['mp3', 'wav', 'ogg', 'm4a', 'aac', 'flac', 'weba'].includes(ext)) return 'AUDIO';
    if (['mp4', 'webm', 'mov', 'mkv', 'avi', '3gp'].includes(ext)) return 'VIDEO';
    if (ext === 'pdf') return 'PDF';
    if (['doc', 'docx', 'txt', 'csv', 'xlsx', 'xls', 'ppt', 'pptx', 'rtf', 'md',
         'json', 'xml', 'yml', 'yaml', 'html', 'htm', 'css', 'js', 'ts', 'java', 'py', 'sql', 'log', 'properties'].includes(ext)) {
      return 'DOCUMENT';
    }
    if (['exe', 'apk', 'bin', 'msi', 'dmg', 'jar'].includes(ext)) return 'EXECUTABLE';
    if (['zip', 'rar', '7z', 'tar', 'gz', 'tgz'].includes(ext)) return 'ARCHIVE';
    return 'FILE';
  }

  getFileIcon(category: string, filename = ''): string {
    switch (category) {
      case 'IMAGE': return '🖼️';
      case 'VIDEO': return '🎥';
      case 'AUDIO': return '🎙️';
      case 'PDF': return '📄';
      case 'DOCUMENT': return '📝';
      case 'EXECUTABLE': return '💻';
      case 'ARCHIVE': return '📦';
      default: return '📎';
    }
  }

  formatBytes(bytes: number): string {
    if (!bytes || bytes <= 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
  }

  parseDeliveryNotes(notes: string | null | undefined): { notes: string; link: string; attachments: any[] } {
    if (!notes) return { notes: '', link: '', attachments: [] };

    const cached = this.parsedDeliveryCache.get(notes);
    if (cached) return cached;

    const validCategories = new Set(['IMAGE', 'VIDEO', 'AUDIO', 'PDF', 'DOCUMENT', 'EXECUTABLE', 'ARCHIVE']);
    const normalizeAttachments = (atts: any[]): any[] => {
      if (!Array.isArray(atts)) return [];
      return atts.map(att => ({
        ...att,
        category: validCategories.has(att?.category)
          ? att.category
          : this.detectFileCategory(att?.name || att?.url || '')
      }));
    };

    let result: { notes: string; link: string; attachments: any[] } | null = null;

    const payloadMatch = notes.match(/__DELIVERY_PAYLOAD__([\s\S]*?)__END_DELIVERY_PAYLOAD__/);
    if (payloadMatch && payloadMatch[1]) {
      try {
        const parsed = JSON.parse(payloadMatch[1]);
        result = {
          notes: parsed.notes || '',
          link: parsed.link || '',
          attachments: normalizeAttachments(parsed.attachments)
        };
      } catch (e) {}
    }

    if (!result && notes.trim().startsWith('{') && notes.trim().endsWith('}')) {
      try {
        const parsed = JSON.parse(notes.trim());
        if (parsed.notes !== undefined || parsed.attachments !== undefined) {
          result = {
            notes: parsed.notes || '',
            link: parsed.link || '',
            attachments: normalizeAttachments(parsed.attachments)
          };
        }
      } catch (e) {}
    }

    if (!result) {
      let cleanNotes = notes;
      let link = '';
      const linkMatch = cleanNotes.match(/🔗 Deliverable URL(?: \/ Repository)?:?\s*(\S+)/);
      if (linkMatch) {
        link = linkMatch[1];
        cleanNotes = cleanNotes.replace(/🔗 Deliverable URL(?: \/ Repository)?:?\s*\S+/, '').trim();
      }
      result = {
        notes: cleanNotes,
        link: link,
        attachments: []
      };
    }

    this.parsedDeliveryCache.set(notes, result);
    return result;
  }

  private extractStoredFilename(attachment: any): string {
    const raw = (attachment?.url || attachment?.signedUrl || '').split('?')[0];
    if (!raw) return '';
    const idx = raw.lastIndexOf('/');
    return idx >= 0 ? raw.substring(idx + 1) : raw;
  }

  private revokeViewerBlobUrl(): void {
    if (this.viewerBlobObjectUrl) {
      URL.revokeObjectURL(this.viewerBlobObjectUrl);
      this.viewerBlobObjectUrl = null;
    }
  }

  openFileViewer(attachment: any, contract: any, milestone: any): void {
    this.revokeViewerBlobUrl();
    this.viewerAttachment = attachment;
    this.viewerCanDownload = this.canDownloadDeliverables(contract, milestone);
    this.viewerLoading = true;
    this.viewerError = '';
    this.viewerData = null;
    this.viewerPdfSafeUrl = null;
    this.viewerArchiveEntryName = null;
    this.viewerArchiveEntryText = '';

    const storedFilename = this.extractStoredFilename(attachment);
    if (!storedFilename) {
      this.viewerLoading = false;
      this.viewerError = 'Unable to resolve deliverable file path.';
      return;
    }

    const isPdf = attachment?.category === 'PDF' || (attachment?.name || '').toLowerCase().endsWith('.pdf');
    if (isPdf) {
      this.apiService.inspectDeliverableFile(storedFilename).subscribe({
        next: (meta) => {
          this.viewerData = meta;
        },
        error: () => {}
      });
      this.apiService.fetchDeliverableBlob(storedFilename).subscribe({
        next: (blob) => {
          const pdfBlob = new Blob([blob], { type: 'application/pdf' });
          this.viewerBlobObjectUrl = URL.createObjectURL(pdfBlob);
          const hashParams = this.viewerCanDownload ? '#navpanes=0' : '#toolbar=0&navpanes=0';
          this.viewerPdfSafeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.viewerBlobObjectUrl + hashParams);
          this.viewerLoading = false;
        },
        error: (err) => {
          this.viewerLoading = false;
          this.viewerError = err?.error?.message || 'Could not load PDF preview.';
        }
      });
      return;
    }

    this.apiService.inspectDeliverableFile(storedFilename).subscribe({
      next: (data) => {
        this.viewerData = data;
        this.viewerLoading = false;
      },
      error: (err) => {
        this.viewerLoading = false;
        this.viewerError = err?.error?.message || 'Could not load file inspection preview.';
      }
    });
  }

  inspectArchiveEntry(entryName: string): void {
    if (!this.viewerAttachment) return;
    const storedFilename = this.extractStoredFilename(this.viewerAttachment);
    if (!storedFilename) return;
    this.viewerLoading = true;
    this.apiService.inspectDeliverableFile(storedFilename, entryName).subscribe({
      next: (data) => {
        this.viewerLoading = false;
        this.viewerArchiveEntryName = entryName;
        this.viewerArchiveEntryText = data?.textContent || '(Empty file)';
      },
      error: (err) => {
        this.viewerLoading = false;
        this.toastService.error(err?.error?.message || 'Cannot preview selected archive entry.');
      }
    });
  }

  backToArchiveTree(): void {
    this.viewerArchiveEntryName = null;
    this.viewerArchiveEntryText = '';
  }

  closeFileViewer(): void {
    this.revokeViewerBlobUrl();
    this.viewerAttachment = null;
    this.viewerData = null;
    this.viewerPdfSafeUrl = null;
    this.viewerError = '';
    this.viewerArchiveEntryName = null;
    this.viewerArchiveEntryText = '';
  }

  getDeliverableFileUrl(attachment: any): string {
    if (!attachment) return '';
    if (attachment._fallbackBlobUrl) {
      return attachment._fallbackBlobUrl;
    }
    const raw = attachment.signedUrl || attachment.url || '';
    if (!raw) return '';
    if (raw.startsWith('http://') || raw.startsWith('https://')) {
      return raw;
    }
    const origin = environment.apiUrl.replace(/\/api\/v1\/?$/, '');
    if (raw.startsWith('/')) {
      return `${origin}${raw}`;
    }
    return `${environment.apiUrl}/${raw}`;
  }

  onDeliverableMediaError(attachment: any): void {
    if (!attachment || attachment._triedAuthFallback) {
      if (attachment) attachment._unavailable = true;
      return;
    }
    attachment._triedAuthFallback = true;
    const storedFilename = this.extractStoredFilename(attachment);
    if (!storedFilename) {
      attachment._unavailable = true;
      return;
    }
    this.apiService.fetchDeliverableBlob(storedFilename).subscribe({
      next: (blob) => {
        const objUrl = URL.createObjectURL(blob);
        this.createdObjectUrls.push(objUrl);
        attachment._fallbackBlobUrl = objUrl;
        attachment._unavailable = false;
        if (this.previewImageAttachment === attachment) {
          this.previewImageUrl = objUrl;
        }
      },
      error: () => {
        attachment._unavailable = true;
      }
    });
  }

  openImagePreview(attachmentOrUrl: any, canDownload = false): void {
    if (typeof attachmentOrUrl === 'string') {
      this.previewImageAttachment = null;
      this.previewImageUrl = attachmentOrUrl;
    } else {
      this.previewImageAttachment = attachmentOrUrl;
      this.previewImageUrl = this.getDeliverableFileUrl(attachmentOrUrl);
      if (attachmentOrUrl?._unavailable && !attachmentOrUrl?._triedAuthFallback) {
        this.onDeliverableMediaError(attachmentOrUrl);
      }
    }
    this.previewImageCanDownload = canDownload;
  }

  onPreviewImageError(): void {
    if (this.previewImageAttachment) {
      this.onDeliverableMediaError(this.previewImageAttachment);
    }
  }

  closeImagePreview(): void {
    this.previewImageUrl = null;
    this.previewImageAttachment = null;
    this.previewImageCanDownload = false;
  }

  confirmDelivery(): void {
    if (!this.deliverModalMilestone || (!this.deliveryNotes.trim() && this.deliverableAttachments.length === 0)) return;
    this.submittingDelivery = true;

    const payload = {
      notes: this.deliveryNotes.trim(),
      link: this.deliveryLink.trim(),
      attachments: this.deliverableAttachments.map(a => ({
        name: a.name,
        url: a.url,
        signedUrl: a.signedUrl || a.url,
        category: a.category,
        size: a.size,
        type: a.type
      }))
    };

    let fullNotes = `__DELIVERY_PAYLOAD__${JSON.stringify(payload)}__END_DELIVERY_PAYLOAD__\n\n${this.deliveryNotes.trim()}`;
    if (this.deliveryLink.trim()) {
      fullNotes += `\n\n🔗 Deliverable URL / Repository: ${this.deliveryLink.trim()}`;
    }
    if (this.deliverableAttachments.length > 0) {
      fullNotes += `\n\n📦 ${this.deliverableAttachments.length} file(s) attached: ${this.deliverableAttachments.map(a => a.name).join(', ')}`;
    }

    this.apiService.deliverMilestone(this.deliverModalMilestone.id, fullNotes).subscribe({
      next: (updated) => {
        this.deliverModalMilestone.status = updated.status;
        this.deliverModalMilestone.deliveredAt = updated.deliveredAt;
        this.deliverModalMilestone.deliveryNotes = updated.deliveryNotes;
        this.submittingDelivery = false;
        this.deliverableAttachments = [];
        this.toastService.success(
          'Deliverable submitted successfully! Seeker has been notified to inspect and release escrow payout.',
          'Work Submitted'
        );
        this.deliverModalMilestone = null;
        this.loadContracts();
      },
      error: (err) => {
        this.submittingDelivery = false;
        this.toastService.error(
          err?.error?.message || 'Failed to submit deliverable. Ensure milestone is funded in escrow.',
          'Delivery Failed'
        );
      }
    });
  }

  openInspectReleaseModal(milestone: any, contract: any): void {
    this.inspectReleaseMilestone = milestone;
    this.inspectReleaseContract = contract;
  }

  confirmRelease(): void {
    if (!this.inspectReleaseMilestone) return;
    this.releasingPayout = true;

    this.apiService.releaseMilestone(this.inspectReleaseMilestone.id).subscribe({
      next: (updated) => {
        this.inspectReleaseMilestone.status = updated.status;
        this.inspectReleaseMilestone.releasedAt = updated.releasedAt;
        this.inspectReleaseMilestone.platformFeePercent = updated.platformFeePercent;
        this.inspectReleaseMilestone.platformFeeAmount = updated.platformFeeAmount;
        this.inspectReleaseMilestone.netPayoutAmount = updated.netPayoutAmount;
        this.releasingPayout = false;
        this.toastService.success(
          `Escrow payout released successfully! Net ${updated.netPayoutAmount || (this.inspectReleaseMilestone.amount * 0.90)} ETB transferred to provider (10% platform fee retained).`,
          'Payout Released'
        );
        this.inspectReleaseMilestone = null;
        this.loadContracts();
      },
      error: (err) => {
        this.releasingPayout = false;
        this.toastService.error(err?.error?.message || 'Failed to release payout.');
      }
    });
  }

  openRevisionModal(milestone: any, contract: any): void {
    this.inspectReleaseMilestone = null;
    this.revisionModalMilestone = milestone;
    this.revisionModalContract = contract;
    this.revisionReason = '';
  }

  confirmRevision(): void {
    if (!this.revisionModalMilestone || !this.revisionReason.trim()) return;
    this.submittingRevision = true;

    this.apiService.requestMilestoneRevision(this.revisionModalMilestone.id, this.revisionReason.trim()).subscribe({
      next: (updated) => {
        this.revisionModalMilestone.status = updated.status;
        this.revisionModalMilestone.deliveryNotes = updated.deliveryNotes;
        this.submittingRevision = false;
        this.toastService.info(
          'Revision request sent to provider. Escrow funds remain safely locked until revised deliverables are submitted.',
          'Revision Requested'
        );
        this.revisionModalMilestone = null;
        this.loadContracts();
      },
      error: (err) => {
        this.submittingRevision = false;
        this.toastService.error(err?.error?.message || 'Failed to request revision.');
      }
    });
  }

  releaseFunds(milestone: any): void {
    const fee = (milestone.amount * 0.10).toFixed(2);
    const net = (milestone.amount * 0.90).toFixed(2);
    const promptMsg = `Release escrow payout of ${milestone.amount} ETB to the provider?\n\n- Gross Escrow: ${milestone.amount} ETB\n- 10% Platform Service Fee: ${fee} ETB\n- Net Payout Transferred: ${net} ETB\n\nProceed with release?`;

    if (!confirm(promptMsg)) {
      return;
    }

    this.apiService.releaseMilestone(milestone.id).subscribe({
      next: (updated) => {
        milestone.status = updated.status;
        milestone.releasedAt = updated.releasedAt;
        milestone.platformFeePercent = updated.platformFeePercent;
        milestone.platformFeeAmount = updated.platformFeeAmount;
        milestone.netPayoutAmount = updated.netPayoutAmount;
        this.loadContracts();
      }
    });
  }

  openDisputeModal(contract: any): void {
    this.disputeModalContract = contract;
    this.disputeDetails = '';
    this.disputeEvidenceUrl = '';
    this.uploadedEvidenceFilename = null;
    this.uploadingEvidence = false;
  }

  onDisputeEvidenceFileSelected(event: any): void {
    const file = event.target.files?.[0];
    if (!file) return;

    if (file.size > 5 * 1024 * 1024) {
      this.toastService.error('Evidence file exceeds maximum size of 5 MB.');
      return;
    }

    this.uploadingEvidence = true;
    const formData = new FormData();
    formData.append('file', file);
    formData.append('category', 'DISPUTE_EVIDENCE');

    this.apiService.uploadFile(formData).subscribe({
      next: (res: any) => {
        this.uploadingEvidence = false;
        this.uploadedEvidenceFilename = file.name;
        this.disputeEvidenceUrl = res.signedUrl || res.fileUrl;
        this.toastService.success('Evidence file uploaded and attached securely.', 'File Attached');
      },
      error: (err) => {
        this.uploadingEvidence = false;
        this.toastService.error('Failed to upload evidence file: ' + (err?.error?.message || 'Upload error'));
      }
    });
  }

  submitDispute(): void {
    if (!this.disputeModalContract || !this.disputeDetails.trim()) return;

    this.apiService.raiseDispute(this.disputeModalContract.id, this.disputeReason, this.disputeDetails, this.disputeEvidenceUrl).subscribe({
      next: () => {
        this.disputeModalContract.status = 'DISPUTED';
        this.disputeModalContract = null;
        this.toastService.info('Dispute submitted successfully with supporting evidence. Our legal arbitration desk will review the milestone evidence.', 'Dispute Opened');
      }
    });
  }

  canDeleteContract(contract: any): boolean {
    const ms = contract?.milestones || [];
    return ms.length === 0 || ms.every((m: any) => m.status === 'PENDING');
  }

  deleteContract(contract: any): void {
    if (!contract?.id || !confirm('Delete this unfunded contract?')) return;
    this.apiService.deleteContract(contract.id).subscribe({
      next: () => {
        this.contracts = this.contracts.filter(c => c.id !== contract.id);
        this.toastService.success(this.i18n.translate('Contract deleted.', 'ውሉ ተሰርዟል።'));
      },
      error: (err) => {
        this.toastService.error(err?.error?.message || this.i18n.translate('Could not delete contract.', 'ውሉን መሰረዝ አልተቻለም።'));
      }
    });
  }

  openReviewModal(contract: any): void {
    this.reviewModalContract = contract;
    this.reviewRating = 5;
    this.reviewComment = '';
  }

  submitContractReview(): void {
    if (!this.reviewModalContract) return;
    this.submittingReview = true;
    this.apiService.reviewContract(this.reviewModalContract.id, this.reviewRating, this.reviewComment.trim()).subscribe({
      next: () => {
        this.submittingReview = false;
        this.reviewModalContract = null;
        this.toastService.success('Verified review recorded for this completed engagement.');
      },
      error: (err) => {
        this.submittingReview = false;
        this.toastService.error(err?.error?.message || 'Could not submit review.');
      }
    });
  }
}
