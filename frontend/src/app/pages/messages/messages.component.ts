import { VideoCallModalComponent } from '../../components/video-call-modal/video-call-modal.component';
import { Component, OnInit, OnDestroy, ViewChild, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { ToastService } from '../../services/toast.service';
import { RealtimeService } from '../../services/realtime.service';

@Component({
  selector: 'app-messages',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, VideoCallModalComponent],
  template: `
    <div class="container messages-page">
      <div class="messages-header">
        <div>
          <h2>{{ i18n.t('messages.inbox') }}</h2>
          <p class="subtitle">{{ i18n.translate('Direct, end-to-end messaging between talent seekers and verified professionals in Ethiopia.', 'በኢትዮጵያ ውስጥ ባሉ አሰሪዎች እና በተረጋገጡ ባለሙያዎች መካከል የሚደረግ ቀጥተኛ መልዕክት።') }}</p>
        </div>
      </div>

      <div class="messaging-card">
        <!-- Thread Sidebar -->
        <aside class="threads-sidebar">
          <div class="threads-header">
            <div class="threads-header-row">
              <h4>{{ i18n.translate('Conversations', 'የውይይት መዝገብ') }} ({{ filteredThreads.length }})</h4>
              <div class="threads-header-actions">
                <button
                  type="button"
                  class="btn-icon-pill"
                  [class.active]="threadSelectionMode"
                  (click)="toggleThreadSelectionMode()"
                  [title]="i18n.translate('Select conversations to copy or delete', 'ውይይቶችን ለመቅዳት ወይም ለማጥፋት ይምረጡ')">
                  ☑️ {{ threadSelectionMode ? i18n.translate('Done', 'ጨርስ') : i18n.translate('Select', 'ምረጥ') }}
                </button>
                <button type="button" class="btn btn-primary btn-xs" (click)="showNewChatModal = true" [title]="i18n.translate('New Message by Email', 'በኢሜይል አዲስ መልእክት')">
                  + {{ i18n.translate('New Chat', 'አዲስ ውይይት') }}
                </button>
              </div>
            </div>

            <div class="thread-search-box" *ngIf="threads.length > 0">
              <span class="search-icon">🔍</span>
              <input
                type="text"
                [(ngModel)]="threadSearchQuery"
                [placeholder]="i18n.translate('Search users or messages...', 'ተጠቃሚዎችን ወይም መልዕክቶችን ይፈልጉ...')"
                class="thread-search-input" />
              <button
                *ngIf="threadSearchQuery"
                type="button"
                class="thread-search-clear"
                (click)="threadSearchQuery = ''"
                [title]="i18n.translate('Clear search', 'ፍለጋን አጽዳ')">✕</button>
            </div>
          </div>

          <!-- Bulk Sidebar Selection Bar -->
          <div *ngIf="threadSelectionMode || selectedThreadIds.size > 0" class="sidebar-selection-bar">
            <div class="sel-bar-top">
              <span class="sel-count">{{ selectedThreadIds.size }} {{ i18n.translate('selected', 'ተመርጠዋል') }}</span>
              <button type="button" class="btn-link-sm" (click)="toggleSelectAllThreads()">
                {{ areAllFilteredThreadsSelected ? i18n.translate('Clear all', 'ሁሉንም አጽዳ') : i18n.translate('Select all', 'ሁሉንም ምረጥ') }}
              </button>
            </div>
            <div class="sel-bar-actions" *ngIf="selectedThreadIds.size > 0">
              <button type="button" class="sel-chip" (click)="copySelectedThreadsInfo()" [title]="i18n.translate('Copy selected user details', 'የተመረጡ ተጠቃሚዎችን መረጃ ቅዳ')">
                📋 {{ i18n.translate('Copy', 'ቅዳ') }}
              </button>
              <button type="button" class="sel-chip" (click)="markSelectedThreadsRead(true)" [title]="i18n.translate('Mark selected as read', 'እንደተነበበ ምልክት አድርግ')">
                ✓ {{ i18n.translate('Read', 'ተነቧል') }}
              </button>
              <button type="button" class="sel-chip" (click)="markSelectedThreadsRead(false)" [title]="i18n.translate('Mark selected as unread', 'እንዳልተነበበ ምልክት አድርግ')">
                ● {{ i18n.translate('Unread', 'ያልተነበበ') }}
              </button>
              <button type="button" class="sel-chip sel-chip-danger" (click)="promptDeleteSelectedThreads()" [title]="i18n.translate('Delete selected conversations', 'የተመረጡ ውይይቶችን አጥፋ')">
                🗑️ {{ i18n.translate('Delete', 'አጥፋ') }}
              </button>
            </div>
          </div>

          <div *ngIf="loadingThreads" class="loading-state">{{ i18n.translate('Loading chats...', 'መልዕክቶችን በመጫን ላይ...') }}</div>
          <div *ngIf="!loadingThreads && threads.length === 0" class="empty-threads">
            <p>{{ i18n.translate('No active conversations yet.', 'እስካሁን ምንም ንቁ ውይይት የለም።') }}</p>
            <small>{{ i18n.translate('Browse listings or candidate profiles to initiate a message thread.', 'መልዕክት ለመጀመር ስራዎችን ወይም የባለሙያዎችን መገለጫ ያስሱ።') }}</small>
          </div>
          <div *ngIf="!loadingThreads && threads.length > 0 && filteredThreads.length === 0" class="empty-threads">
            <p>{{ i18n.translate('No matching conversations.', 'ተመሳሳይ ውይይት አልተገኘም።') }}</p>
          </div>

          <div class="thread-list">
            <div *ngFor="let t of filteredThreads"
                 class="thread-item"
                 [class.active]="selectedThread?.id === t.id"
                 [class.thread-selected]="isThreadSelected(t.id)"
                 (click)="onThreadRowClick(t)">
              <input
                *ngIf="threadSelectionMode || selectedThreadIds.size > 0"
                type="checkbox"
                class="thread-checkbox"
                [checked]="isThreadSelected(t.id)"
                (click)="$event.stopPropagation(); toggleThreadSelection(t.id)"
                [aria-label]="'Select conversation with ' + t.otherUserName" />
              <div class="avatar-col">
                <div class="avatar">{{ (t.otherUserName || '?').charAt(0).toUpperCase() }}</div>
              </div>
              <div class="info-col">
                <div class="name-row">
                  <span class="user-name">
                    {{ t.otherUserName }}
                    <span *ngIf="t.otherUserVerified" class="verified-badge" [title]="i18n.translate('Verified by National ID', 'በብሔራዊ መታወቂያ የተረጋገጠ')">✓</span>
                  </span>
                  <span class="time-meta">{{ t.lastMessageAt | date:'shortTime' }}</span>
                </div>
                <div class="subject-line">{{ t.subject }}</div>
                <div class="preview-line">{{ formatThreadPreview(t.lastMessageContent) || i18n.translate('No messages yet', 'ምንም መልዕክት የለም') }}</div>
              </div>
              <div *ngIf="t.unreadCount > 0" class="unread-badge">{{ t.unreadCount }}</div>
            </div>
          </div>
        </aside>

        <!-- Chat Conversation Area -->
        <main class="chat-main">
          <ng-container *ngIf="selectedThread; else noThreadSelected">
            <div class="chat-header">
              <div class="chat-header-top">
                <div class="chat-partner">
                  <div class="avatar-lg">{{ (selectedThread.otherUserName || '?').charAt(0).toUpperCase() }}</div>
                  <div class="partner-meta">
                    <div class="partner-title-row">
                      <h3>{{ selectedThread.otherUserName }}</h3>
                      <span *ngIf="selectedThread.otherUserVerified" class="verified-tag">
                        ✓ {{ i18n.translate('Verified Ethiopian Talent', 'የተረጋገጠ የኢትዮጵያ ባለሙያ') }}
                      </span>
                      <button
                        type="button"
                        class="copy-contact-pill"
                        (click)="copyUserContact(selectedThread)"
                        [title]="i18n.translate('Copy user name & email', 'የተጠቃሚውን ስም እና ኢሜይል ቅዳ')">
                        📋 {{ selectedThread.otherUserEmail || i18n.translate('Copy Contact', 'መረጃ ቅዳ') }}
                      </button>
                    </div>
                    <p class="chat-subject">{{ selectedThread.subject }}</p>
                  </div>
                </div>

                <button
                  type="button"
                  (click)="openReportModal()"
                  class="action-btn action-report report-corner-btn"
                  [title]="i18n.translate('Report participant for scam, fraud, or violations', 'ተጠቃሚውን ሪፖርት ያድርጉ')">
                  <span>🚩</span>
                  <span>{{ i18n.translate('Report User', 'ሪፖርት') }}</span>
                </button>
              </div>

              <div class="chat-actions-horizontal">
                <button
                  type="button"
                  (click)="startVideoInterview()"
                  class="action-btn action-video">
                  <span>🎥</span>
                  <span>{{ i18n.translate('Video Interview', 'የቪዲዮ ቃለ-መጠይቅ') }}</span>
                </button>
                <button
                  type="button"
                  (click)="openOfferModal()"
                  class="action-btn action-offer">
                  <span>📄</span>
                  <span>{{ i18n.translate('Send Job Offer / Contract', 'የስራ ውል ላክ') }}</span>
                </button>
                <a *ngIf="selectedThread.listingId" [routerLink]="['/listings', selectedThread.listingId]" class="action-btn action-ghost">
                  <span>📋</span>
                  <span>{{ i18n.translate('View Associated Listing', 'የተያያዘውን ስራ ይመልከቱ') }}</span>
                </a>
                <a [routerLink]="['/contracts']" class="action-btn action-ghost">
                  <span>💳</span>
                  <span>{{ i18n.translate('Escrow Contracts', 'የእስክሮው ውሎች') }}</span>
                </a>

                <div class="chat-more-menu-wrap">
                  <div *ngIf="showChatMoreMenu" class="chat-menu-backdrop" (click)="showChatMoreMenu = false"></div>
                  <button
                    type="button"
                    (click)="showChatMoreMenu = !showChatMoreMenu"
                    class="action-btn action-ghost btn-kebab"
                    [class.action-selected]="showChatMoreMenu || messageSelectionMode"
                    [title]="i18n.translate('More chat actions', 'ተጨማሪ የውይይት አማራጮች')"
                    aria-label="More chat actions">
                    ⋮
                  </button>

                  <div *ngIf="showChatMoreMenu" class="chat-more-dropdown">
                    <button
                      type="button"
                      class="chat-more-item"
                      (click)="toggleMessageSelectionMode(); showChatMoreMenu = false">
                      <span>☑️</span>
                      <span>{{ messageSelectionMode ? i18n.translate('Done Selecting', 'መምረጥ ጨርስ') : i18n.translate('Select Messages', 'መልዕክቶችን ምረጥ') }}</span>
                    </button>
                    <button
                      type="button"
                      class="chat-more-item"
                      [disabled]="messages.length === 0"
                      (click)="promptClearCurrentThread(); showChatMoreMenu = false">
                      <span>🧹</span>
                      <span>{{ i18n.translate('Clear Chat', 'ውይይት አጽዳ') }}</span>
                    </button>
                    <button
                      type="button"
                      class="chat-more-item chat-more-danger"
                      (click)="promptDeleteSingleThread(selectedThread); showChatMoreMenu = false">
                      <span>🗑️</span>
                      <span>{{ i18n.translate('Delete Chat', 'ውይይት አጥፋ') }}</span>
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <!-- Message Selection Action Toolbar -->
            <div *ngIf="messageSelectionMode || selectedMessageIds.size > 0" class="message-selection-bar">
              <div class="msg-sel-left">
                <span class="sel-count">{{ selectedMessageIds.size }} {{ i18n.translate('selected', 'ተመርጠዋል') }}</span>
                <button type="button" class="btn-link-sm" (click)="toggleSelectAllMessages()">
                  {{ areAllMessagesSelected ? i18n.translate('Deselect all', 'ሁሉንም ተው') : i18n.translate('Select all', 'ሁሉንም ምረጥ') }}
                </button>
              </div>
              <div class="msg-sel-actions">
                <button type="button" class="sel-chip" [disabled]="selectedMessageIds.size === 0" (click)="copySelectedMessages()">
                  📋 {{ i18n.translate('Copy', 'ቅዳ') }}
                </button>
                <button type="button" class="sel-chip" [disabled]="selectedTranslatableMessages.length === 0" (click)="translateSelectedMessages()">
                  🌐 {{ i18n.translate('Translate', 'ተርጉም') }}
                </button>
                <button type="button" class="sel-chip" *ngIf="selectedMessageIds.size === 1" (click)="replyToSelectedMessage()">
                  ↩️ {{ i18n.translate('Reply', 'መልስ') }}
                </button>
                <button type="button" class="sel-chip" *ngIf="selectedSingleEditableMessage" (click)="startEditingMessage(selectedSingleEditableMessage)">
                  ✏️ {{ i18n.translate('Edit', 'አርትዕ') }}
                </button>
                <button type="button" class="sel-chip sel-chip-danger" [disabled]="selectedMessageIds.size === 0" (click)="promptDeleteSelectedMessages()">
                  🗑️ {{ i18n.translate('Delete', 'አጥፋ') }}
                </button>
                <button type="button" class="sel-chip" (click)="clearMessageSelection()">
                  ✕ {{ i18n.translate('Cancel', 'ተው') }}
                </button>
              </div>
            </div>

            <!-- Messages Stream -->
            <div class="messages-stream" #scrollContainer>
              <div *ngFor="let m of messages"
                   class="message-bubble-wrapper"
                   [class.outgoing]="isMyMessage(m)"
                   [class.selectable]="messageSelectionMode"
                   (click)="messageSelectionMode ? toggleMessageSelection(m.id) : null">
                <input
                  *ngIf="messageSelectionMode || selectedMessageIds.size > 0"
                  type="checkbox"
                  class="msg-checkbox"
                  [checked]="isMessageSelected(m.id)"
                  (click)="$event.stopPropagation(); toggleMessageSelection(m.id)"
                  [aria-label]="'Select message'" />

                <div class="message-bubble"
                     [class.bubble-out]="isMyMessage(m)"
                     [class.bubble-selected]="isMessageSelected(m.id)">
                  <!-- Contract Offer Interactive Card -->
                  <div *ngIf="isContractOffer(m)" class="contract-offer-card">
                    <div class="offer-card-header">
                      <span class="offer-badge">📜 {{ i18n.translate('Official Escrow Job Offer', 'ይፋዊ የእስክሮው ስራ ውል') }}</span>
                      <span class="offer-amount">{{ getOfferData(m)?.amount | number:'1.2-2' }} ETB</span>
                    </div>
                    <h4 class="offer-title">{{ getOfferData(m)?.title }}</h4>
                    <p class="offer-desc">{{ getOfferPlainContent(m) }}</p>
                    <div class="offer-actions">
                      <a routerLink="/contracts" class="btn btn-primary btn-sm" (click)="$event.stopPropagation()">
                        💳 {{ i18n.translate('View & Fund via Chapa', 'በቻፓ ይመልከቱ እና ይክፈሉ') }}
                      </a>
                    </div>
                  </div>

                  <!-- Video Call Interactive Card -->
                  <div *ngIf="isVideoInvite(m)" class="video-call-card">
                    <div class="video-card-top">
                      <span class="video-card-badge">🎥 {{ i18n.translate('Live 1-on-1 Video Interview', 'የቀጥታ ቪዲዮ ቃለ-መጠይቅ') }}</span>
                      <span class="video-status-dot">● {{ i18n.translate('READY', 'ዝግጁ') }}</span>
                    </div>
                    <p class="video-card-text">
                      {{ isMyMessage(m) ? i18n.translate('You started a video interview. Candidate can join below.', 'የቪዲዮ ቃለ-መጠይቅ ጀምረዋል። እጩው ከታች መቀላቀል ይችላል።') : i18n.translate('The employer started a video interview session for you.', 'አሰሪው የቪዲዮ ቃለ-መጠይቅ ጀምሮልዎታል።') }}
                    </p>
                    <button type="button"
                            (click)="$event.stopPropagation(); openVideoRoom(extractMeetingUrl(m.content))"
                            class="btn-join-call">
                      🎥 {{ i18n.translate('Enter Video Interview Room', 'ወደ ቪዲዮ ቃለ-መጠይቁ ግባ') }}
                    </button>
                  </div>

                  <div *ngIf="!isContractOffer(m) && !isVideoInvite(m)" class="bubble-content">
                    <div class="bubble-text">{{ m.content }}</div>
                    <div *ngIf="translatedMessages[m.id]" class="translated-bubble-line">
                      🌐 {{ translatedMessages[m.id] }}
                    </div>
                  </div>
                  <div class="bubble-meta" (click)="$event.stopPropagation()">
                    <span>{{ m.createdAt | date:'shortTime' }}</span>
                    <span *ngIf="m.editedAt" class="edited-tag">({{ i18n.translate('edited', 'ተስተካክሏል') }})</span>
                    <button type="button"
                            class="bubble-micro-btn"
                            (click)="enterSelectWith(m.id)"
                            [title]="i18n.translate('Select message', 'መልዕክት ምረጥ')">
                      ☑️
                    </button>
                    <button type="button"
                            class="bubble-micro-btn"
                            (click)="copyMessage(m)"
                            [title]="i18n.translate('Copy message', 'መልዕክት ቅዳ')">
                      📋
                    </button>
                    <button type="button"
                            class="bubble-micro-btn"
                            (click)="setReplyTo(m)"
                            [title]="i18n.translate('Reply', 'መልስ')">
                      ↩
                    </button>
                    <button *ngIf="canEditMessage(m)"
                            type="button"
                            class="bubble-micro-btn"
                            (click)="startEditingMessage(m)"
                            [title]="i18n.translate('Edit message', 'መልዕክት አርትዕ')">
                      ✏️
                    </button>
                    <button *ngIf="!isContractOffer(m) && !isVideoInvite(m) && m.content"
                            type="button"
                            class="bubble-micro-btn"
                            (click)="translateBubble(m)"
                            [title]="i18n.translate('Translate message', 'መልዕክት ተርጉም')">
                      {{ translatingId === m.id ? '...' : '🌐' }}
                    </button>
                    <button type="button"
                            class="bubble-micro-btn"
                            (click)="promptDeleteSingleMessage(m)"
                            [title]="i18n.translate('Delete message', 'መልዕክት አጥፋ')">
                      🗑️
                    </button>
                    <span *ngIf="isMyMessage(m)" class="read-status" [title]="(m.read || m.isRead) ? 'Read' : 'Delivered'">
                      {{ (m.read || m.isRead) ? '✓✓' : '✓' }}
                    </span>
                  </div>
                </div>
              </div>
              <div #messagesEnd></div>
            </div>

            <!-- Floating Jump to Latest Button -->
            <button
              *ngIf="messages.length > 3"
              type="button"
              (click)="scrollToBottom()"
              class="btn-jump-bottom"
              [title]="i18n.translate('Scroll to latest message', 'ወደ መጨረሻው መልዕክት ውረድ')">
              ↓ {{ i18n.translate('Latest Message', 'የቅርብ መልዕክት') }}
            </button>

            <!-- Reply / Edit Composer Banner -->
            <div *ngIf="replyingToMessage" class="composer-context-bar reply-bar">
              <div class="context-info">
                <span class="context-label">↩️ {{ i18n.translate('Replying to', 'መልስ ለ') }} {{ isMyMessage(replyingToMessage) ? i18n.translate('yourself', 'ራስዎ') : selectedThread.otherUserName }}:</span>
                <span class="context-snippet">{{ getMessagePlainText(replyingToMessage) }}</span>
              </div>
              <button type="button" class="btn-close-sm" (click)="replyingToMessage = null">✕</button>
            </div>

            <div *ngIf="editingMessage" class="composer-context-bar edit-bar">
              <div class="context-info">
                <span class="context-label">✏️ {{ i18n.translate('Editing message', 'መልዕክት በማርትዕ ላይ') }}:</span>
                <span class="context-snippet">{{ editingMessage.content }}</span>
              </div>
              <button type="button" class="btn-close-sm" (click)="cancelEditing()">✕ {{ i18n.translate('Cancel', 'ይቅር') }}</button>
            </div>

            <!-- Composer -->
            <form class="chat-composer" (ngSubmit)="submitComposer()">
              <input #messageInput
                     type="text"
                     [(ngModel)]="newMessageText"
                     name="messageText"
                     [placeholder]="editingMessage ? i18n.translate('Edit your message...', 'መልዕክትዎን ያርትዑ...') : i18n.t('messages.typePlaceholder')"
                     class="form-control message-input"
                     [disabled]="sending"
                     autocomplete="off" />
              <button *ngIf="editingMessage" type="button" class="btn btn-secondary" (click)="cancelEditing()" [disabled]="sending">
                {{ i18n.translate('Cancel', 'ይቅር') }}
              </button>
              <button type="submit" class="btn btn-primary" [disabled]="!newMessageText.trim() || sending">
                {{ sending
                  ? i18n.translate('Saving...', 'በማስቀመጥ ላይ...')
                  : (editingMessage ? i18n.translate('Save', 'አስቀምጥ') : i18n.t('messages.send')) }}
              </button>
            </form>
          </ng-container>

          <ng-template #noThreadSelected>
            <div class="no-selection">
              <div class="empty-icon">💬</div>
              <h3>{{ i18n.translate('Select a Conversation', 'ውይይት ይምረጡ') }}</h3>
              <p>{{ i18n.translate('Choose an ongoing thread from the sidebar or contact a provider from their listing application.', 'ከግራ በኩል ካለው ዝርዝር ውስጥ ውይይት ይምረጡ ወይም ከማመልከቻው ላይ ባለሙያውን ያነጋግሩ።') }}</p>
            </div>
          </ng-template>
        </main>
      </div>

      <!-- Send Job Offer / Contract Modal -->
      <div *ngIf="showOfferModal" class="modal-backdrop">
        <div class="offer-modal-card">
          <div class="modal-header">
            <h3>📄 {{ i18n.translate('Create & Send Escrow Contract Offer', 'የእስክሮው ስራ ውል ይፍጠሩ እና ይላኩ') }}</h3>
            <button type="button" class="btn-close" (click)="closeOfferModal()">✕</button>
          </div>
          <div class="modal-body">
            <p class="modal-sub">
              {{ i18n.translate('Send a formal escrow-backed agreement to ' + (selectedThread?.otherUserName || 'candidate') + '. Once agreed, funds are held securely under Ethiopian escrow rails.', 'ለ' + (selectedThread?.otherUserName || 'ባለሙያው') + ' ይፋዊ የእስክሮው ስምምነት ይላኩ። ገንዘቡ በእስክሮው የተጠበቀ ነው።') }}
            </p>

            <div class="form-group" style="margin-bottom: 0.75rem;">
              <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.25rem;">
                {{ i18n.translate('Contract / Job Title', 'የስራው ርዕስ') }} *
              </label>
              <input type="text" [(ngModel)]="offerForm.title" class="form-control" placeholder="e.g. Mobile Application Development" />
            </div>

            <div class="form-group" style="margin-bottom: 0.75rem;">
              <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.25rem;">
                {{ i18n.translate('Total Contract Amount (ETB)', 'አጠቃላይ ክፍያ (በብር)') }} *
              </label>
              <input type="number" [(ngModel)]="offerForm.totalAmount" class="form-control" placeholder="e.g. 5000" min="50" />
            </div>

            <div class="form-group" style="margin-bottom: 0.75rem;">
              <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.25rem;">
                {{ i18n.translate('Initial Milestone Title', 'የመጀመሪያው ምዕራፍ ርዕስ') }}
              </label>
              <input type="text" [(ngModel)]="offerForm.milestoneTitle" class="form-control" placeholder="e.g. Milestone 1: Core Setup & Prototype" />
            </div>

            <div class="form-group" style="margin-bottom: 1rem;">
              <label style="display: block; font-weight: 600; font-size: 0.85rem; margin-bottom: 0.25rem;">
                {{ i18n.translate('Terms of Engagement & Deliverables', 'የስራው ዝርዝር እና መስፈርቶች') }}
              </label>
              <textarea [(ngModel)]="offerForm.terms" class="form-control" rows="3" placeholder="Outline specific deliverables, milestones, and expected deadline..."></textarea>
            </div>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="closeOfferModal()">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>
            <button type="button" class="btn btn-primary" (click)="submitOffer()" [disabled]="submittingOffer || !offerForm.title.trim() || !offerForm.totalAmount">
              {{ submittingOffer ? i18n.translate('Sending Offer...', 'በመላክ ላይ...') : i18n.translate('Send Official Contract Offer', 'ይፋዊ ውል ላክ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Start New Chat with Registered User Modal -->
      <div class="modal-backdrop" *ngIf="showNewChatModal" (click)="showNewChatModal = false">
        <div class="modal-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div style="display: flex; align-items: center; gap: 0.5rem;">
              <span style="font-size: 1.4rem;">✉️</span>
              <div>
                <h3 style="margin: 0; font-size: 1.2rem; font-weight: 800; color: #1E293B;">
                  {{ i18n.translate('New Conversation by Email', 'በኢሜይል አዲስ ውይይት ይጀምሩ') }}
                </h3>
                <small style="color: #64748B;">{{ i18n.translate('Direct end-to-end messaging', 'ቀጥተኛ የመልዕክት ልውውጥ') }}</small>
              </div>
            </div>
            <button type="button" class="btn-close" (click)="showNewChatModal = false">✕</button>
          </div>

          <div class="modal-body">
            <p class="modal-intro">
              {{ i18n.translate('Enter the email address of any registered client, freelancer, or provider on EthioBridge to start an instant direct message thread.', 'የማንኛውንም የተመዘገበ ተጠቃሚ ኢሜይል በማስገባት ወዲያውኑ ውይይት ይጀምሩ።') }}
            </p>

            <div class="form-group" style="margin-bottom: 1.15rem;">
              <label class="modal-label">
                {{ i18n.translate('Recipient Email Address', 'የተቀባዩ ኢሜይል አድራሻ') }}
                <span style="color: #EF4444;">*</span>
              </label>
              <div class="input-wrapper">
                <span class="input-icon">👤</span>
                <input
                  type="email"
                  [(ngModel)]="newChatEmail"
                  placeholder="e.g. provider1@ethiobridge.et or yonas@gmail.com"
                  class="modal-input"
                  [disabled]="startingNewChat" />
              </div>
            </div>

            <div class="form-group" style="margin-bottom: 1.25rem;">
              <label class="modal-label">
                {{ i18n.translate('Conversation Topic / Subject', 'የውይይቱ ርዕስ') }}
              </label>
              <div class="input-wrapper">
                <span class="input-icon">💬</span>
                <input
                  type="text"
                  [(ngModel)]="newChatSubject"
                  placeholder="e.g. Project Inquiry & Technical Discussion"
                  class="modal-input"
                  [disabled]="startingNewChat" />
              </div>
            </div>

            <div *ngIf="newChatError" class="modal-alert-error">
              <span style="font-size: 1.1rem; flex-shrink: 0;">⚠️</span>
              <span>{{ newChatError }}</span>
            </div>
          </div>

          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="showNewChatModal = false" [disabled]="startingNewChat">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>
            <button type="button" class="btn btn-primary" (click)="startChatByEmail()" [disabled]="startingNewChat || !newChatEmail.trim()">
              {{ startingNewChat ? i18n.translate('Connecting...', 'በመገናኘት ላይ...') : i18n.translate('Start Chat', 'ውይይት ጀምር') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Report User & Safety Modal -->
      <div class="modal-backdrop" *ngIf="showReportModal" (click)="closeReportModal()">
        <div class="modal-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div style="display: flex; align-items: center; gap: 0.5rem;">
              <span style="font-size: 1.4rem;">🚩</span>
              <div>
                <h3 style="margin: 0; font-size: 1.2rem; font-weight: 800; color: #DC2626;">
                  {{ i18n.translate('Report User to Trust & Safety', 'ተጠቃሚውን ለደህንነት ቡድን ሪፖርት ያድርጉ') }}
                </h3>
                <small style="color: #64748B;">
                  {{ i18n.translate('Reporting:', 'ሪፖርት የሚደረገው:') }} <strong>{{ selectedThread?.otherUserName }}</strong>
                </small>
              </div>
            </div>
            <button type="button" class="btn-close" (click)="closeReportModal()">✕</button>
          </div>

          <div class="modal-body">
            <p class="modal-intro">
              {{ i18n.translate('If this participant requested offline payments (direct CBE/Telebirr), asked for upfront fees, shared outside contact info, or engaged in harassment, report them below for administrative investigation.', 'ይህ ተጠቃሚ ከስርዓቱ ውጭ ቀጥታ ክፍያ (CBE/ቴሌብር) ከጠየቀ፣ የቅድመ ክፍያ ከጠየቀ፣ ወይም ተገቢ ያልሆነ ባህሪ ካሳየ እባክዎ እዚህ ሪፖርት ያድርጉ።') }}
            </p>

            <div class="form-group" style="margin-bottom: 1.15rem;">
              <label class="modal-label">{{ i18n.translate('Violation Reason', 'የጥሰት ምክንያት') }} <span style="color: #EF4444;">*</span></label>
              <select [(ngModel)]="reportReason" class="modal-input">
                <option value="ESCROW_EVASION">🏦 Escrow Evasion (Asking for direct CBE/Telebirr)</option>
                <option value="UPFRONT_FEE">💸 Upfront Fee Scam (Deposit or registration fee requested)</option>
                <option value="CONTACT_LEAK">📱 Soliciting Contact Outside Platform (Telegram/WhatsApp)</option>
                <option value="HARASSMENT">🛑 Harassment, Abuse, or Threats</option>
                <option value="SCAM_OR_FRAUD">⚠️ Fraudulent Offer or Fake Job</option>
                <option value="OTHER">ℹ️ Other Policy Violation</option>
              </select>
            </div>

            <div class="form-group" style="margin-bottom: 1.25rem;">
              <label class="modal-label">{{ i18n.translate('Details and Evidence *', 'ዝርዝር ማብራሪያ እና ማስረጃ *') }}</label>
              <textarea
                [(ngModel)]="reportDetails"
                rows="3"
                class="modal-input"
                style="resize: vertical; min-height: 80px;"
                [placeholder]="i18n.translate('Provide details or quote the violating message...', 'የተፈጸመውን ጥሰት ወይም የተላከውን መልእክት እዚህ ይጥቀሱ...')"></textarea>
            </div>
          </div>

          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="closeReportModal()" [disabled]="submittingReport">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>
            <button type="button" class="btn btn-danger" (click)="submitReport()" [disabled]="submittingReport || !reportDetails.trim()">
              {{ submittingReport ? i18n.translate('Submitting...', 'በማስገባት ላይ...') : i18n.translate('Submit Report', 'ሪፖርት አስገባ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- Delete / Clear Confirmation Modal -->
      <div class="modal-backdrop" *ngIf="deleteConfirmState" (click)="closeDeleteConfirm()">
        <div class="modal-card delete-modal-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3 style="margin: 0; font-size: 1.15rem; font-weight: 800; color: #DC2626;">
              🗑️ {{ deleteModalTitle }}
            </h3>
            <button type="button" class="btn-close" (click)="closeDeleteConfirm()" [disabled]="deletingAction">✕</button>
          </div>

          <div class="modal-body">
            <p class="modal-intro" style="margin-bottom: 1rem;">
              {{ deleteModalDescription }}
            </p>
          </div>

          <div class="modal-footer delete-modal-actions">
            <button type="button" class="btn btn-secondary" (click)="closeDeleteConfirm()" [disabled]="deletingAction">
              {{ i18n.translate('Cancel', 'ይቅር') }}
            </button>

            <ng-container *ngIf="deleteConfirmState.kind === 'messages'">
              <button type="button" class="btn btn-outline-danger" (click)="confirmDeleteMessages(false)" [disabled]="deletingAction">
                {{ deletingAction ? i18n.translate('Deleting...', 'በማጥፋት ላይ...') : i18n.translate('Delete for me', 'ለእኔ ብቻ አጥፋ') }}
              </button>
              <button *ngIf="canDeleteSelectedForEveryone"
                      type="button"
                      class="btn btn-danger"
                      (click)="confirmDeleteMessages(true)"
                      [disabled]="deletingAction">
                {{ deletingAction ? i18n.translate('Deleting...', 'በማጥፋት ላይ...') : i18n.translate('Delete for everyone', 'ለሁሉም አጥፋ') }}
              </button>
            </ng-container>

            <button *ngIf="deleteConfirmState.kind === 'threads'"
                    type="button"
                    class="btn btn-danger"
                    (click)="confirmDeleteThreads()"
                    [disabled]="deletingAction">
              {{ deletingAction ? i18n.translate('Deleting...', 'በማጥፋት ላይ...') : i18n.translate('Delete Conversation(s)', 'ውይይቱን አጥፋ') }}
            </button>

            <button *ngIf="deleteConfirmState.kind === 'clear-thread'"
                    type="button"
                    class="btn btn-danger"
                    (click)="confirmClearCurrentThread()"
                    [disabled]="deletingAction">
              {{ deletingAction ? i18n.translate('Clearing...', 'በማጽዳት ላይ...') : i18n.translate('Clear Chat', 'ውይይቱን አጽዳ') }}
            </button>
          </div>
        </div>
      </div>

      <!-- In-App Live Video Interview Modal -->
      <app-video-call-modal
        [isOpen]="showVideoModal"
        [roomUrl]="videoRoomUrl"
        [title]="videoTitle"
        [partnerName]="selectedThread?.otherUserName || ''"
        [partnerUserId]="selectedThread?.otherUserId || ''"
        (close)="showVideoModal = false">
      </app-video-call-modal>
    </div>
  `,
  styles: [`
    .messages-page {
      height: calc(100vh - 72px);
      max-height: calc(100vh - 72px);
      padding: 0.75rem 1.25rem 1rem 1.25rem;
      display: flex;
      flex-direction: column;
      box-sizing: border-box;
      overflow: hidden;
    }
    .messages-header {
      margin-bottom: 0.5rem;
      flex-shrink: 0;
    }
    .messages-header h2 {
      font-size: 1.2rem;
      font-weight: 800;
      color: var(--color-charcoal);
      margin: 0;
    }
    .subtitle {
      color: var(--color-slate);
      font-size: 0.785rem;
      margin-top: 0.15rem;
      margin-bottom: 0;
    }
    .messaging-card {
      display: grid;
      grid-template-columns: 320px 1fr;
      flex: 1 1 0;
      min-height: 0;
      height: 100%;
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 12px;
      overflow: hidden;
      box-shadow: 0 4px 16px rgba(65, 63, 61, 0.06);
    }
    .threads-sidebar {
      background: var(--color-surface-subtle);
      border-right: 1px solid var(--color-border);
      display: flex;
      flex-direction: column;
      height: 100%;
      min-height: 0;
      overflow: hidden;
    }
    .threads-header {
      padding: 0.7rem 0.85rem;
      border-bottom: 1px solid var(--color-border);
      flex-shrink: 0;
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }
    .threads-header-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.5rem;
    }
    .threads-header-actions {
      display: flex;
      align-items: center;
      gap: 0.35rem;
    }
    .threads-header h4 {
      font-size: 0.92rem;
      font-weight: 700;
      color: var(--color-charcoal);
      margin: 0;
    }
    .btn-icon-pill {
      display: inline-flex;
      align-items: center;
      gap: 0.2rem;
      padding: 0.25rem 0.5rem;
      border-radius: 6px;
      border: 1px solid #CBD5E1;
      background: #FFFFFF;
      color: var(--color-charcoal);
      font-size: 0.74rem;
      font-weight: 600;
      cursor: pointer;
    }
    .btn-icon-pill.active,
    .action-btn.action-selected {
      background: rgba(28, 184, 205, 0.16);
      border-color: var(--color-cyan);
      color: #0E7F8F;
    }
    .thread-search-box {
      position: relative;
      display: flex;
      align-items: center;
    }
    .search-icon {
      position: absolute;
      left: 0.6rem;
      font-size: 0.75rem;
      opacity: 0.65;
      pointer-events: none;
    }
    .thread-search-input {
      width: 100%;
      padding: 0.38rem 1.7rem 0.38rem 1.8rem;
      border-radius: 8px;
      border: 1px solid #CBD5E1;
      background: #FFFFFF;
      font-size: 0.8rem;
      color: #1E293B;
      box-sizing: border-box;
    }
    .thread-search-input:focus {
      outline: none;
      border-color: var(--color-cyan);
    }
    .thread-search-clear {
      position: absolute;
      right: 0.45rem;
      border: none;
      background: none;
      font-size: 0.75rem;
      color: #64748B;
      cursor: pointer;
      padding: 0.1rem 0.25rem;
    }
    .sidebar-selection-bar {
      padding: 0.55rem 0.85rem;
      background: #ECFEFF;
      border-bottom: 1px solid rgba(28, 184, 205, 0.35);
      display: flex;
      flex-direction: column;
      gap: 0.45rem;
      flex-shrink: 0;
    }
    .sel-bar-top,
    .msg-sel-left {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.65rem;
    }
    .sel-count {
      font-size: 0.78rem;
      font-weight: 700;
      color: #0E7F8F;
    }
    .btn-link-sm {
      background: none;
      border: none;
      color: #0E7F8F;
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
      padding: 0;
      text-decoration: underline;
    }
    .sel-bar-actions,
    .msg-sel-actions {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.35rem;
    }
    .sel-chip {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
      padding: 0.26rem 0.55rem;
      border-radius: 6px;
      border: 1px solid #CBD5E1;
      background: #FFFFFF;
      color: #1E293B;
      font-size: 0.74rem;
      font-weight: 600;
      cursor: pointer;
    }
    .sel-chip:hover:not(:disabled) {
      background: #F1F5F9;
    }
    .sel-chip:disabled {
      opacity: 0.45;
      cursor: not-allowed;
    }
    .sel-chip-danger {
      background: #FEF2F2;
      color: #DC2626;
      border-color: rgba(220, 38, 38, 0.3);
    }
    .sel-chip-danger:hover:not(:disabled) {
      background: #FEE2E2;
    }
    .message-selection-bar {
      padding: 0.5rem 1.25rem;
      background: #F0FDFA;
      border-bottom: 1px solid rgba(28, 184, 205, 0.35);
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
      flex-shrink: 0;
    }
    .thread-item.thread-selected {
      background: rgba(28, 184, 205, 0.14);
    }
    .thread-checkbox,
    .msg-checkbox {
      width: 16px;
      height: 16px;
      accent-color: #0E7F8F;
      cursor: pointer;
      flex-shrink: 0;
    }
    .copy-contact-pill {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
      padding: 0.14rem 0.5rem;
      border-radius: 999px;
      border: 1px solid #CBD5E1;
      background: #F8FAFC;
      color: #475569;
      font-size: 0.72rem;
      font-weight: 600;
      cursor: pointer;
    }
    .copy-contact-pill:hover {
      background: #E2E8F0;
      color: #0F172A;
    }
    .bubble-text {
      white-space: pre-wrap;
    }
    .translated-bubble-line {
      margin-top: 0.35rem;
      padding-top: 0.35rem;
      border-top: 1px dashed rgba(148, 163, 184, 0.45);
      font-size: 0.85em;
      opacity: 0.95;
      white-space: pre-wrap;
    }
    .edited-tag {
      font-size: 0.68rem;
      opacity: 0.78;
      font-style: italic;
    }
    .bubble-micro-btn {
      background: none;
      border: none;
      color: inherit;
      cursor: pointer;
      font-size: 0.74rem;
      opacity: 0.72;
      padding: 0 0.12rem;
      line-height: 1;
    }
    .bubble-micro-btn:hover {
      opacity: 1;
      transform: scale(1.08);
    }
    .composer-context-bar {
      padding: 0.45rem 1.25rem;
      border-top: 1px solid var(--color-border);
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
      flex-shrink: 0;
      font-size: 0.8rem;
    }
    .reply-bar {
      background: #F0F9FF;
      border-left: 4px solid #0284C7;
    }
    .edit-bar {
      background: #FFFBEB;
      border-left: 4px solid #D97706;
    }
    .context-info {
      display: flex;
      align-items: center;
      gap: 0.4rem;
      min-width: 0;
      flex: 1;
    }
    .context-label {
      font-weight: 700;
      color: #0F172A;
      flex-shrink: 0;
    }
    .context-snippet {
      color: #475569;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .btn-close-sm {
      background: none;
      border: none;
      color: #64748B;
      font-size: 0.8rem;
      font-weight: 700;
      cursor: pointer;
      flex-shrink: 0;
    }
    .delete-modal-actions {
      flex-wrap: wrap;
    }
    .btn-outline-danger {
      background: #FFFFFF;
      color: #DC2626;
      border: 1px solid #FCA5A5;
      padding: 0.5rem 0.9rem;
      border-radius: 8px;
      font-weight: 700;
      cursor: pointer;
    }
    .btn-outline-danger:hover:not(:disabled) {
      background: #FEF2F2;
    }
    .thread-list {
      flex: 1 1 0;
      min-height: 0;
      overflow-y: auto;
    }
    .thread-item {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.85rem 1rem;
      border-bottom: 1px solid rgba(216, 207, 208, 0.4);
      cursor: pointer;
      position: relative;
      transition: background 0.15s ease;
    }
    .thread-item:hover {
      background: rgba(28, 184, 205, 0.05);
    }
    .thread-item.active {
      background: rgba(28, 184, 205, 0.12);
      border-left: 4px solid var(--color-cyan);
    }
    .avatar {
      width: 38px;
      height: 38px;
      flex-shrink: 0;
      border-radius: 50%;
      background: var(--color-charcoal);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 700;
      font-size: 0.95rem;
    }
    .info-col {
      flex: 1;
      min-width: 0;
    }
    .name-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.2rem;
    }
    .user-name {
      font-weight: 700;
      font-size: 0.9375rem;
      color: var(--color-charcoal);
      display: flex;
      align-items: center;
      gap: 0.25rem;
    }
    .verified-badge {
      background: #1CB8CD;
      color: #fff;
      font-size: 0.6875rem;
      width: 16px;
      height: 16px;
      border-radius: 50%;
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }
    .time-meta {
      font-size: 0.75rem;
      color: var(--color-slate);
    }
    .subject-line {
      font-size: 0.8125rem;
      font-weight: 600;
      color: var(--color-cyan);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .preview-line {
      font-size: 0.8125rem;
      color: var(--color-slate);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .unread-badge {
      background: #D32F2F;
      color: #fff;
      font-size: 0.75rem;
      font-weight: 700;
      border-radius: 10px;
      padding: 0.15rem 0.45rem;
    }
    .chat-main {
      display: flex;
      flex-direction: column;
      height: 100%;
      min-height: 0;
      overflow: hidden;
      background: #fff;
      position: relative;
    }
    .chat-header {
      padding: 0.85rem 1.25rem;
      border-bottom: 1px solid var(--color-border);
      display: flex;
      flex-direction: column;
      gap: 0.7rem;
      background: #FFFFFF;
      box-shadow: 0 1px 4px rgba(15, 23, 42, 0.04);
      flex-shrink: 0;
    }
    .chat-header-top {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 1rem;
    }
    .chat-partner {
      display: flex;
      align-items: center;
      gap: 0.85rem;
      min-width: 0;
      flex: 1 1 auto;
    }
    .avatar-lg {
      width: 44px;
      height: 44px;
      flex-shrink: 0;
      border-radius: 50%;
      background: linear-gradient(135deg, #0E7F8F 0%, #1CB8CD 100%);
      color: #FFFFFF;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 1.1rem;
      box-shadow: 0 3px 10px rgba(14, 127, 143, 0.22);
    }
    .partner-meta {
      min-width: 0;
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
    }
    .partner-title-row {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      flex-wrap: wrap;
    }
    .partner-title-row h3 {
      font-size: 1.05rem;
      font-weight: 800;
      color: var(--color-charcoal);
      margin: 0;
      line-height: 1.25;
      white-space: nowrap;
    }
    .verified-tag {
      background: rgba(28, 184, 205, 0.14);
      color: #0E7F8F;
      border: 1px solid rgba(28, 184, 205, 0.28);
      font-size: 0.72rem;
      font-weight: 700;
      padding: 0.16rem 0.55rem;
      border-radius: 999px;
      letter-spacing: 0.01em;
      white-space: nowrap;
      display: inline-flex;
      align-items: center;
    }
    .chat-subject {
      font-size: 0.8125rem;
      color: var(--color-slate);
      margin: 0;
      line-height: 1.35;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .report-corner-btn {
      flex-shrink: 0;
      align-self: flex-start;
      height: 30px;
      padding: 0 0.7rem;
      font-size: 0.76rem;
    }
    .chat-actions-horizontal {
      display: flex;
      align-items: center;
      justify-content: flex-start;
      gap: 0.5rem;
      flex-wrap: wrap;
      overflow: visible;
      padding-top: 0.55rem;
      border-top: 1px solid #F1F5F9;
      position: relative;
    }
    .chat-more-menu-wrap {
      position: relative;
      margin-left: auto;
    }
    .chat-menu-backdrop {
      position: fixed;
      inset: 0;
      z-index: 40;
      background: transparent;
    }
    .btn-kebab {
      width: 34px;
      padding: 0;
      font-size: 1.2rem;
      font-weight: 800;
      line-height: 1;
      position: relative;
      z-index: 41;
    }
    .chat-more-dropdown {
      position: absolute;
      right: 0;
      top: 38px;
      min-width: 220px;
      background: var(--color-surface);
      border: 1px solid var(--color-border);
      border-radius: 10px;
      box-shadow: 0 10px 25px rgba(0, 0, 0, 0.14);
      padding: 0.35rem;
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      z-index: 42;
    }
    .chat-more-item {
      display: flex;
      align-items: center;
      gap: 0.55rem;
      width: 100%;
      padding: 0.55rem 0.75rem;
      border: none;
      border-radius: 7px;
      background: transparent;
      color: var(--color-charcoal);
      font-size: 0.82rem;
      font-weight: 600;
      text-decoration: none;
      text-align: left;
      cursor: pointer;
    }
    .chat-more-item:hover:not(:disabled) {
      background: var(--color-cyan-subtle);
      color: var(--color-cyan);
    }
    .chat-more-item:disabled {
      opacity: 0.45;
      cursor: not-allowed;
    }
    .chat-more-danger {
      color: #DC2626;
    }
    .chat-more-danger:hover:not(:disabled) {
      background: rgba(220, 38, 38, 0.12);
      color: #EF4444;
    }
    .chat-actions-horizontal::-webkit-scrollbar {
      display: none;
    }
    .action-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 0.35rem;
      height: 32px;
      padding: 0 0.75rem;
      border-radius: 8px;
      font-size: 0.785rem;
      font-weight: 700;
      text-decoration: none;
      white-space: nowrap;
      flex-shrink: 0;
      cursor: pointer;
      border: 1px solid transparent;
      transition: all 0.16s ease;
    }
    .action-video {
      background: #0E7F8F;
      color: #FFFFFF;
      box-shadow: 0 2px 6px rgba(14, 127, 143, 0.22);
    }
    .action-video:hover {
      background: #0A6875;
    }
    .action-offer {
      background: #1CB8CD;
      color: #FFFFFF;
      box-shadow: 0 2px 6px rgba(28, 184, 205, 0.22);
    }
    .action-offer:hover {
      background: #159FB2;
    }
    .action-ghost {
      background: #F8FAFC;
      color: var(--color-charcoal);
      border-color: #E2E8F0;
    }
    .action-ghost:hover {
      background: #F1F5F9;
      border-color: #CBD5E1;
    }
    .action-report {
      background: #FEF2F2;
      color: #DC2626;
      border-color: rgba(220, 38, 38, 0.25);
    }
    .action-report:hover {
      background: #FEE2E2;
      border-color: rgba(220, 38, 38, 0.45);
    }
    @media (max-width: 900px) {
      .chat-subject {
        white-space: normal;
      }
    }
    @media (max-width: 768px) {
      .messaging-card {
        grid-template-columns: 1fr;
        height: auto;
        overflow: visible;
      }
      .threads-sidebar {
        border-right: none;
        border-bottom: 1px solid var(--color-border);
        max-height: none;
      }
      .threads-list {
        max-height: 240px;
        overflow-y: auto;
      }
    }
    .messages-stream {
      flex: 1 1 0;
      min-height: 0;
      padding: 1rem 1.25rem;
      overflow-y: auto;
      overflow-x: hidden;
      display: flex;
      flex-direction: column;
      gap: 0.65rem;
      background: #FDFDFD;
      scroll-behavior: smooth;
    }
    .message-bubble-wrapper {
      display: flex;
      align-items: flex-end;
      gap: 0.5rem;
      justify-content: flex-start;
    }
    .message-bubble-wrapper.outgoing {
      justify-content: flex-end;
    }
    .message-bubble-wrapper.selectable {
      cursor: pointer;
    }
    .message-bubble {
      max-width: 65%;
      padding: 0.75rem 1rem;
      border-radius: 12px;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      color: var(--color-charcoal);
    }
    .message-bubble.bubble-selected {
      outline: 2px solid #0E7F8F;
      outline-offset: 2px;
      box-shadow: 0 0 0 4px rgba(28, 184, 205, 0.2);
    }
    .bubble-out {
      background: var(--color-cyan);
      color: #FFFFFF;
      border: none;
    }
    .bubble-content {
      font-size: 0.9375rem;
      line-height: 1.5;
      word-break: break-word;
    }
    .bubble-meta {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      justify-content: flex-end;
      gap: 0.4rem;
      font-size: 0.75rem;
      margin-top: 0.35rem;
      opacity: 0.85;
    }
    .chat-composer {
      padding: 0.75rem 1.25rem;
      border-top: 1px solid var(--color-border);
      display: flex;
      gap: 0.75rem;
      background: #fff;
      flex-shrink: 0;
      align-items: center;
    }
    .btn-jump-bottom {
      position: absolute;
      bottom: 65px;
      right: 25px;
      background: var(--color-charcoal);
      color: #fff;
      border: none;
      border-radius: 20px;
      padding: 0.35rem 0.85rem;
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
      box-shadow: 0 4px 12px rgba(0,0,0,0.25);
      z-index: 10;
      display: flex;
      align-items: center;
      gap: 0.35rem;
      transition: all 0.2s ease;
    }
    .btn-jump-bottom:hover {
      background: var(--color-cyan);
      transform: translateY(-2px);
    }
    .message-input {
      flex: 1;
      height: 44px;
      border-radius: 8px;
    }
    .no-selection {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: var(--color-slate);
      padding: 2rem;
      text-align: center;
    }
    .empty-icon {
      font-size: 3rem;
      margin-bottom: 1rem;
    }
    .contract-offer-card {
      background: #F0FDF4;
      border: 1px solid #86EFAC;
      border-radius: 10px;
      padding: 1rem;
      margin-bottom: 0.5rem;
      color: #14532D;
      text-align: left;
    }
    .offer-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.5rem;
    }
    .offer-badge {
      font-weight: 700;
      font-size: 0.75rem;
      background: #DCFCE7;
      padding: 0.2rem 0.5rem;
      border-radius: 6px;
      color: #15803D;
    }
    .offer-amount {
      font-weight: 800;
      font-size: 1.05rem;
      color: #166534;
    }
    .offer-title {
      font-size: 1.05rem;
      font-weight: 700;
      margin: 0 0 0.4rem 0;
      color: #064E3B;
    }
    .video-call-card {
      background: #0F172A;
      color: #F8FAFC;
      border: 1px solid #334155;
      border-radius: 8px;
      padding: 0.85rem 1rem;
      margin: 0.35rem 0;
      min-width: 260px;
    }
    .video-card-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.4rem;
    }
    .video-card-badge {
      font-size: 0.8rem;
      font-weight: 700;
      color: #38BDF8;
    }
    .video-status-dot {
      font-size: 0.65rem;
      font-weight: 800;
      color: #10B981;
    }
    .video-card-text {
      font-size: 0.8rem;
      color: #CBD5E1;
      margin: 0 0 0.65rem 0;
      line-height: 1.35;
    }
    .btn-join-call {
      width: 100%;
      background: #0E7F8F;
      color: #FFFFFF;
      border: none;
      padding: 0.45rem 0.85rem;
      border-radius: 6px;
      font-weight: 700;
      font-size: 0.82rem;
      cursor: pointer;
      transition: background 0.15s ease;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 0.35rem;
    }
    .btn-join-call:hover {
      background: #0A6370;
    }
    .offer-desc {
      font-size: 0.85rem;
      color: #1F2937;
      margin-bottom: 0.75rem;
      line-height: 1.4;
    }
    .offer-actions {
      display: flex;
      gap: 0.5rem;
    }
    .modal-backdrop {
      position: fixed;
      inset: 0;
      background: rgba(15, 23, 42, 0.65);
      backdrop-filter: blur(4px);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 1000;
      padding: 1rem;
    }
    .offer-modal-card {
      background: #FFFFFF;
      border-radius: 14px;
      width: 100%;
      max-width: 520px;
      padding: 1.75rem;
      box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .modal-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .modal-header h3 {
      font-size: 1.25rem;
      font-weight: 800;
      margin: 0;
      color: var(--color-charcoal);
    }
    .modal-sub {
      font-size: 0.85rem;
      color: var(--color-slate);
      margin-bottom: 1rem;
      line-height: 1.4;
    }
    .modal-footer {
      display: flex;
      justify-content: flex-end;
      gap: 0.75rem;
      margin-top: 0.5rem;
    }
    .btn-close {
      background: none;
      border: none;
      font-size: 1.25rem;
      cursor: pointer;
      color: var(--color-slate);
    }
    .modal-card {
      background: #FFFFFF;
      border-radius: 14px;
      width: 100%;
      max-width: 440px;
      padding: 1.75rem;
      box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.15), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
      display: flex;
      flex-direction: column;
      animation: modalFadeIn 0.2s cubic-bezier(0.16, 1, 0.3, 1);
    }
    @keyframes modalFadeIn {
      from { opacity: 0; transform: scale(0.96) translateY(-8px); }
      to { opacity: 1; transform: scale(1) translateY(0); }
    }
    .modal-intro {
      font-size: 0.85rem;
      color: #64748B;
      margin: 0 0 1.25rem 0;
      line-height: 1.45;
    }
    .modal-label {
      display: block;
      font-weight: 700;
      font-size: 0.85rem;
      color: #1E293B;
      margin-bottom: 0.4rem;
    }
    .input-wrapper {
      position: relative;
      display: flex;
      align-items: center;
    }
    .input-icon {
      position: absolute;
      left: 0.85rem;
      font-size: 1rem;
      pointer-events: none;
      user-select: none;
    }
    .modal-input {
      width: 100%;
      padding: 0.7rem 0.85rem 0.7rem 2.4rem;
      border: 1px solid #CBD5E1;
      border-radius: 8px;
      font-size: 0.875rem;
      color: #1E293B;
      background: #F8FAFC;
      transition: all 0.2s ease;
      box-sizing: border-box;
    }
    .modal-input:focus {
      outline: none;
      border-color: #0E7F8F;
      background: #FFFFFF;
      box-shadow: 0 0 0 3px rgba(14, 127, 143, 0.15);
    }
    .modal-alert-error {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      background: #FEF2F2;
      border-left: 4px solid #EF4444;
      color: #B91C1C;
      padding: 0.75rem 0.9rem;
      border-radius: 6px;
      font-size: 0.825rem;
      margin-top: 0.75rem;
      line-height: 1.4;
    }
  `]
})
export class MessagesComponent implements OnInit, OnDestroy {
  @ViewChild('scrollContainer') private scrollContainer?: ElementRef;
  @ViewChild('messagesEnd') private messagesEnd?: ElementRef;
  @ViewChild('messageInput') private messageInput?: ElementRef<HTMLInputElement>;

