import { Component, signal, inject, effect, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet, Router, NavigationEnd } from '@angular/router';
import { filter } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { NavbarComponent } from './components/navbar/navbar.component';
import { SidebarComponent } from './components/sidebar/sidebar.component';
import { FooterComponent } from './components/footer/footer.component';
import { ToastContainerComponent } from './components/toast-container/toast-container.component';
import { SidebarService } from './services/sidebar.service';
import { ThemeService } from './services/theme.service';
import { I18nService } from './services/i18n.service';
import { DomTranslationService } from './services/dom-translation.service';
import { environment } from '../environments/environment';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, NavbarComponent, SidebarComponent, FooterComponent, ToastContainerComponent],
  template: `
    <div class="app-shell">
      <a class="skip-link" href="#main-content">Skip to content</a>
      <div *ngIf="isOffline()" style="background:#b91c1c;color:#fff;padding:8px 16px;text-align:center;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;gap:12px;z-index:9999;">
        <span>You are currently offline. Some features may be unavailable.</span>
        <button type="button" (click)="retryConnection()" style="background:#fff;color:#b91c1c;border:none;border-radius:6px;padding:3px 10px;font-size:12px;font-weight:700;cursor:pointer;">Retry</button>
      </div>
      <app-toast-container></app-toast-container>
      <app-navbar></app-navbar>
      <div class="app-body">
        <!-- Sidebar strictly disabled on landing, login, register, and browse -->
        <app-sidebar *ngIf="sidebarService.isAllowedOnCurrentRoute()"></app-sidebar>

        <div
          class="main-viewport"
          [class.sidebar-docked]="sidebarService.isAllowedOnCurrentRoute() && sidebarService.isOpen()">
          <main id="main-content" class="main-content" tabindex="-1">
            <router-outlet></router-outlet>
          </main>
          <!-- Footer ONLY rendered on landing page ('/') and removed from all other pages -->
          <app-footer *ngIf="isLandingPage()"></app-footer>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .app-shell {
      display: flex;
      flex-direction: column;
      min-height: 100vh;
      background-color: var(--color-bg);
    }
    .app-body {
      display: flex;
      flex: 1 0 auto;
      position: relative;
      padding-top: 72px; /* Fixed static navbar height offset */
    }
    .main-viewport {
      display: flex;
      flex-direction: column;
      flex: 1 1 0%;
      min-width: 0;
      transition: margin-left 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    }
    .main-content {
      flex: 1 0 auto;
      min-height: calc(100vh - 72px);
    }
    @media (min-width: 1024px) {
      .main-viewport.sidebar-docked {
        margin-left: 260px;
      }
    }
  `]
})
export class AppComponent implements OnInit, OnDestroy {
  private router = inject(Router);
  private http = inject(HttpClient);
  readonly isLandingPage = signal<boolean>(true);
  private keepAliveInterval: any;
  readonly isOffline = signal<boolean>(typeof navigator !== 'undefined' ? !navigator.onLine : false);

  constructor(
    public sidebarService: SidebarService,
    public themeService: ThemeService,
    private i18n: I18nService,
    private domTranslation: DomTranslationService
  ) {
    const initialUrl = this.getEffectiveUrl();
    this.updateRouteState(initialUrl);
    this.sidebarService.updateRouteState(initialUrl);

    effect(() => {
      // Track active language signal so DOM auto-translator re-runs on every language change
      this.i18n.lang();
      this.domTranslation.scheduleScan(50);
    });

    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd)
    ).subscribe(e => {
      const url = e.urlAfterRedirects || e.url;
      this.updateRouteState(url);
      this.sidebarService.updateRouteState(url);
      this.domTranslation.scheduleScan(120);
    });
  }

  ngOnInit(): void {
    if (typeof window !== 'undefined') {
      window.addEventListener('offline', () => this.isOffline.set(true));
      window.addEventListener('online', () => this.isOffline.set(false));
    }
    this.domTranslation.start();
    // Ping backend every 10 minutes to prevent Render free-tier cold start (sleeps after 15min idle)
    const backendRoot = environment.apiUrl.replace('/api/v1', '');
    const ping = () => this.http.get(`${backendRoot}/actuator/health`, { responseType: 'json' })
      .subscribe({ error: () => {} }); // silent – just keeping it warm
    ping(); // immediate first ping on page load
    this.keepAliveInterval = setInterval(ping, 10 * 60 * 1000); // every 10 min
  }

  ngOnDestroy(): void {
    if (this.keepAliveInterval) clearInterval(this.keepAliveInterval);
  }

  retryConnection(): void {
    if (typeof window !== 'undefined') {
      this.isOffline.set(!navigator.onLine);
      if (navigator.onLine) {
        window.location.reload();
      }
    }
  }

  private getEffectiveUrl(): string {
    if (this.router.url && this.router.url !== '/' && this.router.url !== '') {
      return this.router.url;
    }
    if (typeof window !== 'undefined' && window.location) {
      return window.location.pathname || '/';
    }
    return this.router.url || '/';
  }

  private updateRouteState(url: string): void {
    const raw = (url || this.getEffectiveUrl() || '').split('?')[0].split('#')[0].toLowerCase().trim();
    const cleanUrl = raw.length > 1 && raw.endsWith('/') ? raw.slice(0, -1) : raw;
    this.isLandingPage.set(cleanUrl === '' || cleanUrl === '/' || cleanUrl === '/index.html');
  }
}
