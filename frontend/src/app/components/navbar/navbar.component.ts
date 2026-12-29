import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { ApiService } from '../../services/api.service';
import { I18nService, Language } from '../../services/i18n.service';
import { SidebarService } from '../../services/sidebar.service';
import { ThemeService } from '../../services/theme.service';
import { RealtimeService, RealtimeCallSignalEvent } from '../../services/realtime.service';
import { ToastService } from '../../services/toast.service';
import { User, NotificationItem } from '../../models/models';
import { Subscription, interval } from 'rxjs';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <header class="navbar">
      <div class="navbar-container">
        <!-- Left: Hamburger Drawer Toggle + Brand -->
        <div class="navbar-left">
          <button
            *ngIf="sidebarService.isAllowedOnCurrentRoute()"
            type="button"
            class="btn-hamburger"
            (click)="toggleSidebar()"
            title="Toggle sidebar navigation"
            aria-label="Toggle navigation">
            <span class="hamburger-line"></span>
            <span class="hamburger-line"></span>
            <span class="hamburger-line"></span>
          </button>

          <a routerLink="/" class="navbar-brand">
            <div class="brand-logo-badge">EB</div>
            <div class="brand-text">
              <span class="brand-title">{{ i18n.t('nav.brandTitle') }}</span>
              <span class="brand-subtitle">{{ i18n.t('nav.brandSubtitle') }}</span>
            </div>
          </a>
        </div>

        <!-- Center: Public Navigation Links with Hover Dropdowns -->
        <div class="navbar-center pub-nav-bar" *ngIf="!currentUser">
          <a routerLink="/" class="pub-nav-link">{{ i18n.translate('Home', 'መነሻ') }}</a>

          <div class="pub-nav-dropdown">
            <a routerLink="/browse" [queryParams]="{type: 'JOB'}" class="pub-nav-link">
              {{ i18n.translate('Jobs', 'ስራዎች') }} ▾
            </a>
            <div class="pub-dropdown-menu">
              <a routerLink="/browse" [queryParams]="{type: 'JOB'}">{{ i18n.translate('Browse All Jobs', 'ሁሉንም ስራዎች ይመልከቱ') }}</a>
              <a routerLink="/browse" [queryParams]="{type: 'JOB', q: 'Developer'}">{{ i18n.translate('Software & IT Jobs', 'የሶፍትዌር እና IT ስራዎች') }}</a>
              <a routerLink="/browse" [queryParams]="{type: 'JOB'}">{{ i18n.translate('AI Recommended Jobs', 'በAI የተመረጡ ስራዎች') }}</a>
            </div>
          </div>

          <div class="pub-nav-dropdown">
            <a routerLink="/browse" [queryParams]="{type: 'FREELANCE_PROJECT'}" class="pub-nav-link">
              {{ i18n.translate('Freelance', 'ፍሪላንስ') }} ▾
            </a>
            <div class="pub-dropdown-menu">
              <a routerLink="/browse" [queryParams]="{type: 'FREELANCE_PROJECT'}">{{ i18n.translate('Freelance Projects', 'የፍሪላንስ ፕሮጀክቶች') }}</a>
              <a routerLink="/browse" [queryParams]="{tab: 'talent'}">{{ i18n.translate('Find Freelancers', 'ፍሪላንሰሮችን ያግኙ') }}</a>
              <a routerLink="/browse" [queryParams]="{type: 'FREELANCE_PROJECT'}">{{ i18n.translate('Escrow Protection', 'የእስክሮው ዋስትና') }}</a>
            </div>
          </div>

          <div class="pub-nav-dropdown">
            <a routerLink="/browse" [queryParams]="{type: 'LOCAL_SERVICE_REQUEST'}" class="pub-nav-link">
              {{ i18n.translate('Services', 'አገልግሎቶች') }} ▾
            </a>
            <div class="pub-dropdown-menu">
              <a routerLink="/browse" [queryParams]="{type: 'LOCAL_SERVICE_REQUEST'}">{{ i18n.translate('Local Services', 'የአካባቢ አገልግሎቶች') }}</a>
              <a routerLink="/browse" [queryParams]="{map: 'true'}">{{ i18n.translate('Live Ethiopian Map', 'የቀጥታ ካርታ እይታ') }}</a>
            </div>
          </div>

          <a routerLink="/about" class="pub-nav-link">{{ i18n.translate('About', 'ስለ እኛ') }}</a>
        </div>

        <!-- Center: Dynamic Actor Quick Action -->
        <div class="navbar-center" *ngIf="currentUser">
          <a *ngIf="isSeeker()" routerLink="/listings/new" class="btn-quick-post">
            + {{ i18n.t('nav.postListing') }}
          </a>
          <a *ngIf="isPureProvider()" routerLink="/recommended" class="btn-quick-post">
            🎯 {{ i18n.t('nav.recommended') }}
          </a>
          <a *ngIf="isAdmin() && !isSeeker() && !isProvider()" routerLink="/admin" class="btn-quick-post">
            🛡️ {{ i18n.t('nav.admin') }}
          </a>
        </div>

        <!-- Right: Theme Toggle + Lang Toggle + Notifications + User Profile Dropdown -->
        <div class="auth-box">
          <!-- Light / Dark Theme Toggle -->
          <button
            type="button"
            class="theme-toggle-btn"
            (click)="themeService.toggleTheme()"
            [title]="themeService.isDark()
              ? i18n.translate('Switch to Light Mode', 'ወደ ብርሃን ሁኔታ ቀይር', 'ናብ ብርሃን ቅይር', 'Gara Ifaatti Jijjiiri')
              : i18n.translate('Switch to Dark Mode', 'ወደ ጨለማ ሁኔታ ቀይር', 'ናብ ጸልማት ቅይር', 'Gara Dukkanaatti Jijjiiri')"
            aria-label="Toggle Light/Dark Theme">
            <span class="theme-icon" aria-hidden="true">{{ themeService.isDark() ? '☀️' : '🌙' }}</span>
            <span class="theme-label">{{ themeService.isDark()
              ? i18n.translate('Light', 'ብርሃን', 'ብርሃን', 'Ifa')
              : i18n.translate('Dark', 'ጨለማ', 'ጸልማት', 'Dukkana') }}</span>
          </button>

          <!-- Language Switcher -->
          <div class="lang-select-wrap" [title]="i18n.translate('Select Language', 'ቋንቋ ይምረጡ', 'ቋንቋ ምረጹ', 'Afaan Filadhu')">
            <span class="lang-globe" aria-hidden="true">🌐</span>
            <select
              class="lang-select"
              [ngModel]="i18n.lang()"
              (ngModelChange)="onLanguageSelect($event)"
              aria-label="Select Language">
              <option
                *ngFor="let opt of i18n.availableLanguages"
                [value]="opt.code"
                [selected]="opt.code === i18n.lang()">
                {{ opt.label }}
              </option>
            </select>
          </div>

          <!-- Unauthenticated / Guest View -->
          <div *ngIf="!currentUser" class="guest-actions">
            <a routerLink="/login" class="btn btn-primary btn-sm">{{ i18n.t('nav.login') }}</a>
          </div>

          <!-- Authenticated View -->
          <div *ngIf="currentUser" class="user-session">
            <!-- Notifications Bell & Dropdown -->
            <div class="notification-wrapper">
              <!-- Backdrop to close dropdown when clicking outside -->
              <div
                class="dropdown-backdrop"
                *ngIf="showNotifications"
                (click)="showNotifications = false">
              </div>

              <button
                type="button"
                (click)="toggleNotificationDropdown()"
                class="btn-bell"
                [title]="i18n.t('nav.notifications')">
                🔔
                <span *ngIf="unreadNotificationsCount > 0" class="badge-bell-count">
                  {{ unreadNotificationsCount }}
                </span>
              </button>

              <!-- Notifications Dropdown Drawer -->
              <div class="notification-dropdown" *ngIf="showNotifications">
                <div class="dropdown-header">
                  <h4>{{ i18n.t('nav.notifications') }}</h4>
                  <button (click)="markAllAsRead()" class="btn-mark-all" *ngIf="unreadNotificationsCount > 0">
                    {{ i18n.t('nav.markAllRead') }}
                  </button>
                </div>

                <div class="notifications-list" *ngIf="notifications.length > 0">
                  <div
                    *ngFor="let n of notifications"
                    class="notification-item"
                    [class.unread]="!n.isRead"
                    (click)="openNotification(n)">
                    <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 0.5rem;">
                      <div class="item-title">{{ n.title }}</div>
                      <button type="button" class="btn-dismiss-notif" (click)="dismissNotification($event, n)" title="Dismiss Notification">✕</button>
                    </div>
                    <div class="item-body">{{ n.message }}</div>
                    <div class="item-time">{{ n.createdAt | date:'short' }}</div>
                  </div>
                </div>

                <div *ngIf="notifications.length === 0" class="empty-notifications">
                  {{ i18n.t('nav.noNotifications') }}
                </div>
              </div>
            </div>

            <!-- User Profile Menu Trigger & Dropdown -->
            <div class="profile-dropdown-wrapper">
              <!-- Backdrop to close dropdown when clicking outside -->
              <div
                class="dropdown-backdrop"
                *ngIf="showProfileDropdown"
                (click)="showProfileDropdown = false">
              </div>

              <!-- Profile Pill Button (Click to open menu with Sign Out) -->
              <button
                type="button"
                (click)="toggleProfileDropdown()"
                class="user-profile-pill"
                [class.active]="showProfileDropdown"
                title="Account menu & Sign Out">
                <div class="user-avatar">{{ (currentUser.fullName || currentUser.email).charAt(0).toUpperCase() }}</div>
                <div class="user-meta">
                  <span class="user-name">
                    {{ currentUser.fullName || currentUser.email }}
                    <span *ngIf="currentUser.isVerified" class="verified-check" title="Fayda ID Verified">✓</span>
                  </span>
                  <span class="user-role-badge">
                    {{ i18n.translateRoles(currentUser.roles) }}
                  </span>
                </div>
                <span class="profile-caret" [class.rotated]="showProfileDropdown">▾</span>
              </button>

              <!-- Profile Dropdown Menu Card -->
              <div class="profile-dropdown" *ngIf="showProfileDropdown">
                <!-- User Card Header -->
                <div class="profile-dropdown-header">
                  <div class="profile-dropdown-avatar">
                    {{ (currentUser.fullName || currentUser.email).charAt(0).toUpperCase() }}
                  </div>
                  <div class="profile-dropdown-info">
                    <strong class="profile-user-name">{{ currentUser.fullName || 'User' }}</strong>
                    <span class="profile-user-email">{{ currentUser.email }}</span>
                    <div class="profile-tags">
                      <span class="role-tag">{{ i18n.translateRoles(currentUser.roles) }}</span>
                      <span class="verif-tag" [class.verified]="currentUser.isVerified">
                        {{ currentUser.isVerified ? i18n.translate('✓ Fayda Verified', '✓ በፋይዳ የተረጋገጠ') : i18n.translate('Unverified', 'ያልተረጋገጠ') }}
                      </span>
                    </div>
                  </div>
                </div>

                <div class="dropdown-separator"></div>

                <!-- Sign Out Option -->
                <button
                  type="button"
                  (click)="onLogout()"
                  class="profile-menu-item btn-signout-action"
                  title="Sign out of your session">
                  <span class="p-icon">🚪</span>
                  <span><strong>{{ i18n.t('nav.signOut') }}</strong></span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </header>

    <!-- Live Incoming Video Call Banner (WebSocket Push) -->
    <div *ngIf="incomingCall" class="incoming-call-banner">
      <div class="call-banner-left">
        <span class="call-pulse-dot"></span>
        <span>📞 <strong>{{ incomingCall.callerName }}</strong> {{ i18n.translate('is calling you for a video interview', 'ለቪዲዮ ቃለ-መጠይቅ እየደወለልዎት ነው', 'ንቪድዮ ቃለ-መሕተት ይድውለልኩም ኣሎ', 'af-gaaffii viidiyootiif isinitti bilbilaa jira') }}</span>
      </div>
      <div class="call-banner-actions">
        <button type="button" class="btn-call-accept" (click)="acceptIncomingCall()">
          🎥 {{ i18n.translate('Join Call', 'ጥሪውን ተቀላቀል', 'ጻውዒት ተጸንበር', 'Bilbila Seeni') }}
        </button>
        <button type="button" class="btn-call-decline" (click)="declineIncomingCall()">
          ✕ {{ i18n.translate('Dismiss', 'ዝጋ', 'ዕጾ', 'Dhiisi') }}
        </button>
      </div>
    </div>
  `,
  styles: [`
    /* Static fixed navbar that NEVER hides when scrolling */
    .navbar {
      background-color: var(--color-surface);
      border-bottom: 1px solid var(--color-border);
      position: fixed;
      top: 0;
      left: 0;
      right: 0;
      width: 100%;
      height: 72px;
      z-index: 1000;
      box-shadow: 0 2px 8px rgba(65, 63, 61, 0.06);
    }
    .navbar-container {
      display: flex;
      align-items: center;
      justify-content: space-between;
      height: 100%;
      padding: 0 1.5rem;
      position: relative;
    }
    .pub-nav-bar {
      display: flex;
      align-items: center;
      gap: 1.25rem;
      flex-wrap: wrap;
    }
    .pub-nav-link {
      color: var(--color-charcoal, #0F172A);
      font-weight: 600;
      font-size: 0.9rem;
      text-decoration: none;
      padding: 0.35rem 0.4rem;
      transition: color 0.15s;
    }
    .pub-nav-link:hover {
      color: #146C43;
    }
    :host-context(html.dark-theme) .pub-nav-link,
    :host-context(html[data-theme="dark"]) .pub-nav-link {
      color: #F8FAFC;
    }
    :host-context(html.dark-theme) .pub-nav-link:hover,
    :host-context(html[data-theme="dark"]) .pub-nav-link:hover {
      color: #10B981;
    }
    .pub-nav-dropdown {
      position: relative;
      display: inline-block;
      padding-bottom: 0.5rem;
      margin-bottom: -0.5rem;
    }
    .pub-dropdown-menu {
      display: none;
      position: absolute;
      top: calc(100% - 2px);
      left: 0;
      min-width: 210px;
      background: var(--color-surface, #FFFFFF);
      border: 1px solid var(--color-border, #E2E8F0);
      border-radius: 10px;
      box-shadow: 0 10px 25px rgba(15, 23, 42, 0.12);
      padding: 0.4rem 0;
      z-index: 1000;
    }
    .pub-nav-dropdown:hover .pub-dropdown-menu,
    .pub-nav-dropdown:focus-within .pub-dropdown-menu {
      display: flex;
      flex-direction: column;
    }
    .pub-dropdown-menu a {
      padding: 0.55rem 1rem;
      font-size: 0.85rem;
      font-weight: 500;
      color: var(--color-text, #0F172A);
      text-decoration: none;
    }
    .pub-dropdown-menu a:hover {
      background: rgba(20, 108, 67, 0.08);
      color: #146C43;
    }
    :host-context(html.dark-theme) .pub-dropdown-menu,
    :host-context(html[data-theme="dark"]) .pub-dropdown-menu {
      background: #1E293B;
      border-color: #334155;
    }
    :host-context(html.dark-theme) .pub-dropdown-menu a,
    :host-context(html[data-theme="dark"]) .pub-dropdown-menu a {
      color: #F8FAFC;
    }
    :host-context(html.dark-theme) .pub-dropdown-menu a:hover,
    :host-context(html[data-theme="dark"]) .pub-dropdown-menu a:hover {
      background: rgba(16, 185, 129, 0.12);
      color: #10B981;
    }
    .navbar-left {
      display: flex;
      align-items: center;
      gap: 1rem;
    }
    .btn-hamburger {
      width: 40px;
      height: 40px;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 8px;
      display: flex;
      flex-direction: column;
      justify-content: center;
      align-items: center;
      gap: 4.5px;
      cursor: pointer;
      padding: 0;
      transition: all 0.2s ease;
    }
    .btn-hamburger:hover {
      background: var(--color-cyan-subtle);
      border-color: var(--color-cyan);
    }
    .hamburger-line {
      width: 20px;
      height: 2px;
      background-color: var(--color-charcoal);
      border-radius: 2px;
      transition: all 0.2s ease;
    }
    .btn-hamburger:hover .hamburger-line {
      background-color: var(--color-cyan);
    }

    .navbar-brand {
      display: flex;
      align-items: center;
      gap: 0.65rem;
      text-decoration: none;
    }
    .brand-logo-badge {
      width: 34px;
      height: 34px;
      background: linear-gradient(135deg, var(--color-charcoal) 0%, var(--color-slate) 100%);
      color: #FFFFFF;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 1rem;
      letter-spacing: -0.02em;
      box-shadow: 0 2px 6px rgba(65, 63, 61, 0.2);
    }
    .brand-text {
      display: flex;
      flex-direction: column;
    }
    .brand-title {
      font-size: 1.1rem;
      font-weight: 800;
      color: var(--color-charcoal);
      letter-spacing: -0.02em;
    }
    .brand-subtitle {
      font-size: 0.7rem;
      color: var(--color-slate);
      font-weight: 500;
    }

    .navbar-center {
      display: flex;
      align-items: center;
    }
    .btn-quick-post {
      background-color: var(--color-cyan-subtle);
      color: #0E7F8F;
      font-size: 0.825rem;
      font-weight: 700;
      padding: 0.35rem 0.85rem;
      border-radius: 6px;
      border: 1px solid rgba(28, 184, 205, 0.3);
      text-decoration: none;
      transition: all 0.2s ease;
    }
    .btn-quick-post:hover {
      background-color: var(--color-cyan);
      color: #FFFFFF;
    }

    .auth-box {
      display: flex;
      align-items: center;
      gap: 0.65rem;
    }
    .theme-toggle-btn {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 20px;
      padding: 0.28rem 0.7rem;
      display: inline-flex;
      align-items: center;
      gap: 0.35rem;
      color: var(--color-charcoal);
      font-size: 0.8rem;
      font-weight: 700;
      cursor: pointer;
      transition: all 0.2s ease;
    }
    .theme-toggle-btn:hover {
      border-color: var(--color-cyan);
      background: var(--color-cyan-subtle);
    }
    .theme-icon {
      font-size: 0.9rem;
      line-height: 1;
    }
    @media (max-width: 640px) {
      .theme-label { display: none; }
    }
    .lang-select-wrap {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 20px;
      padding: 0.25rem 0.6rem;
      display: inline-flex;
      align-items: center;
      gap: 0.3rem;
      transition: all 0.2s ease;
    }
    .lang-select-wrap:hover,
    .lang-select-wrap:focus-within {
      background: var(--color-cyan-subtle);
      border-color: var(--color-cyan);
    }
    .lang-globe {
      font-size: 0.9rem;
      line-height: 1;
    }
    .lang-select {
      border: none;
      background: transparent;
      font-size: 0.825rem;
      font-weight: 700;
      color: var(--color-charcoal);
      cursor: pointer;
      outline: none;
      padding-right: 0.15rem;
      font-family: inherit;
    }
    .lang-select-wrap:hover .lang-select {
      color: #0E7F8F;
    }
    .guest-actions {
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .user-session {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      position: relative;
    }

    /* Notifications Dropdown */
    .notification-wrapper {
      position: relative;
    }
    .btn-bell {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      border-radius: 50%;
      width: 36px;
      height: 36px;
      display: flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      font-size: 1rem;
      position: relative;
      transition: all 0.2s ease;
    }
    .btn-bell:hover {
      background: rgba(28, 184, 205, 0.1);
      border-color: var(--color-cyan);
    }
    .badge-bell-count {
      position: absolute;
      top: -3px;
      right: -3px;
      background: var(--color-danger);
      color: #FFFFFF;
      font-size: 0.75rem;
      font-weight: 800;
      border-radius: 10px;
      padding: 0.12rem 0.4rem;
      line-height: 1;
    }
    .notification-dropdown {
      position: absolute;
      right: 0;
      top: 48px;
      width: 340px;
      background: var(--color-surface);
      border: 1px solid var(--color-border);
      border-radius: 10px;
      box-shadow: 0 10px 25px rgba(0,0,0,0.12);
      z-index: 1001;
      overflow: hidden;
    }
    .dropdown-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0.85rem 1rem;
      background: var(--color-surface-subtle);
      border-bottom: 1px solid var(--color-border);
    }
    .dropdown-header h4 {
      margin: 0;
      font-size: 0.9375rem;
      color: var(--color-charcoal);
    }
    .btn-mark-all {
      background: none;
      border: none;
      color: var(--color-cyan);
      font-size: 0.75rem;
      font-weight: 700;
      cursor: pointer;
    }
    .notifications-list {
      max-height: 320px;
      overflow-y: auto;
    }
    .notification-item {
      padding: 0.75rem 1rem;
      border-bottom: 1px solid var(--color-border);
      cursor: pointer;
      transition: background 0.15s ease;
    }
    .notification-item:hover {
      background: var(--color-surface-subtle);
    }
    .notification-item.unread {
      background: rgba(28, 184, 205, 0.05);
      border-left: 3px solid var(--color-cyan);
    }
    .item-title {
      font-size: 0.875rem;
      font-weight: 700;
      color: var(--color-charcoal);
      margin-bottom: 0.2rem;
    }
    .btn-dismiss-notif {
      background: none;
      border: none;
      color: #94A3B8;
      font-size: 0.75rem;
      cursor: pointer;
      padding: 0 0.2rem;
      line-height: 1;
      border-radius: 4px;
      transition: all 0.15s ease;
    }
    .btn-dismiss-notif:hover {
      color: #EF4444;
      background: #FEE2E2;
    }
    .item-body {
      font-size: 0.8125rem;
      color: var(--color-slate);
      line-height: 1.4;
      margin-bottom: 0.3rem;
    }
    .item-time {
      font-size: 0.75rem;
      color: var(--color-taupe);
    }
    .empty-notifications {
      padding: 1.5rem;
      text-align: center;
      color: var(--color-slate);
      font-size: 0.875rem;
    }

    /* Profile Trigger & Dropdown Menu */
    .profile-dropdown-wrapper {
      position: relative;
    }
    .dropdown-backdrop {
      position: fixed;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      z-index: 1000;
      background: transparent;
    }
    .user-profile-pill {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.25rem 0.65rem 0.25rem 0.45rem;
      border-radius: 20px;
      cursor: pointer;
      transition: all 0.2s ease;
      position: relative;
      z-index: 1001;
    }
    .user-profile-pill:hover, .user-profile-pill.active {
      border-color: var(--color-cyan);
      background: var(--color-surface);
      box-shadow: 0 2px 6px rgba(28, 184, 205, 0.12);
    }
    .user-avatar {
      width: 26px;
      height: 26px;
      background: var(--color-charcoal);
      color: #FFFFFF;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 0.75rem;
    }
    .user-meta {
      display: flex;
      flex-direction: column;
      text-align: left;
    }
    .user-name {
      font-size: 0.825rem;
      font-weight: 700;
      color: var(--color-charcoal);
      line-height: 1.25;
      display: flex;
      align-items: center;
      gap: 0.25rem;
    }
    .verified-check {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 14px;
      height: 14px;
      background: #10B981;
      color: #FFFFFF;
      border-radius: 50%;
      font-size: 0.625rem;
      font-weight: 900;
    }
    .user-role-badge {
      font-size: 0.6875rem;
      color: var(--color-cyan);
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.025em;
    }
    .profile-caret {
      font-size: 0.75rem;
      color: var(--color-slate);
      transition: transform 0.2s ease;
      margin-left: 0.15rem;
    }
    .profile-caret.rotated {
      transform: rotate(180deg);
    }

    /* Profile Dropdown Menu */
    .profile-dropdown {
      position: absolute;
      right: 0;
      top: 48px;
      width: 290px;
      background: var(--color-surface);
      border: 1px solid var(--color-border);
      border-radius: 12px;
      box-shadow: 0 10px 25px rgba(0, 0, 0, 0.12);
      z-index: 1002;
      overflow: hidden;
      animation: fadeInDown 0.18s ease-out;
    }
    @keyframes fadeInDown {
      from { opacity: 0; transform: translateY(-6px); }
      to { opacity: 1; transform: translateY(0); }
    }
    .profile-dropdown-header {
      padding: 1rem 1.15rem;
      display: flex;
      align-items: center;
      gap: 0.85rem;
      background: var(--color-surface-subtle);
    }
    .profile-dropdown-avatar {
      width: 42px;
      height: 42px;
      background: linear-gradient(135deg, var(--color-charcoal) 0%, var(--color-slate) 100%);
      color: #FFFFFF;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 1.1rem;
      flex-shrink: 0;
    }
    .profile-dropdown-info {
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      overflow: hidden;
    }
    .profile-user-name {
      font-size: 0.9375rem;
      font-weight: 700;
      color: var(--color-charcoal);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .profile-user-email {
      font-size: 0.8125rem;
      color: var(--color-slate);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .profile-tags {
      display: flex;
      gap: 0.35rem;
      margin-top: 0.2rem;
      flex-wrap: wrap;
    }
    .role-tag {
      font-size: 0.75rem;
      font-weight: 700;
      background: var(--color-cyan-subtle);
      color: #0E7F8F;
      padding: 0.15rem 0.5rem;
      border-radius: 4px;
      text-transform: uppercase;
      letter-spacing: 0.025em;
    }
    .verif-tag {
      font-size: 0.75rem;
      font-weight: 700;
      background: rgba(105, 113, 132, 0.1);
      color: var(--color-slate);
      padding: 0.15rem 0.5rem;
      border-radius: 4px;
    }
    .verif-tag.verified {
      background: rgba(16, 185, 129, 0.12);
      color: #059669;
    }
    .dropdown-separator {
      height: 1px;
      background-color: var(--color-border);
    }
    .profile-dropdown-links {
      padding: 0.4rem 0;
      display: flex;
      flex-direction: column;
    }
    .profile-menu-item {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.65rem 1.15rem;
      color: var(--color-charcoal);
      font-size: 0.865rem;
      font-weight: 600;
      text-decoration: none;
      transition: background 0.15s ease, color 0.15s ease;
      background: none;
      border: none;
      width: 100%;
      text-align: left;
      cursor: pointer;
    }
    .profile-menu-item:hover {
      background: var(--color-surface-subtle);
      color: var(--color-cyan);
    }
    .p-icon {
      font-size: 1rem;
      width: 20px;
      text-align: center;
    }
    .btn-signout-action {
      color: var(--color-danger);
      padding: 0.75rem 1.15rem;
    }
    .btn-signout-action:hover {
      background: rgba(211, 47, 47, 0.08);
      color: var(--color-danger);
    }

    @media (max-width: 600px) {
      .brand-subtitle, .navbar-center {
        display: none;
      }
    }

    .incoming-call-banner {
      position: fixed;
      top: 76px;
      left: 50%;
      transform: translateX(-50%);
      z-index: 1200;
      background: linear-gradient(135deg, #0E7F8F 0%, #095965 100%);
      color: #FFFFFF;
      padding: 0.75rem 1.25rem;
      border-radius: 14px;
      box-shadow: 0 12px 30px rgba(0, 0, 0, 0.25);
      display: flex;
      align-items: center;
      gap: 1.25rem;
      flex-wrap: wrap;
      max-width: 92vw;
    }
    .call-banner-left {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      font-size: 0.9rem;
    }
    .call-pulse-dot {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      background: #4ADE80;
      box-shadow: 0 0 0 4px rgba(74, 222, 128, 0.3);
    }
    .call-banner-actions {
      display: flex;
      gap: 0.5rem;
    }
    .btn-call-accept {
      background: #10B981;
      color: #FFFFFF;
      border: none;
      border-radius: 8px;
      padding: 0.4rem 0.85rem;
      font-weight: 700;
      cursor: pointer;
    }
    .btn-call-decline {
      background: rgba(255, 255, 255, 0.16);
      color: #FFFFFF;
      border: 1px solid rgba(255, 255, 255, 0.35);
      border-radius: 8px;
      padding: 0.4rem 0.75rem;
      font-weight: 600;
      cursor: pointer;
    }
  `]
})
export class NavbarComponent implements OnInit, OnDestroy {
  currentUser: User | null = null;
  unreadNotificationsCount = 0;
  unreadMessagesCount = 0;
  notifications: NotificationItem[] = [];
  showNotifications = false;
  showProfileDropdown = false;
  incomingCall: RealtimeCallSignalEvent | null = null;

  private pollSub?: Subscription;
  private notifSub?: Subscription;
  private callSub?: Subscription;

  constructor(
    public sidebarService: SidebarService,
    public authService: AuthService,
    private apiService: ApiService,
    public i18n: I18nService,
    public themeService: ThemeService,
    private router: Router,
    private realtimeService: RealtimeService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(u => {
      this.currentUser = u;
      if (u) {
        this.fetchAlerts();
      } else {
        this.notifications = [];
        this.unreadNotificationsCount = 0;
        this.unreadMessagesCount = 0;
        this.showProfileDropdown = false;
        this.incomingCall = null;
      }
    });

    this.notifSub = this.realtimeService.notification$.subscribe(notif => {
      this.notifications = [notif as NotificationItem, ...this.notifications.filter(n => n.id !== notif.id)];
      if (notif.type === 'MESSAGE') {
        this.unreadMessagesCount++;
      } else {
        this.unreadNotificationsCount++;
      }
      this.toastService.info(notif.message, notif.title);
    });

    this.callSub = this.realtimeService.callSignal$.subscribe(sig => {
      if (sig.signalType === 'CALL_RINGING') {
        this.incomingCall = sig;
        this.realtimeService.playIncomingCallTone();
      } else if (sig.signalType === 'CALL_ENDED' || sig.signalType === 'CALL_DECLINED') {
        if (this.incomingCall?.threadId === sig.threadId) {
          this.incomingCall = null;
        }
      }
    });

    // Fallback refresh every 30s in addition to WebSocket push
    this.pollSub = interval(30000).subscribe(() => {
      if (this.currentUser && this.authService.token) {
        this.fetchAlerts();
      }
    });
  }

  acceptIncomingCall(): void {
    if (!this.incomingCall) return;
    const call = this.incomingCall;
    this.incomingCall = null;
    if (call.threadId) {
      this.apiService.sendCallSignal(call.threadId, 'CALL_ACCEPTED', call.roomUrl).subscribe({ next: () => {}, error: () => {} });
    }
    if (call.roomUrl) {
      window.open(call.roomUrl, '_blank', 'noopener,noreferrer,width=1280,height=800');
    }
    this.router.navigate(['/messages'], { queryParams: { threadId: call.threadId } });
  }

  declineIncomingCall(): void {
    if (!this.incomingCall) return;
    const call = this.incomingCall;
    this.incomingCall = null;
    if (call.threadId) {
      this.apiService.sendCallSignal(call.threadId, 'CALL_DECLINED', call.roomUrl).subscribe({ next: () => {}, error: () => {} });
    }
  }

  ngOnDestroy(): void {
    if (this.pollSub) {
      this.pollSub.unsubscribe();
    }
    this.notifSub?.unsubscribe();
    this.callSub?.unsubscribe();
  }

  toggleSidebar(): void {
    this.sidebarService.toggle();
  }

  toggleProfileDropdown(): void {
    this.showProfileDropdown = !this.showProfileDropdown;
    if (this.showProfileDropdown) {
      this.showNotifications = false;
    }
  }

  toggleNotificationDropdown(): void {
    this.showNotifications = !this.showNotifications;
    if (this.showNotifications) {
      this.showProfileDropdown = false;
      this.fetchAlerts();
    }
  }

  fetchAlerts(): void {
    if (!this.authService.token) {
      return;
    }

    this.apiService.getUnreadNotificationCount().subscribe({
      next: (res) => this.unreadNotificationsCount = res.unreadCount,
      error: () => {}
    });

    this.apiService.getUnreadMessageCount().subscribe({
      next: (res) => this.unreadMessagesCount = res.unreadCount,
      error: () => {}
    });

    this.apiService.getMyNotifications().subscribe({
      next: (res) => this.notifications = res || [],
      error: () => {}
    });
  }

  openNotification(n: NotificationItem): void {
    // Once seen/clicked, mark read on backend and remove immediately from notifications list
    this.apiService.markNotificationRead(n.id).subscribe(() => {
      this.notifications = this.notifications.filter(item => item.id !== n.id);
      if (!n.isRead && this.unreadNotificationsCount > 0) {
        this.unreadNotificationsCount--;
      }
    });
    this.showNotifications = false;
    if (n.linkUrl) {
      this.router.navigateByUrl(n.linkUrl);
    }
  }

  dismissNotification(event: Event, n: NotificationItem): void {
    event.stopPropagation();
    this.apiService.deleteNotification(n.id).subscribe(() => {
      this.notifications = this.notifications.filter(item => item.id !== n.id);
      if (!n.isRead && this.unreadNotificationsCount > 0) {
        this.unreadNotificationsCount--;
      }
    });
  }

  markAllAsRead(): void {
    this.apiService.markAllNotificationsRead().subscribe(() => {
      // User requested seen & read notifications to be removed
      this.notifications = [];
      this.unreadNotificationsCount = 0;
    });
  }

  toggleLanguage(): void {
    this.i18n.toggleLanguage();
  }

  onLanguageSelect(lang: Language): void {
    if (lang) {
      this.i18n.setLanguage(lang);
    }
  }

  onLanguageChange(event: Event): void {
    const select = event.target as HTMLSelectElement | null;
    if (select?.value) {
      this.i18n.setLanguage(select.value as Language);
    }
  }

  isSeeker(): boolean {
    return this.authService.isSeeker();
  }

  isProvider(): boolean {
    return this.authService.isProvider();
  }

  isPureSeeker(): boolean {
    return this.authService.isSeeker() && !this.authService.isProvider();
  }

  isPureProvider(): boolean {
    return this.authService.isProvider() && !this.authService.isSeeker();
  }

  isAdmin(): boolean {
    return this.authService.isAdmin();
  }

  onLogout(): void {
    this.showProfileDropdown = false;
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