  threads: any[] = [];
  selectedThread: any = null;
  messages: any[] = [];
  newMessageText = '';
  loadingThreads = true;
  sending = false;
  pollInterval: any;
  targetThreadId: string | null = null;
  private routeSub?: Subscription;
  private realtimeChatSub?: Subscription;
  private realtimeMessageUpdatedSub?: Subscription;
  private realtimeMessagesDeletedSub?: Subscription;
  private realtimeCallSub?: Subscription;

  // Selection, search, reply & edit state
  threadSearchQuery = '';
  threadSelectionMode = false;
  selectedThreadIds = new Set<string>();
  showChatMoreMenu = false;
  messageSelectionMode = false;
  selectedMessageIds = new Set<string>();
  replyingToMessage: any = null;
  editingMessage: any = null;
  deletingAction = false;
  deleteConfirmState: {
    kind: 'messages' | 'threads' | 'clear-thread';
    messageIds?: string[];
    threadIds?: string[];
  } | null = null;

  // New Chat Modal state
  showNewChatModal = false;
  newChatEmail = '';
  newChatSubject = '';
  startingNewChat = false;
  newChatError = '';

  // Report Modal state
  showReportModal = false;
  reportReason = 'ESCROW_EVASION';
  reportDetails = '';
  submittingReport = false;

  // Video Interview Modal state
  showVideoModal = false;
  videoRoomUrl = '';
  videoTitle = '';

  constructor(
    private apiService: ApiService,
    private authService: AuthService,
    public i18n: I18nService,
    private route: ActivatedRoute,
    private router: Router,
    private toastService: ToastService,
    private realtimeService: RealtimeService
  ) {}

  ngOnInit(): void {
    this.routeSub = this.route.queryParams.subscribe(params => {
      const threadId = params['threadId'];
      if (threadId) {
        this.targetThreadId = threadId;
        if (this.threads.length > 0) {
          const match = this.threads.find(t => t.id === threadId);
          if (match && (!this.selectedThread || this.selectedThread.id !== match.id)) {
            this.selectThread(match);
          }
        }
      }
    });

    this.loadThreads();

    // Real-time WebSocket message & call signal subscriptions
    this.realtimeChatSub = this.realtimeService.chatMessage$?.subscribe(msg => {
      if (this.selectedThread && msg.threadId === this.selectedThread.id) {
        const alreadyExists = this.messages.some(m => m.id === msg.id);
        if (!alreadyExists) {
          this.messages.push(msg);
          this.scrollToBottom();
        }
        this.selectedThread.lastMessageContent = msg.content;
        this.selectedThread.lastMessageAt = msg.createdAt;
        this.selectedThread.unreadCount = 0;
      } else {
        this.refreshThreadsQuietly();
      }
    });

    this.realtimeMessageUpdatedSub = this.realtimeService.chatMessageUpdated$?.subscribe(upd => {
      const target = this.messages.find(m => m.id === upd.id);
      if (target) {
        target.content = upd.content;
        target.editedAt = upd.editedAt;
        delete this.translatedMessages[target.id];
      }
      const thread = this.threads.find(t => t.id === upd.threadId);
      if (thread && this.selectedThread?.id === upd.threadId && this.messages[this.messages.length - 1]?.id === upd.id) {
        thread.lastMessageContent = upd.content;
      }
    });

    this.realtimeMessagesDeletedSub = this.realtimeService.chatMessagesDeleted$?.subscribe(evt => {
      const deletedSet = new Set(evt.messageIds || []);
      if (deletedSet.size > 0) {
        this.messages = this.messages.filter(m => !deletedSet.has(m.id));
        deletedSet.forEach(id => this.selectedMessageIds.delete(id));
        if (this.editingMessage && deletedSet.has(this.editingMessage.id)) {
          this.cancelEditing();
        }
        if (this.replyingToMessage && deletedSet.has(this.replyingToMessage.id)) {
          this.replyingToMessage = null;
        }
        this.refreshThreadsQuietly();
      }
    });

    this.realtimeCallSub = this.realtimeService.callSignal$?.subscribe(sig => {
      if (sig.signalType === 'CALL_ACCEPTED' && this.selectedThread?.id === sig.threadId) {
        this.toastService.success(`${sig.callerName} joined the video interview!`, 'Call Connected');
      } else if (sig.signalType === 'CALL_DECLINED' && this.selectedThread?.id === sig.threadId) {
        this.toastService.warning(`${sig.callerName} declined the video call right now.`, 'Call Declined');
      }
    });

    // Light 30-second fallback sync alongside instant WebSockets
    this.pollInterval = setInterval(() => {
      this.refreshThreadsQuietly();
      if (this.selectedThread) {
        this.loadMessages(this.selectedThread.id, false);
      }
    }, 30000);
  }

  ngOnDestroy(): void {
    if (this.pollInterval) clearInterval(this.pollInterval);
    if (this.routeSub) this.routeSub.unsubscribe();
    this.realtimeChatSub?.unsubscribe();
    this.realtimeMessageUpdatedSub?.unsubscribe();
    this.realtimeMessagesDeletedSub?.unsubscribe();
    this.realtimeCallSub?.unsubscribe();
  }

  loadThreads(): void {
    this.apiService.getMyThreads().subscribe({
      next: (data) => {
        this.threads = data || [];
        this.loadingThreads = false;

        if (this.targetThreadId) {
          const match = this.threads.find(t => t.id === this.targetThreadId);
          if (match) {
            if (!this.selectedThread || this.selectedThread.id !== match.id) {
              this.selectThread(match, false);
            }
          } else if (this.threads.length > 0 && !this.selectedThread) {
            this.selectThread(this.threads[0], false);
          }
        } else if (this.threads.length > 0 && !this.selectedThread) {
          this.selectThread(this.threads[0], false);
        }
      },
      error: () => {
        this.loadingThreads = false;
      }
    });
  }

  refreshThreadsQuietly(): void {
    this.apiService.getMyThreads().subscribe({
      next: (data) => {
        this.threads = data || [];
        if (this.selectedThread) {
          const refreshed = this.threads.find(t => t.id === this.selectedThread.id);
          if (refreshed) {
            this.selectedThread = refreshed;
          }
        } else if (this.targetThreadId) {
          const match = this.threads.find(t => t.id === this.targetThreadId);
          if (match) this.selectThread(match, false);
        }
      },
      error: () => {}
    });
  }

  selectThread(thread: any, syncUrl: boolean = true): void {
    if (!thread) return;
    this.targetThreadId = thread.id;
    this.selectedThread = thread;
    this.messages = [];
    this.showChatMoreMenu = false;
    this.clearMessageSelection();
    this.replyingToMessage = null;
    if (this.editingMessage) {
      this.cancelEditing();
    }
    this.loadMessages(thread.id, true, true);
    if (syncUrl && thread.id && this.route?.snapshot && this.route.snapshot.queryParams?.['threadId'] !== thread.id) {
      this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { threadId: thread.id },
        queryParamsHandling: 'merge',
        replaceUrl: true
      });
    }
  }

  loadMessages(threadId: string, markRead: boolean, forceScroll: boolean = false): void {
    this.apiService.getThreadMessages(threadId).subscribe({
      next: (msgs) => {
        const prevCount = this.messages.length;
        const newMsgs = msgs || [];
        const countChanged = newMsgs.length !== prevCount || (newMsgs.length > 0 && prevCount === 0);
        this.messages = newMsgs;
        if (markRead && this.selectedThread) {
          this.selectedThread.unreadCount = 0;
        }
        if (forceScroll || countChanged) {
          this.scrollToBottom();
        }
      }
    });
  }

  submitComposer(): void {
    if (this.editingMessage) {
      this.saveEditedMessage();
      return;
    }
    this.sendCurrentMessage();
  }

  sendCurrentMessage(): void {
    if (!this.selectedThread || !this.newMessageText.trim() || this.sending) return;

    this.sending = true;
    const rawText = this.newMessageText.trim();
    const content = this.replyingToMessage
      ? `> ${this.formatReplyPrefix(this.replyingToMessage)}\n${rawText}`
      : rawText;

    this.apiService.sendMessage(this.selectedThread.id, content).subscribe({
      next: (sent) => {
        if (!this.messages.some(existing => existing.id === sent.id)) {
          this.messages.push(sent);
        }
        this.newMessageText = '';
        this.replyingToMessage = null;
        this.sending = false;
        if (this.selectedThread) {
          this.selectedThread.lastMessageContent = content;
          this.selectedThread.lastMessageAt = new Date().toISOString();
        }
        this.scrollToBottom();
      },
      error: () => {
        this.sending = false;
      }
    });
  }

  // =========================================================================
  // CONVERSATION / USER SELECTION, FILTERING, COPY, READ/UNREAD, & DELETE
  // =========================================================================

  get filteredThreads(): any[] {
    const q = this.threadSearchQuery.trim().toLowerCase();
    if (!q) return this.threads;
    return this.threads.filter(t =>
      (t.otherUserName || '').toLowerCase().includes(q)
      || (t.otherUserEmail || '').toLowerCase().includes(q)
      || (t.subject || '').toLowerCase().includes(q)
      || (t.lastMessageContent || '').toLowerCase().includes(q)
    );
  }

  get areAllFilteredThreadsSelected(): boolean {
    const list = this.filteredThreads;
    return list.length > 0 && list.every(t => this.selectedThreadIds.has(t.id));
  }

  toggleThreadSelectionMode(): void {
    this.threadSelectionMode = !this.threadSelectionMode;
    if (!this.threadSelectionMode) {
      this.selectedThreadIds.clear();
    }
  }

  isThreadSelected(threadId: string): boolean {
    return this.selectedThreadIds.has(threadId);
  }

  onThreadRowClick(thread: any): void {
    if (this.threadSelectionMode) {
      this.toggleThreadSelection(thread.id);
    } else {
      this.selectThread(thread);
    }
  }

  toggleThreadSelection(threadId: string): void {
    if (!threadId) return;
    if (this.selectedThreadIds.has(threadId)) {
      this.selectedThreadIds.delete(threadId);
    } else {
      this.selectedThreadIds.add(threadId);
    }
  }

  toggleSelectAllThreads(): void {
    const list = this.filteredThreads;
    if (this.areAllFilteredThreadsSelected) {
      list.forEach(t => this.selectedThreadIds.delete(t.id));
    } else {
      list.forEach(t => this.selectedThreadIds.add(t.id));
    }
  }

  formatThreadPreview(content?: string): string {
    if (!content) return '';
    return content.replace(/\[CONTRACT_OFFER:\{.*?\}\]\s*/g, '').trim();
  }

  copyUserContact(thread: any): void {
    if (!thread) return;
    const parts = [thread.otherUserName, thread.otherUserEmail ? `<${thread.otherUserEmail}>` : '']
      .filter(Boolean)
      .join(' ');
    const text = thread.subject ? `${parts} — ${thread.subject}` : parts;
    this.copyTextToClipboard(
      text,
      this.i18n.translate('User contact copied to clipboard.', 'የተጠቃሚው መረጃ ተቀድቷል።')
    );
  }

  copySelectedThreadsInfo(): void {
    const selected = this.threads.filter(t => this.selectedThreadIds.has(t.id));
    if (selected.length === 0) return;
    const summary = selected.map(t => {
      const identity = [t.otherUserName, t.otherUserEmail ? `<${t.otherUserEmail}>` : '']
        .filter(Boolean)
        .join(' ');
      return t.subject ? `${identity} — ${t.subject}` : identity;
    }).join('\n');
    this.copyTextToClipboard(
      summary,
      this.i18n.translate(`Copied ${selected.length} conversation(s).`, `${selected.length} ውይይቶች ተቀድተዋል።`)
    );
  }

  markSelectedThreadsRead(read: boolean): void {
    const ids = Array.from(this.selectedThreadIds);
    if (ids.length === 0) return;

    ids.forEach(id => {
      const obs = read ? this.apiService.markThreadRead(id) : this.apiService.markThreadUnread(id);
      obs.subscribe({
        next: () => {
          const target = this.threads.find(t => t.id === id);
          if (target) {
            target.unreadCount = read ? 0 : Math.max(target.unreadCount || 0, 1);
          }
          if (!read && this.selectedThread?.id === id) {
            this.selectedThread = null;
            this.targetThreadId = null;
            this.messages = [];
          }
        }
      });
    });

    this.toastService.success(
      read
        ? this.i18n.translate('Marked selected conversation(s) as read.', 'ውይይቶቹ እንደተነበቡ ተመልክተዋል።')
        : this.i18n.translate('Marked selected conversation(s) as unread.', 'ውይይቶቹ እንዳልተነበቡ ተመልክተዋል።')
    );
    this.selectedThreadIds.clear();
    this.threadSelectionMode = false;
  }

  promptDeleteSelectedThreads(): void {
    const ids = Array.from(this.selectedThreadIds);
    if (ids.length === 0) return;
    this.deleteConfirmState = { kind: 'threads', threadIds: ids };
  }

  promptDeleteSingleThread(thread: any): void {
    if (!thread?.id) return;
    this.deleteConfirmState = { kind: 'threads', threadIds: [thread.id] };
  }

  promptClearCurrentThread(): void {
    if (!this.selectedThread?.id) return;
    this.deleteConfirmState = { kind: 'clear-thread', threadIds: [this.selectedThread.id] };
  }

  confirmDeleteThreads(): void {
    const ids = this.deleteConfirmState?.threadIds || [];
    if (ids.length === 0 || this.deletingAction) return;
    this.deletingAction = true;

    const req = ids.length === 1
      ? this.apiService.deleteThread(ids[0])
      : this.apiService.batchDeleteThreads(ids);

    req.subscribe({
      next: () => {
        const deletedSet = new Set(ids);
        this.threads = this.threads.filter(t => !deletedSet.has(t.id));
        ids.forEach(id => this.selectedThreadIds.delete(id));
        this.threadSelectionMode = false;

        if (this.selectedThread && deletedSet.has(this.selectedThread.id)) {
          this.selectedThread = null;
          this.targetThreadId = null;
          this.messages = [];
          this.clearMessageSelection();
          if (this.threads.length > 0) {
            this.selectThread(this.threads[0], true);
          }
        }

        this.deletingAction = false;
        this.deleteConfirmState = null;
        this.toastService.success(
          this.i18n.translate('Conversation(s) deleted.', 'ውይይቱ ተሰርዟል።')
        );
      },
      error: () => {
        this.deletingAction = false;
        this.toastService.error(this.i18n.translate('Could not delete conversation(s).', 'ውይይቱን ማጥፋት አልተቻለም።'));
      }
    });
  }

  confirmClearCurrentThread(): void {
    const threadId = this.deleteConfirmState?.threadIds?.[0];
    if (!threadId || this.deletingAction) return;
    this.deletingAction = true;

    this.apiService.clearThreadMessages(threadId).subscribe({
      next: () => {
        if (this.selectedThread?.id === threadId) {
          this.messages = [];
          this.selectedThread.lastMessageContent = '';
          this.selectedThread.unreadCount = 0;
        }
        this.clearMessageSelection();
        this.deletingAction = false;
        this.deleteConfirmState = null;
        this.toastService.success(this.i18n.translate('Chat cleared.', 'ውይይቱ ጸድቷል።'));
      },
      error: () => {
        this.deletingAction = false;
        this.toastService.error(this.i18n.translate('Could not clear chat.', 'ውይይቱን ማጽዳት አልተቻለም።'));
      }
    });
  }

  // =========================================================================
  // MESSAGE SELECTION, COPY, TRANSLATE, REPLY, EDIT, & DELETE
  // =========================================================================

  get selectedMessagesList(): any[] {
    return this.messages.filter(m => this.selectedMessageIds.has(m.id));
  }

  get areAllMessagesSelected(): boolean {
    return this.messages.length > 0 && this.messages.every(m => this.selectedMessageIds.has(m.id));
  }

  get selectedTranslatableMessages(): any[] {
    return this.selectedMessagesList.filter(m => !this.isContractOffer(m) && !this.isVideoInvite(m) && !!m.content);
  }

  get selectedSingleEditableMessage(): any | null {
    const sel = this.selectedMessagesList;
    if (sel.length !== 1) return null;
    return this.canEditMessage(sel[0]) ? sel[0] : null;
  }

  get canDeleteSelectedForEveryone(): boolean {
    const ids = this.deleteConfirmState?.messageIds || [];
    if (ids.length === 0) return false;
    const selected = this.messages.filter(m => ids.includes(m.id));
    return selected.length > 0 && selected.every(m => this.isMyMessage(m));
  }

  get deleteModalTitle(): string {
    if (!this.deleteConfirmState) return '';
    if (this.deleteConfirmState.kind === 'threads') {
      const count = this.deleteConfirmState.threadIds?.length || 1;
      return count > 1
        ? this.i18n.translate(`Delete ${count} Conversations`, `${count} ውይይቶችን አጥፋ`)
        : this.i18n.translate('Delete Conversation', 'ውይይት አጥፋ');
    }
    if (this.deleteConfirmState.kind === 'clear-thread') {
      return this.i18n.translate('Clear Chat History', 'የውይይት ታሪክ አጽዳ');
    }
    const msgCount = this.deleteConfirmState.messageIds?.length || 1;
    return msgCount > 1
      ? this.i18n.translate(`Delete ${msgCount} Messages`, `${msgCount} መልዕክቶችን አጥፋ`)
      : this.i18n.translate('Delete Message', 'መልዕክት አጥፋ');
  }

  get deleteModalDescription(): string {
    if (!this.deleteConfirmState) return '';
    if (this.deleteConfirmState.kind === 'threads') {
      return this.i18n.translate(
        'Selected conversation(s) will be removed from your inbox and messages cleared for your account. Other participants keep their own copy.',
        'የተመረጡት ውይይቶች ከገቢ መልዕክት ሳጥንዎ ይወገዳሉ። ሌላው ተሳታፊ የራሱን ቅጂ ይይዛል።'
      );
    }
    if (this.deleteConfirmState.kind === 'clear-thread') {
      return this.i18n.translate(
        'All messages in this conversation will be cleared for your account.',
        'በዚህ ውይይት ውስጥ ያሉ ሁሉም መልዕክቶች ለእርስዎ ይጸዳሉ።'
      );
    }
    if (this.canDeleteSelectedForEveryone) {
      return this.i18n.translate(
        'Choose whether to delete the selected message(s) only for yourself or permanently for everyone.',
        'የተመረጡትን መልዕክቶች ለእርስዎ ብቻ ወይም ለሁሉም ለማጥፋት ይምረጡ።'
      );
    }
    return this.i18n.translate(
      'This will remove the selected message(s) from your view.',
      'ይህ የተመረጡትን መልዕክቶች ከእርስዎ እይታ ያስወግዳል።'
    );
  }

  toggleMessageSelectionMode(): void {
    this.messageSelectionMode = !this.messageSelectionMode;
    if (!this.messageSelectionMode) {
      this.selectedMessageIds.clear();
    }
  }

  enterSelectWith(messageId: string): void {
    if (!messageId) return;
    this.messageSelectionMode = true;
    this.toggleMessageSelection(messageId);
  }

  clearMessageSelection(): void {
    this.messageSelectionMode = false;
    this.selectedMessageIds.clear();
  }

  isMessageSelected(messageId: string): boolean {
    return this.selectedMessageIds.has(messageId);
  }

  toggleMessageSelection(messageId: string): void {
    if (!messageId) return;
    if (this.selectedMessageIds.has(messageId)) {
      this.selectedMessageIds.delete(messageId);
    } else {
      this.selectedMessageIds.add(messageId);
    }
  }

  toggleSelectAllMessages(): void {
    if (this.areAllMessagesSelected) {
      this.selectedMessageIds.clear();
    } else {
      this.messages.forEach(m => this.selectedMessageIds.add(m.id));
    }
  }

  getMessagePlainText(msg: any): string {
    if (!msg?.content) return '';
    if (this.isContractOffer(msg)) {
      const offer = this.getOfferData(msg);
      const plain = this.getOfferPlainContent(msg);
      return offer?.title ? `${offer.title} (${offer.amount} ETB) — ${plain}` : plain;
    }
    return String(msg.content);
  }

  private formatReplyPrefix(msg: any): string {
    const sender = this.isMyMessage(msg)
      ? (this.authService.currentUser?.fullName || 'You')
      : (this.selectedThread?.otherUserName || 'Member');
    const clean = this.getMessagePlainText(msg).replace(/\s+/g, ' ').trim();
    const snippet = clean.length > 80 ? `${clean.substring(0, 77)}...` : clean;
    return `[${sender}]: ${snippet}`;
  }

  copyMessage(msg: any): void {
    const text = this.getMessagePlainText(msg);
    if (!text) return;
    this.copyTextToClipboard(
      text,
      this.i18n.translate('Message copied to clipboard.', 'መልዕክቱ ተቀድቷል።')
    );
  }

  copySelectedMessages(): void {
    const selected = this.selectedMessagesList;
    if (selected.length === 0) return;
    const text = selected.map(m => this.getMessagePlainText(m)).filter(Boolean).join('\n');
    this.copyTextToClipboard(
      text,
      this.i18n.translate(`Copied ${selected.length} message(s).`, `${selected.length} መልዕክቶች ተቀድተዋል።`)
    );
  }

  translateSelectedMessages(): void {
    this.selectedTranslatableMessages.forEach(m => {
      const targetLang = this.i18n.lang();
      if (!(this.translatedMessages[m.id] && this.translatedMessageLangs[m.id] === targetLang)) {
        this.translateBubble(m);
      }
    });
  }

  setReplyTo(msg: any): void {
    if (!msg) return;
    if (this.editingMessage) {
      this.cancelEditing();
    }
    this.replyingToMessage = msg;
    this.clearMessageSelection();
    setTimeout(() => this.messageInput?.nativeElement?.focus(), 0);
  }

  replyToSelectedMessage(): void {
    const sel = this.selectedMessagesList;
    if (sel.length === 1) {
      this.setReplyTo(sel[0]);
    }
  }

  canEditMessage(msg: any): boolean {
    return !!msg
      && this.isMyMessage(msg)
      && !this.isContractOffer(msg)
      && !this.isVideoInvite(msg);
  }

  startEditingMessage(msg: any): void {
    if (!this.canEditMessage(msg)) return;
    this.replyingToMessage = null;
    this.editingMessage = msg;
    this.newMessageText = msg.content || '';
    this.clearMessageSelection();
    setTimeout(() => this.messageInput?.nativeElement?.focus(), 0);
  }

  cancelEditing(): void {
    this.editingMessage = null;
    this.newMessageText = '';
  }

  saveEditedMessage(): void {
    if (!this.editingMessage || !this.newMessageText.trim() || this.sending) return;
    const targetId = this.editingMessage.id;
    const updatedText = this.newMessageText.trim();
    this.sending = true;

    this.apiService.editMessage(targetId, updatedText).subscribe({
      next: (saved) => {
        const msg = this.messages.find(m => m.id === targetId);
        if (msg) {
          msg.content = saved?.content || updatedText;
          msg.editedAt = saved?.editedAt || new Date().toISOString();
          delete this.translatedMessages[msg.id];
        }
        if (this.selectedThread && this.messages[this.messages.length - 1]?.id === targetId) {
          this.selectedThread.lastMessageContent = updatedText;
        }
        this.editingMessage = null;
        this.newMessageText = '';
        this.sending = false;
        this.toastService.success(this.i18n.translate('Message updated.', 'መልዕክቱ ተስተካክሏል።'));
      },
      error: () => {
        this.sending = false;
        this.toastService.error(this.i18n.translate('Could not edit message.', 'መልዕክቱን ማርትዕ አልተቻለም።'));
      }
    });
  }

  promptDeleteSingleMessage(msg: any): void {
    if (!msg?.id) return;
    this.deleteConfirmState = { kind: 'messages', messageIds: [msg.id] };
  }

  promptDeleteSelectedMessages(): void {
    const ids = Array.from(this.selectedMessageIds);
    if (ids.length === 0) return;
    this.deleteConfirmState = { kind: 'messages', messageIds: ids };
  }

  closeDeleteConfirm(): void {
    if (this.deletingAction) return;
    this.deleteConfirmState = null;
  }

  confirmDeleteMessages(forEveryone: boolean): void {
    const ids = this.deleteConfirmState?.messageIds || [];
    if (ids.length === 0 || this.deletingAction) return;
    this.deletingAction = true;

    const req = ids.length === 1
      ? this.apiService.deleteMessage(ids[0], forEveryone)
      : this.apiService.batchDeleteMessages(ids, forEveryone);

    req.subscribe({
      next: () => {
        const deletedSet = new Set(ids);
        this.messages = this.messages.filter(m => !deletedSet.has(m.id));
        deletedSet.forEach(id => {
          this.selectedMessageIds.delete(id);
          delete this.translatedMessages[id];
        });
        if (this.editingMessage && deletedSet.has(this.editingMessage.id)) {
          this.cancelEditing();
        }
        if (this.replyingToMessage && deletedSet.has(this.replyingToMessage.id)) {
          this.replyingToMessage = null;
        }
        if (this.selectedMessageIds.size === 0) {
          this.messageSelectionMode = false;
        }
        if (this.selectedThread) {
          const lastRemaining = this.messages[this.messages.length - 1];
          this.selectedThread.lastMessageContent = lastRemaining ? lastRemaining.content : '';
        }
        this.deletingAction = false;
        this.deleteConfirmState = null;
        this.toastService.success(
          forEveryone
            ? this.i18n.translate('Deleted for everyone.', 'ለሁሉም ተሰርዟል።')
            : this.i18n.translate('Deleted for you.', 'ለእርስዎ ብቻ ተሰርዟል።')
        );
      },
      error: () => {
        this.deletingAction = false;
        this.toastService.error(this.i18n.translate('Could not delete message(s).', 'መልዕክቱን ማጥፋት አልተቻለም።'));
      }
    });
  }

  private async copyTextToClipboard(text: string, successToast: string): Promise<void> {
    if (!text) return;
    try {
      if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(text);
        this.toastService.success(successToast);
        return;
      }
    } catch {}

    if (typeof document !== 'undefined') {
      try {
        const ta = document.createElement('textarea');
        ta.value = text;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        document.body.removeChild(ta);
        this.toastService.success(successToast);
      } catch {
        this.toastService.error(this.i18n.translate('Failed to copy to clipboard.', 'ወደ ቅንጥብ ሰሌዳ መቅዳት አልተቻለም።'));
      }
    }
  }

  scrollToBottom(): void {
    const scrollFn = () => {
      if (this.scrollContainer && this.scrollContainer.nativeElement) {
        const el = this.scrollContainer.nativeElement;
        el.scrollTop = el.scrollHeight;
      }
      if (this.messagesEnd && this.messagesEnd.nativeElement) {
        this.messagesEnd.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      }
    };
    scrollFn();
    setTimeout(scrollFn, 40);
    setTimeout(scrollFn, 120);
    setTimeout(scrollFn, 300);
  }

  isMyMessage(msg: any): boolean {
    const user = this.authService.currentUser;
    return user ? (msg.senderUserId === user.userId || msg.senderUserId === (user as any).id) : false;
  }

  showOfferModal = false;
  submittingOffer = false;
  offerForm = {
    title: '',
    totalAmount: 1500,
    milestoneTitle: '',
    terms: ''
  };

  openOfferModal(): void {
    if (!this.selectedThread) return;
    this.offerForm = {
      title: `Contract: ${this.selectedThread.subject || 'Direct Service Agreement'}`,
      totalAmount: 2500,
      milestoneTitle: 'Milestone 1: Project Setup & Prototype',
      terms: 'Agreed deliverables and project scope as discussed in chat. Payout is released upon client milestone approval.'
    };
    this.showOfferModal = true;
  }

  closeOfferModal(): void {
    this.showOfferModal = false;
  }

  submitOffer(): void {
    if (!this.selectedThread || !this.offerForm.title.trim() || !this.offerForm.totalAmount || this.submittingOffer) return;

    this.submittingOffer = true;
    const payload = {
      title: this.offerForm.title.trim(),
      totalAmount: this.offerForm.totalAmount,
      terms: this.offerForm.terms,
      milestones: [
        {
          title: this.offerForm.milestoneTitle.trim() || 'Milestone 1: Deliverables',
          description: this.offerForm.terms,
          amount: this.offerForm.totalAmount
        }
      ]
    };

    this.apiService.sendOfferInThread(this.selectedThread.id, payload).subscribe({
      next: (res) => {
        this.submittingOffer = false;
        this.showOfferModal = false;
        if (res?.message) {
          this.messages.push(res.message);
          this.scrollToBottom();
        }
      },
      error: (err) => {
        this.submittingOffer = false;
        const msg = err?.error?.message || this.i18n.translate('Could not send contract offer. Check the amount and try again.', 'ውሉን መላክ አልተቻለም። መጠኑን አረጋግጠው እንደገና ይሞክሩ።');
        this.toastService.error(msg);
      }
    });
  }

  isContractOffer(msg: any): boolean {
    return !!(msg?.content && msg.content.includes('[CONTRACT_OFFER:'));
  }

  getOfferData(msg: any): any {
    try {
      if (!msg?.content) return null;
      const match = msg.content.match(/\[CONTRACT_OFFER:(\{.*?\})\]/);
      if (match && match[1]) {
        return JSON.parse(match[1]);
      }
    } catch {
      return null;
    }
    return null;
  }

  getOfferPlainContent(msg: any): string {
    if (!msg?.content) return '';
    return msg.content.replace(/\[CONTRACT_OFFER:\{.*?\}\]/, '').trim();
  }

  startChatByEmail(): void {
    const email = this.newChatEmail.trim();
    if (!email || this.startingNewChat) return;

    this.startingNewChat = true;
    this.newChatError = '';
    const subject = this.newChatSubject.trim() || 'Direct Inquiry';

    // Step 1: Look up registered user by email to get their user ID (compatible with all backend versions)
    this.apiService.lookupUserByEmail(email).subscribe({
      next: (user) => {
        if (!user || !user.userId) {
          this.startingNewChat = false;
          this.newChatError = `No registered user found with email "${email}". Please verify the address.`;
          return;
        }

        // Step 2: Create thread with recipientUserId and recipientEmail
        this.apiService.createOrGetThread(user.userId, undefined, subject).subscribe({
          next: (thread) => {
            this.startingNewChat = false;
            this.showNewChatModal = false;
            this.newChatEmail = '';
            this.newChatSubject = '';

            // Load and select the thread
            this.loadThreads();
            this.targetThreadId = thread.id;
            this.selectThread(thread);
          },
          error: (threadErr) => {
            this.startingNewChat = false;
            this.newChatError = threadErr?.error?.message || 'Could not start conversation with this user.';
          }
        });
      },
      error: (lookupErr) => {
        // Fallback: Attempt direct thread creation with recipientEmail in case backend is upgraded
        this.apiService.createThreadByEmail(email, subject).subscribe({
          next: (thread) => {
            this.startingNewChat = false;
            this.showNewChatModal = false;
            this.newChatEmail = '';
            this.newChatSubject = '';
            this.loadThreads();
            this.targetThreadId = thread.id;
            this.selectThread(thread);
          },
          error: () => {
            this.startingNewChat = false;
            this.newChatError = lookupErr?.error?.message || `No registered account found with email "${email}". Ensure the user has registered on EthioBridge.`;
          }
        });
      }
    });
  }

  openReportModal(): void {
    if (!this.selectedThread) return;
    this.reportReason = 'ESCROW_EVASION';
    this.reportDetails = '';
    this.showReportModal = true;
  }

  closeReportModal(): void {
    this.showReportModal = false;
  }

  submitReport(): void {
    if (!this.selectedThread || !this.reportDetails.trim()) return;
    this.submittingReport = true;
    this.apiService.submitReport({
      reportedUserId: this.selectedThread.otherUserId,
      listingId: this.selectedThread.listingId,
      reason: this.reportReason,
      details: this.reportDetails.trim()
    }).subscribe({
      next: () => {
        this.submittingReport = false;
        this.showReportModal = false;
        this.toastService.success('Participant reported to platform Trust & Safety for review.', 'Report Submitted');
      },
      error: () => {
        this.submittingReport = false;
        this.toastService.error('Could not submit report. Please try again.');
      }
    });
  }

  startVideoInterview(): void {
    if (!this.selectedThread) {
      this.toastService.warning('Please select a conversation thread first.');
      return;
    }

    // Deterministic room name based on thread ID so both parties always join the same live room
    const cleanThreadId = (this.selectedThread.id || 'room').replace(/[^a-zA-Z0-9]/g, '').substring(0, 16);
    this.videoRoomUrl = `https://p2p.mirotalk.com/join/ethiobridge-call-${cleanThreadId}`;
    this.videoTitle = `Live Video Interview: ${this.selectedThread.otherUserName || 'Member'}`;
    this.showVideoModal = true;

    // Immediately launch full HD video window on direct user click
    window.open(this.videoRoomUrl, '_blank', 'noopener,noreferrer,width=1280,height=800');

    // Ring recipient live via WebSocket call signal
    this.apiService.sendCallSignal(this.selectedThread.id, 'CALL_RINGING', this.videoRoomUrl).subscribe({ next: () => {}, error: () => {} });

    // Send invitation message into thread to notify the provider / other party in real-time
    const inviteMessage = `🎥 [Video Interview Room] I have started our live video interview room. Please click below to join: ${this.videoRoomUrl}`;
    this.apiService.sendMessage(this.selectedThread.id, inviteMessage).subscribe({
      next: (m) => {
        if (!this.messages.some(existing => existing.id === m.id)) {
          this.messages.push(m);
        }
        this.scrollToBottom();
        this.toastService.success(`Interview invitation sent to ${this.selectedThread.otherUserName}`, 'Video Room Started');
      },
      error: () => {
        // Even if chat notification fails to dispatch, room is still open for the user
      }
    });
  }

  openVideoRoom(url: string): void {
    if (!url) return;
    let targetUrl = url.trim();
    if (targetUrl.includes('meet.jit.si/')) {
      const parts = targetUrl.split('meet.jit.si/');
      const room = (parts[1] || 'ethiobridge-call').split(/[?#]/)[0];
      targetUrl = `https://p2p.mirotalk.com/join/${room || 'ethiobridge-room'}`;
    }
    this.videoRoomUrl = targetUrl;
    this.videoTitle = `Live Video Interview: ${this.selectedThread?.otherUserName || 'Member'}`;
    this.showVideoModal = true;

    // Immediately launch full HD video window on user click
    window.open(targetUrl, '_blank', 'noopener,noreferrer,width=1280,height=800');
  }

  isVideoInvite(m: any): boolean {
    if (!m || !m.content) return false;
    return m.content.includes('[Video Interview Room]') || m.content.includes('mirotalk') || m.content.includes('meet.jit.si');
  }

  translatedMessages: { [id: string]: string } = {};
  translatedMessageLangs: { [id: string]: string } = {};
  translatingId: string | null = null;

  translateBubble(m: any): void {
    if (!m?.id || !m?.content) return;
    const targetLang = this.i18n.lang();
    if (this.translatedMessages[m.id] && this.translatedMessageLangs[m.id] === targetLang) {
      delete this.translatedMessages[m.id];
      delete this.translatedMessageLangs[m.id];
      return;
    }
    this.translatingId = m.id;
    this.apiService.translateChatMessage(m.content, targetLang).subscribe({
      next: async (res) => {
        const backendText = (res?.translatedText || '').trim();
        const originalText = String(m.content || '').trim();
        const needsBrowserFallback = res?.provider === 'GLOSSARY_FALLBACK'
          || (!backendText || backendText.toLowerCase() === originalText.toLowerCase());

        if (needsBrowserFallback) {
          const browserText = await this.translateDirectInBrowser(originalText, targetLang);
          this.translatingId = null;
          this.translatedMessages[m.id] = browserText || backendText || m.content;
          this.translatedMessageLangs[m.id] = targetLang;
          return;
        }

        this.translatingId = null;
        this.translatedMessages[m.id] = backendText;
        this.translatedMessageLangs[m.id] = targetLang;
      },
      error: async () => {
        const browserText = await this.translateDirectInBrowser(m.content, targetLang);
        this.translatingId = null;
        if (browserText) {
          this.translatedMessages[m.id] = browserText;
          this.translatedMessageLangs[m.id] = targetLang;
        }
      }
    });
  }

  private async translateDirectInBrowser(text: string, targetLang: string): Promise<string | null> {
    if (!text?.trim() || typeof fetch === 'undefined') return null;
    const q = encodeURIComponent(text.trim());
    const tl = encodeURIComponent(targetLang || 'en');

    try {
      const gtxRes = await fetch(`https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=${tl}&dt=t&q=${q}`);
      if (gtxRes.ok) {
        const data = await gtxRes.json();
        if (Array.isArray(data?.[0])) {
          const joined = data[0].map((seg: any) => seg?.[0] || '').join('').trim();
          if (joined) return joined;
        }
      }
    } catch {}

    try {
      const chromeRes = await fetch(`https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=${tl}&q=${q}`);
      if (chromeRes.ok) {
        const data = await chromeRes.json();
        if (Array.isArray(data) && Array.isArray(data[0]) && typeof data[0][0] === 'string') {
          const val = data[0][0].trim();
          if (val) return val;
        }
      }
    } catch {}

    return null;
  }

  extractMeetingUrl(content: string): string {
    if (!content) return '';
    const match = content.match(/https?:\/\/[^\s]+/);
    return match ? match[0] : '';
  }
}
