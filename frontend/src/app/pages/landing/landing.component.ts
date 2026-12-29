import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { I18nService } from '../../services/i18n.service';
import { Listing, User } from '../../models/models';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <div class="landing-page">
      <!-- Hero Section with Dahlia styling -->
      <section class="hero-section">
        <div class="container hero-container">
          <div class="hero-content">
            <div class="hero-badge">
              <span class="badge-dot"></span> {{ i18n.t('hero.badge') }}
            </div>
            <h1 class="hero-title">
              {{ i18n.t('hero.titlePrefix') }}<span class="highlight-cyan">{{ i18n.t('hero.titleHighlight') }}</span>
            </h1>
            <p class="hero-subtitle">
              {{ i18n.t('hero.subtitle') }}
            </p>

            <!-- Social proof avatar stack of happy workers & professionals -->
            <div class="hero-social-proof">
              <div class="avatar-stack">
                <img src="/images/workplace/avatar-user1.jpg" alt="Active Developer" class="avatar-sm" />
                <img src="/images/workplace/avatar-user2.jpg" alt="Hiring Client" class="avatar-sm" />
                <img src="/images/workplace/avatar-user3.jpg" alt="Tech Lead" class="avatar-sm" />
                <img src="/images/workplace/avatar-user4.jpg" alt="Freelancer" class="avatar-sm" />
              </div>
              <div class="proof-text">
                <div class="stars">★★★★★ <span class="rating-num">4.9/5</span></div>
                <span>{{ i18n.translate('Trusted by Ethiopian developers, tradespeople & clients', 'በኢትዮጵያ ባለሙያዎች እና አሰሪዎች የታመነ') }}</span>
              </div>
            </div>

            <!-- Visitor Actions (When logged out) -->
            <div *ngIf="!currentUser" class="hero-actions">
              <a routerLink="/register" class="btn btn-primary btn-lg">{{ i18n.t('hero.createAccBtn') }}</a>
              <a routerLink="/login" class="btn btn-dark btn-lg">{{ i18n.t('hero.signInBtn') }}</a>
              <a routerLink="/browse" class="btn btn-outline btn-lg">{{ i18n.t('hero.exploreBtn') }}</a>
            </div>

            <!-- Authenticated Actions (When logged in) -->
            <div *ngIf="currentUser" class="hero-auth-banner">
              <div class="auth-welcome-text">
                {{ i18n.translate('Signed in as', 'በዚህ ስም ገብተዋል፡') }} <strong>{{ currentUser.fullName || currentUser.email }}</strong> ({{ currentUser.roles.join(', ') }})
              </div>
              <div class="hero-actions" style="margin-bottom: 0;">
                <a *ngIf="isSeeker()" routerLink="/listings/my" class="btn btn-primary">{{ i18n.t('nav.myListings') }}</a>
                <a *ngIf="isSeeker()" routerLink="/listings/new" class="btn btn-dark">+ {{ i18n.t('nav.postListing') }}</a>
                <a *ngIf="isProvider()" routerLink="/recommended" class="btn btn-primary">{{ i18n.t('nav.recommended') }}</a>
                <a *ngIf="isProvider()" routerLink="/profile/provider" class="btn btn-dark">{{ i18n.t('nav.profile') }}</a>
                <a *ngIf="isAdmin()" routerLink="/admin" class="btn btn-primary">{{ i18n.t('nav.admin') }}</a>
                <a routerLink="/browse" class="btn btn-outline">{{ i18n.t('nav.browse') }}</a>
              </div>
            </div>

            <div class="hero-stats">
              <div class="stat-item">
                <div class="stat-value">{{ i18n.t('hero.stat1Val') }}</div>
                <div class="stat-label">{{ i18n.t('hero.stat1Label') }}</div>
              </div>
              <div class="stat-divider"></div>
              <div class="stat-item">
                <div class="stat-value">{{ i18n.t('hero.stat2Val') }}</div>
                <div class="stat-label">{{ i18n.t('hero.stat2Label') }}</div>
              </div>
              <div class="stat-divider"></div>
              <div class="stat-item">
                <div class="stat-value">{{ i18n.t('hero.stat3Val') }}</div>
                <div class="stat-label">{{ i18n.t('hero.stat3Label') }}</div>
              </div>
            </div>
          </div>

          <!-- Hero Visual: Explainable AI Match Preview -->
          <div class="hero-visual">
            <div class="match-card-preview">
              <div class="preview-header">
                <div class="preview-tag">{{ i18n.t('preview.tag') }}</div>
                <div class="match-pill">{{ i18n.t('preview.matchScore') }}</div>
              </div>
              <h3 class="preview-name">{{ i18n.t('preview.candidateTitle') }}</h3>
              <p class="preview-desc">{{ i18n.t('preview.candidateBio') }}</p>

              <div class="factor-preview-list">
                <div class="factor-row">
                  <div class="factor-header">
                    <span>{{ i18n.t('preview.factorSkill') }}</span>
                    <span class="factor-val">0.92</span>
                  </div>
                  <div class="factor-bar"><div class="factor-progress" style="width: 92%"></div></div>
                </div>
                <div class="factor-row">
                  <div class="factor-header">
                    <span>{{ i18n.t('preview.factorAvail') }}</span>
                    <span class="factor-val">1.00</span>
                  </div>
                  <div class="factor-bar"><div class="factor-progress" style="width: 100%"></div></div>
                </div>
                <div class="factor-row">
                  <div class="factor-header">
                    <span>{{ i18n.t('preview.factorSem') }}</span>
                    <span class="factor-val">0.89</span>
                  </div>
                  <div class="factor-bar"><div class="factor-progress" style="width: 89%"></div></div>
                </div>
              </div>

              <div class="preview-footer">
                <span class="model-badge">{{ i18n.t('preview.model') }}</span>
                <span class="latency-badge">18ms</span>
              </div>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>

      <!-- Own Your Responsibility Section -->
      <section class="ownership-section">
        <div class="container">
          <div class="section-header text-center">
            <h2 class="section-title">{{ i18n.t('own.title') }}</h2>
            <p class="section-subtitle">{{ i18n.t('own.subtitle') }}</p>
          </div>

          <div class="ownership-grid">
            <!-- For Seekers / Clients -->
            <div class="ownership-card seeker-theme" (click)="selectAudience('SEEKER')" role="button" tabindex="0">
              <div class="card-hero-media">
                <img src="/images/workplace/employer-team.jpg" alt="Active Employer Workspace" class="card-hero-img" />
                <div class="media-overlay">
                  <span class="media-badge">🏢 Active Employer Workspace</span>
                  <span class="media-vibe-tag">👥 Team Collaboration</span>
                </div>
              </div>
              <div class="ownership-badge">{{ i18n.t('own.seekerBadge') }}</div>

              <h3 class="ownership-title">{{ i18n.t('own.seekerTitle') }}</h3>
              <p class="ownership-desc">
                {{ i18n.t('own.seekerDesc') }}
              </p>
              <ul class="ownership-features">
                <li>{{ i18n.t('own.seekerF1') }}</li>
                <li>{{ i18n.t('own.seekerF2') }}</li>
                <li>{{ i18n.t('own.seekerF3') }}</li>
              </ul>
              <div class="ownership-action">
                <a *ngIf="!currentUser" routerLink="/register" [queryParams]="{ role: 'SEEKER' }" (click)="$event.stopPropagation()" class="btn btn-primary btn-block">
                  {{ i18n.t('own.seekerBtn') }} →
                </a>
                <a *ngIf="currentUser && isSeeker()" routerLink="/listings/new" (click)="$event.stopPropagation()" class="btn btn-primary btn-block">+ {{ i18n.t('nav.postListing') }}</a>
                <a *ngIf="currentUser && !isSeeker()" routerLink="/browse" (click)="$event.stopPropagation()" class="btn btn-outline btn-block">{{ i18n.t('nav.browse') }}</a>
              </div>
            </div>

            <!-- For Providers / Freelancers -->
            <div class="ownership-card provider-theme" (click)="selectAudience('PROVIDER')" role="button" tabindex="0">
              <div class="card-hero-media">
                <img src="/images/workplace/happy-girl-coder.jpg" alt="Happy Ethiopian Woman Developer & Freelancer" class="card-hero-img" />
                <div class="media-overlay">
                  <span class="media-badge">✨ Verified Provider Studio</span>
                  <span class="media-vibe-tag">💻 Passionate Working Vibe</span>
                </div>
              </div>
              <div class="ownership-badge">{{ i18n.t('own.providerBadge') }}</div>

              <h3 class="ownership-title">{{ i18n.t('own.providerTitle') }}</h3>
              <p class="ownership-desc">
                {{ i18n.t('own.providerDesc') }}
              </p>
              <ul class="ownership-features">
                <li>{{ i18n.t('own.providerF1') }}</li>
                <li>{{ i18n.t('own.providerF2') }}</li>
                <li>{{ i18n.t('own.providerF3') }}</li>
              </ul>
              <div class="ownership-action">
                <a *ngIf="!currentUser" routerLink="/register" [queryParams]="{ role: 'PROVIDER' }" (click)="$event.stopPropagation()" class="btn btn-dark btn-block">
                  {{ i18n.t('own.providerBtn') }} →
                </a>
                <a *ngIf="currentUser && isProvider()" routerLink="/recommended" (click)="$event.stopPropagation()" class="btn btn-dark btn-block">{{ i18n.t('nav.recommended') }}</a>
                <a *ngIf="currentUser && !isProvider()" routerLink="/browse" (click)="$event.stopPropagation()" class="btn btn-outline btn-block">{{ i18n.t('nav.browse') }}</a>
              </div>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>

      <!-- Interactive Ethiopian Working Environment & Community Vibes -->
      <section class="workplace-vibe-section">
        <div class="container">
          <div class="section-header text-center">
            <div class="section-tag-pill">
              <span>🌟 {{ i18n.translate('MODERN ETHIOPIAN WORK ENVIRONMENT', 'ዘመናዊ የኢትዮጵያ የስራ ድባብ') }}</span>
            </div>
            <h2 class="section-title">
              {{ i18n.translate('Where Real Talent Meets Inspiring Work Culture', 'እውነተኛ ባለሙያዎች ከአበረታች የስራ ባህል ጋር የሚገናኙበት') }}
            </h2>
            <p class="section-subtitle">
              {{ i18n.translate('Explore how developers, tradespeople, remote freelancers, and corporate teams interact and thrive on EthioBridge across Addis Ababa and beyond.', 'በአዲስ አበባ እና በመላው ኢትዮጵያ ያሉ ሶፍትዌር አልሚዎች፣ የሙያ ባለሙያዎች፣ ፍሪላንሰሮች እና ቀጣሪዎች በኢትዮብሪጅ እንዴት ተባብረው እንደሚያድጉ ይመልከቱ።') }}
            </p>
          </div>

          <div class="vibe-gallery-grid">
            <!-- Card 1: Happy Tech Innovator / Girl with Working Vibe -->
            <div class="vibe-card" (click)="selectAudience('PROVIDER')" role="button" tabindex="0" title="Click to register as Provider">
              <div class="vibe-img-wrap">
                <img src="/images/workplace/happy-girl-coder.jpg" alt="Happy Ethiopian Woman Developer with Working Vibe" class="vibe-img" />
                <div class="vibe-overlay-chip top-left">💻 Full-Stack Engineer</div>
                <div class="vibe-overlay-chip bottom-right verified-pill">✓ Fayda ID Verified</div>
              </div>
              <div class="vibe-body">
                <div class="vibe-meta">
                  <span class="vibe-tag">Bole Tech Corridor</span>
                  <span class="vibe-rating">⭐ 4.95 (38 jobs)</span>
                </div>
                <h4 class="vibe-card-title">{{ i18n.translate('High-Energy Tech & Development Studio', 'ከፍተኛ ንቃት ያለው የቴክኖሎጂ እና ሶፍትዌር ስራ') }}</h4>
                <p class="vibe-card-desc">
                  {{ i18n.translate('Ethiopian software engineers, frontend specialists, and cloud architects building high-impact platforms with explainable AI match guarantees.', 'በአዲስ አበባ እና በዓለም አቀፍ ደረጃ ከፍተኛ ጥራት ያላቸውን ሶፍትዌሮች የሚገነቡ ብቁ አልሚዎች።') }}
                </p>
                <div class="vibe-interactive-bar">
                  <span class="interaction-hint">{{ i18n.translate('Click to join as a Provider →', 'እንደ ባለሙያ ለመቀላቀል ይጫኑ →') }}</span>
                </div>
              </div>
            </div>

            <!-- Card 2: Happy Man & Collaborative Employer Team -->
            <div class="vibe-card" (click)="selectAudience('SEEKER')" role="button" tabindex="0" title="Click to register as Client">
              <div class="vibe-img-wrap">
                <img src="/images/workplace/employer-team.jpg" alt="Hiring Team in Modern Ethiopian Office" class="vibe-img" />
                <div class="vibe-overlay-chip top-left">🏢 Agile Employer Studio</div>
                <div class="vibe-overlay-chip bottom-right escrow-pill">🔒 Escrow Protected</div>
              </div>
              <div class="vibe-body">
                <div class="vibe-meta">
                  <span class="vibe-tag">Kazanchis Business Hub</span>
                  <span class="vibe-rating">⚡ 18ms AI Matching</span>
                </div>
                <h4 class="vibe-card-title">{{ i18n.translate('Collaborative Client & Engineering Teams', 'የተቀናጀ የአሰሪዎች እና የኢንጂነሪንግ የስራ ቡድን') }}</h4>
                <p class="vibe-card-desc">
                  {{ i18n.translate('Hiring managers and founders conducting live 1-on-1 video interviews, tracking milestones, and releasing instant payments via Chapa & Telebirr.', 'አሰሪዎች በቀጥታ የቪዲዮ ቃለ-መጠይቅ የሚያደርጉበት እና ክፍያዎችን በቴሌብር እና በቻፓ በደህና የሚፈፅሙበት።') }}
                </p>
                <div class="vibe-interactive-bar">
                  <span class="interaction-hint">{{ i18n.translate('Click to hire talent →', 'ባለሙያዎችን ለመቅጠር ይጫኑ →') }}</span>
                </div>
              </div>
            </div>

            <!-- Card 3: Happy Man Freelancer & Consultant -->
            <div class="vibe-card" (click)="selectAudience('PROVIDER')" role="button" tabindex="0" title="Click to register as Provider">
              <div class="vibe-img-wrap">
                <img src="/images/workplace/happy-man-tech.jpg" alt="Happy Professional Man with Working Vibe" class="vibe-img" />
                <div class="vibe-overlay-chip top-left">☕ Remote Freelance Vibe</div>
                <div class="vibe-overlay-chip bottom-right pro-pill">⭐ Pro Milestone Earner</div>
              </div>
              <div class="vibe-body">
                <div class="vibe-meta">
                  <span class="vibe-tag">Hawassa & Addis Ababa</span>
                  <span class="vibe-rating">⭐ 5.0 (24 reviews)</span>
                </div>
                <h4 class="vibe-card-title">{{ i18n.translate('Flexible Remote Consulting & Strategy', 'ነጻ እና ተለዋዋጭ የርቀት አማካሪነት እና ስራ') }}</h4>
                <p class="vibe-card-desc">
                  {{ i18n.translate('Independent specialists managing milestone contracts with freedom, building transparent credibility and verified customer testimonials.', 'በነጻነት ውሎችን የሚያስተዳድሩ እና መልካም ስማቸውን በታማኝነት የሚያሳድጉ ባለሙያዎች።') }}
                </p>
                <div class="vibe-interactive-bar">
                  <span class="interaction-hint">{{ i18n.translate('Click to join as a Provider →', 'እንደ ባለሙያ ለመቀላቀል ይጫኑ →') }}</span>
                </div>
              </div>
            </div>

            <!-- Card 4: Skilled Vocational Technician & Modern Trades -->
            <div class="vibe-card" (click)="selectAudience('PROVIDER')" role="button" tabindex="0" title="Click to register as Provider">
              <div class="vibe-img-wrap">
                <img src="/images/workplace/skilled-technician.jpg" alt="Skilled Technical Worker with Modern Tools" class="vibe-img" />
                <div class="vibe-overlay-chip top-left">🔧 On-Site Technical Services</div>
                <div class="vibe-overlay-chip bottom-right map-pill">📍 Geotagged Map Active</div>
              </div>
              <div class="vibe-body">
                <div class="vibe-meta">
                  <span class="vibe-tag">All Ethiopian Zones</span>
                  <span class="vibe-rating">🛡️ 100% Inspected</span>
                </div>
                <h4 class="vibe-card-title">{{ i18n.translate('On-Demand Vocational & Engineering Trades', 'ተፈላጊ የሙያ እና የቴክኒክ አገልግሎቶች') }}</h4>
                <p class="vibe-card-desc">
                  {{ i18n.translate('Certified electricians, hardware repair experts, and field technicians connected directly to nearby local emergency service requests.', 'ፈጣን የአካባቢ አገልግሎት ጥሪዎችን ወዲያውኑ ተቀብለው የሚያከናውኑ የቴክኒክ ባለሙያዎች።') }}
                </p>
                <div class="vibe-interactive-bar">
                  <span class="interaction-hint">{{ i18n.translate('Click to view local jobs →', 'የአካባቢ ስራዎችን ለማየት ይጫኑ →') }}</span>
                </div>
              </div>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>

      <!-- Three Pillars Grid -->
      <section class="pillars-section">
        <div class="container">
          <div class="section-header text-center">
            <h2 class="section-title">{{ i18n.t('pillars.title') }}</h2>
            <p class="section-subtitle">{{ i18n.t('pillars.subtitle') }}</p>
          </div>

          <div class="pillars-grid">
            <div class="pillar-card">
              <div class="pillar-icon pillar-icon-job">💼</div>
              <div class="badge badge-job">{{ i18n.translate('Pillar 1', 'ዘርፍ 1') }}</div>
              <h3 class="pillar-name">{{ i18n.t('pillar1.name') }}</h3>
              <p class="pillar-desc">
                {{ i18n.t('pillar1.desc') }}
              </p>
              <a routerLink="/browse" [queryParams]="{type: 'JOB'}" class="pillar-link">{{ i18n.t('pillar1.link') }}</a>
            </div>

            <div class="pillar-card">
              <div class="pillar-icon pillar-icon-freelance">💻</div>
              <div class="badge badge-freelance">{{ i18n.translate('Pillar 2', 'ዘርፍ 2') }}</div>
              <h3 class="pillar-name">{{ i18n.t('pillar2.name') }}</h3>
              <p class="pillar-desc">
                {{ i18n.t('pillar2.desc') }}
              </p>
              <a routerLink="/browse" [queryParams]="{type: 'FREELANCE_PROJECT'}" class="pillar-link">{{ i18n.t('pillar2.link') }}</a>
            </div>

            <div class="pillar-card">
              <div class="pillar-icon pillar-icon-local">🔧</div>
              <div class="badge badge-local">{{ i18n.translate('Pillar 3', 'ዘርፍ 3') }}</div>
              <h3 class="pillar-name">{{ i18n.t('pillar3.name') }}</h3>
              <p class="pillar-desc">
                {{ i18n.t('pillar3.desc') }}
              </p>
              <a routerLink="/browse" [queryParams]="{type: 'LOCAL_SERVICE_REQUEST'}" class="pillar-link">{{ i18n.t('pillar3.link') }}</a>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>

      <!-- Trust & Escrow Platform Guarantee -->
      <section class="trust-guarantee-section">
        <div class="container">
          <div class="section-header text-center">
            <h2 class="section-title">{{ i18n.t('trust.title') }}</h2>
            <p class="section-subtitle">{{ i18n.t('trust.subtitle') }}</p>
          </div>

          <div class="trust-grid">
            <div class="trust-box">
              <div class="trust-icon">🪪</div>
              <h4>{{ i18n.t('trust.faydaTitle') }}</h4>
              <p>{{ i18n.t('trust.faydaDesc') }}</p>
            </div>
            <div class="trust-box">
              <div class="trust-icon">💳</div>
              <h4>{{ i18n.t('trust.escrowTitle') }}</h4>
              <p>{{ i18n.t('trust.escrowDesc') }}</p>
            </div>
            <div class="trust-box">
              <div class="trust-icon">⚖️</div>
              <h4>{{ i18n.t('trust.disputeTitle') }}</h4>
              <p>{{ i18n.t('trust.disputeDesc') }}</p>
            </div>
            <div class="trust-box">
              <div class="trust-icon">✦</div>
              <h4>{{ i18n.t('trust.fairnessTitle') }}</h4>
              <p>{{ i18n.t('trust.fairnessDesc') }}</p>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>

      <!-- Featured Recent Listings -->
      <section class="featured-section" *ngIf="recentListings.length > 0">
        <div class="container">
          <div class="flex justify-between items-center" style="margin-bottom: 2rem;">
            <div>
              <h2>{{ i18n.t('recent.title') }}</h2>
              <p>{{ i18n.t('recent.subtitle') }}</p>
            </div>
            <a routerLink="/browse" class="btn btn-secondary">{{ i18n.t('recent.viewAll') }}</a>
          </div>

          <div class="listings-grid">
            <div *ngFor="let l of recentListings" class="card listing-item-card" [class.card-featured]="isListingFeatured(l)">
              <div class="listing-top">
                <div class="flex items-center gap-2">
                  <span *ngIf="isListingFeatured(l)" class="badge-featured">
                    ⭐ {{ i18n.translate('FEATURED', 'ልዩ') }}
                  </span>
                  <span class="badge" [ngClass]="{
                    'badge-job': l.listingType === 'JOB',
                    'badge-freelance': l.listingType === 'FREELANCE_PROJECT',
                    'badge-local': l.listingType === 'LOCAL_SERVICE_REQUEST'
                  }">
                    {{ l.listingType === 'JOB' ? i18n.translate('Job', 'መደበኛ ስራ') : l.listingType === 'FREELANCE_PROJECT' ? i18n.translate('Freelance', 'ፍሪላንስ') : i18n.translate('Local Service', 'የአካባቢ አገልግሎት') }}
                  </span>
                </div>
                <span class="badge badge-status-open">{{ i18n.translateStatus(l.status) }}</span>
              </div>
              <h3 class="listing-card-title">
                <a [routerLink]="['/listings', l.id]">{{ l.title }}</a>
              </h3>
              <p class="listing-card-desc">{{ l.description | slice:0:110 }}...</p>

              <div class="listing-skills-row" *ngIf="l.skills && l.skills.length > 0">
                <span *ngFor="let s of l.skills | slice:0:3" class="skill-chip">
                  {{ s.skillName }}
                </span>
                <span *ngIf="l.skills.length > 3" class="skill-chip-more">+{{ l.skills.length - 3 }}</span>
              </div>

              <div class="listing-card-footer">
                <div class="listing-rate">
                  <span *ngIf="l.budgetMax">{{ l.budgetMin ? l.budgetMin + ' - ' : '' }}{{ l.budgetMax }} {{ i18n.translateCurrency(l.currency) }}</span>
                  <span *ngIf="!l.budgetMax">{{ i18n.t('recent.negotiable') }}</span>
                </div>
                <div class="listing-btns">
                  <button (click)="onDetailsClick(l)" class="btn btn-outline btn-sm">
                    {{ i18n.t('recent.details') }}
                  </button>
                  <button (click)="onApplyClick(l)" class="btn btn-primary btn-sm">
                    {{ isSeeker() ? i18n.translate('Applications', 'ማመልከቻዎች') : i18n.translate('Apply Now', 'አመልክት') }}
                  </button>
                </div>
              </div>
            </div>
          </div>

          <div style="text-align: center; margin-top: 2rem;">
            <a [routerLink]="currentUser ? '/browse' : '/login'" class="btn btn-primary" style="padding: 0.7rem 1.75rem; font-weight: 700;">
              {{ currentUser ? i18n.translate('View All Opportunities', 'ሁሉንም እድሎች ይመልከቱ') : i18n.translate('Sign In to View More Opportunities', 'ተጨማሪ እድሎችን ለማየት ይግቡ') }} →
            </a>
          </div>
        </div>
      </section>
    </div>
  `,
  styles: [`
    :host {
      --color-cyan: #146C43;
      --color-cyan-dark: #0F5132;
    }
    :host-context(html.dark-theme),
    :host-context(html[data-theme="dark"]) {
      --color-cyan: #10B981;
      --color-cyan-dark: #059669;
    }
    .landing-page {
      display: flex;
      flex-direction: column;
      gap: 4rem;
      padding-bottom: 5rem;
    }
    .hero-section {
      background: linear-gradient(180deg, #F0F9F4 0%, var(--color-bg) 100%);
      padding: 4.5rem 0 3.5rem;
      border-bottom: 1px solid var(--color-border);
    }
    :host-context(html.dark-theme) .hero-section,
    :host-context(html[data-theme="dark"]) .hero-section {
      background: linear-gradient(180deg, #0F172A 0%, var(--color-bg) 100%);
    }
    .hero-container {
      display: grid;
      grid-template-columns: 1.2fr 0.8fr;
      gap: 3.5rem;
      align-items: center;
    }
    .hero-badge {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      background-color: rgba(105, 113, 132, 0.1);
      color: var(--color-slate);
      font-size: 0.825rem;
      font-weight: 700;
      padding: 0.35rem 0.85rem;
      border-radius: 9999px;
      margin-bottom: 1.5rem;
    }
    .badge-dot {
      width: 8px;
      height: 8px;
      background-color: var(--color-cyan);
      border-radius: 50%;
    }
    .hero-title {
      font-size: 2.75rem;
      font-weight: 800;
      color: var(--color-charcoal);
      margin-bottom: 1.25rem;
      line-height: 1.15;
    }
    .highlight-cyan {
      color: var(--color-cyan);
    }
    .hero-subtitle {
      font-size: 1.1rem;
      color: #555350;
      line-height: 1.6;
      margin-bottom: 2rem;
    }
    .hero-social-proof {
      display: flex;
      align-items: center;
      gap: 1rem;
      margin-bottom: 2rem;
      flex-wrap: wrap;
    }
    .avatar-stack {
      display: flex;
      align-items: center;
    }
    .avatar-sm {
      width: 42px;
      height: 42px;
      border-radius: 50%;
      border: 2.5px solid #FFFFFF;
      margin-left: -12px;
      object-fit: cover;
      box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
      transition: transform 0.2s ease;
    }
    .avatar-stack .avatar-sm:first-child {
      margin-left: 0;
    }
    .avatar-sm:hover {
      transform: translateY(-3px) scale(1.12);
      z-index: 5;
    }
    .proof-text {
      display: flex;
      flex-direction: column;
      font-size: 0.85rem;
      color: var(--color-slate);
      font-weight: 600;
    }
    .proof-text .stars {
      color: #F59E0B;
      font-weight: 800;
      letter-spacing: 0.1em;
      font-size: 0.95rem;
    }
    .rating-num {
      color: var(--color-charcoal);
      font-weight: 800;
      margin-left: 0.25rem;
    }
    .hero-actions {
      display: flex;
      gap: 1rem;
      margin-bottom: 2.5rem;
      flex-wrap: wrap;
    }
    .hero-auth-banner {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 12px;
      padding: 1.25rem;
      margin-bottom: 2rem;
      box-shadow: var(--shadow-sm);
    }
    .auth-welcome-text {
      font-size: 0.95rem;
      color: var(--color-charcoal);
      margin-bottom: 1rem;
    }
    .btn-lg {
      padding: 0.8rem 1.75rem;
      font-size: 1rem;
    }
    .hero-stats {
      display: flex;
      align-items: center;
      gap: 2rem;
      padding-top: 2rem;
      border-top: 1px solid var(--color-border);
      flex-wrap: wrap;
    }
    .stat-value {
      font-size: 1.65rem;
      font-weight: 800;
      color: var(--color-charcoal);
    }
    .stat-label {
      font-size: 0.8rem;
      color: var(--color-slate);
      font-weight: 600;
    }
    .stat-divider {
      width: 1px;
      height: 36px;
      background-color: var(--color-border);
    }
    .match-card-preview {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 16px;
      padding: 2rem;
      box-shadow: 0 12px 32px rgba(65, 63, 61, 0.12);
    }
    .preview-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 1rem;
    }
    .preview-tag {
      font-size: 0.775rem;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-slate);
    }
    .match-pill {
      background-color: rgba(28, 184, 205, 0.15);
      color: #0E7F8F;
      font-weight: 800;
      font-size: 0.85rem;
      padding: 0.25rem 0.65rem;
      border-radius: 9999px;
    }
    .preview-name {
      font-size: 1.25rem;
      margin-bottom: 0.4rem;
    }
    .preview-desc {
      font-size: 0.875rem;
      color: #666;
      margin-bottom: 1.5rem;
      font-style: italic;
    }
    .factor-preview-list {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      margin-bottom: 1.5rem;
    }
    .factor-header {
      display: flex;
      justify-content: space-between;
      font-size: 0.775rem;
      font-weight: 600;
      color: var(--color-charcoal);
    }
    .factor-val {
      color: var(--color-cyan);
      font-weight: 700;
    }
    .preview-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding-top: 1rem;
      border-top: 1px solid var(--color-border);
      font-size: 0.75rem;
    }
    .model-badge {
      color: var(--color-slate);
      font-family: monospace;
    }
    .latency-badge {
      background-color: rgba(46, 125, 50, 0.1);
      color: var(--color-success);
      padding: 0.15rem 0.45rem;
      border-radius: 4px;
      font-weight: 700;
    }
    /* Ownership Section */
    .ownership-section {
      padding: 2.5rem 0;
    }
    .ownership-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 2.5rem;
    }
    .ownership-card {
      background: #FFFFFF;
      border: 2px solid var(--color-border);
      border-radius: 18px;
      padding: 0 2.25rem 2.25rem;
      box-shadow: var(--shadow-sm);
      display: flex;
      flex-direction: column;
      position: relative;
      cursor: pointer;
      overflow: hidden;
      transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
    }
    .ownership-card:hover {
      transform: translateY(-6px);
      box-shadow: 0 20px 35px -8px rgba(0, 0, 0, 0.14);
    }
    .ownership-card.seeker-theme:hover {
      border-color: #0E7F8F;
      box-shadow: 0 20px 35px -8px rgba(14, 127, 143, 0.28);
    }
    .ownership-card.provider-theme:hover {
      border-color: #D97706;
      box-shadow: 0 20px 35px -8px rgba(217, 119, 6, 0.28);
    }
    .card-hero-media {
      height: 200px;
      margin: 0 -2.25rem 1.5rem -2.25rem;
      position: relative;
      overflow: hidden;
      background: #0F172A;
    }
    .card-hero-img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      transition: transform 0.5s ease;
    }
    .ownership-card:hover .card-hero-img {
      transform: scale(1.06);
    }
    .media-overlay {
      position: absolute;
      bottom: 0;
      left: 0;
      right: 0;
      padding: 1rem 1.25rem;
      background: linear-gradient(180deg, transparent 0%, rgba(15, 23, 42, 0.85) 100%);
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.5rem;
      flex-wrap: wrap;
    }
    .media-badge {
      background: rgba(14, 127, 143, 0.95);
      backdrop-filter: blur(4px);
      color: #FFFFFF;
      font-size: 0.78rem;
      font-weight: 800;
      padding: 0.25rem 0.7rem;
      border-radius: 9999px;
      box-shadow: 0 2px 4px rgba(0,0,0,0.25);
    }
    .media-vibe-tag {
      background: rgba(15, 23, 42, 0.85);
      backdrop-filter: blur(4px);
      color: #38BDF8;
      font-size: 0.74rem;
      font-weight: 700;
      padding: 0.25rem 0.65rem;
      border-radius: 9999px;
      border: 1px solid rgba(56, 189, 248, 0.35);
    }
    .ownership-badge {
      font-size: 0.75rem;
      font-weight: 800;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-slate);
      margin-bottom: 0.75rem;
    }
    .ownership-icon {
      font-size: 2.2rem;
      margin-bottom: 0.75rem;
    }
    .ownership-title {
      font-size: 1.5rem;
      font-weight: 800;
      margin-bottom: 0.75rem;
    }
    .ownership-desc {
      font-size: 0.95rem;
      line-height: 1.6;
      color: #555;
      margin-bottom: 1.5rem;
    }
    .ownership-features {
      list-style: none;
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      margin-bottom: 2rem;
      font-size: 0.9rem;
      color: var(--color-charcoal);
      font-weight: 600;
      padding: 0;
    }
    .ownership-action {
      margin-top: auto;
    }
    .btn-block {
      width: 100%;
      text-align: center;
    }

    /* Workplace Vibe & Community Section */
    .workplace-vibe-section {
      padding: 3.5rem 0;
      background: linear-gradient(180deg, #F8FAFC 0%, #FFFFFF 100%);
      border-top: 1px solid var(--color-border);
      border-bottom: 1px solid var(--color-border);
    }
    .section-tag-pill {
      display: inline-block;
      margin-bottom: 0.75rem;
    }
    .section-tag-pill span {
      background: var(--color-surface, #FFFFFF);
      color: var(--color-cyan-dark, #0E7490);
      border: 1px solid var(--color-border, #E2E8F0);
      font-size: 0.75rem;
      font-weight: 800;
      letter-spacing: 0.05em;
      padding: 0.3rem 0.85rem;
      border-radius: 9999px;
    }
    .vibe-gallery-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 1.5rem;
    }
    .vibe-card {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 14px;
      overflow: hidden;
      display: flex;
      flex-direction: column;
      box-shadow: var(--shadow-sm);
      cursor: pointer;
      transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1);
    }
    .vibe-card:hover {
      transform: translateY(-6px);
      box-shadow: 0 16px 30px -8px rgba(0, 0, 0, 0.15);
      border-color: #0E7F8F;
    }
    .vibe-img-wrap {
      height: 200px;
      position: relative;
      overflow: hidden;
      background: #0F172A;
    }
    .vibe-img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      transition: transform 0.5s ease;
    }
    .vibe-card:hover .vibe-img {
      transform: scale(1.08);
    }
    .vibe-overlay-chip {
      position: absolute;
      font-size: 0.72rem;
      font-weight: 800;
      padding: 0.25rem 0.6rem;
      border-radius: 6px;
      backdrop-filter: blur(6px);
      box-shadow: 0 2px 6px rgba(0,0,0,0.3);
    }
    .vibe-overlay-chip.top-left {
      top: 10px;
      left: 10px;
      background: rgba(15, 23, 42, 0.85);
      color: #FFFFFF;
      border: 1px solid rgba(255,255,255,0.2);
    }
    .vibe-overlay-chip.bottom-right {
      bottom: 10px;
      right: 10px;
    }
    .verified-pill {
      background: rgba(16, 185, 129, 0.95);
      color: #FFFFFF;
    }
    .escrow-pill {
      background: rgba(14, 127, 143, 0.95);
      color: #FFFFFF;
    }
    .pro-pill {
      background: rgba(245, 158, 11, 0.95);
      color: #FFFFFF;
    }
    .map-pill {
      background: rgba(2, 132, 199, 0.95);
      color: #FFFFFF;
    }
    .vibe-body {
      padding: 1.25rem;
      display: flex;
      flex-direction: column;
      flex: 1;
    }
    .vibe-meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.5rem;
    }
    .vibe-tag {
      font-size: 0.72rem;
      font-weight: 700;
      color: #0E7F8F;
      text-transform: uppercase;
      letter-spacing: 0.04em;
    }
    .vibe-rating {
      font-size: 0.75rem;
      font-weight: 700;
      color: #D97706;
    }
    .vibe-card-title {
      font-size: 1.05rem;
      font-weight: 800;
      color: var(--color-charcoal);
      margin: 0 0 0.5rem 0;
      line-height: 1.35;
    }
    .vibe-card-desc {
      font-size: 0.82rem;
      color: var(--color-slate);
      line-height: 1.5;
      margin: 0 0 1rem 0;
    }
    .vibe-interactive-bar {
      margin-top: auto;
      padding-top: 0.75rem;
      border-top: 1px dashed #E2E8F0;
    }
    .interaction-hint {
      font-size: 0.8rem;
      font-weight: 700;
      color: #0E7F8F;
      transition: color 0.15s ease;
    }
    .vibe-card:hover .interaction-hint {
      color: #0369A1;
      text-decoration: underline;
    }
    @media (max-width: 1024px) {
      .vibe-gallery-grid {
        grid-template-columns: repeat(2, 1fr);
      }
    }
    @media (max-width: 640px) {
      .vibe-gallery-grid {
        grid-template-columns: 1fr;
      }
    }
    .pillars-section {
      padding: 1rem 0;
    }
    .section-header {
      max-width: 650px;
      margin: 0 auto 3rem;
    }
    .section-title {
      font-size: 2rem;
      margin-bottom: 0.75rem;
    }
    .section-subtitle {
      font-size: 1rem;
      color: var(--color-slate);
    }
    .text-center { text-align: center; }
    .pillars-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 2rem;
    }
    .pillar-card {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 12px;
      padding: 2rem;
      box-shadow: var(--shadow-sm);
      display: flex;
      flex-direction: column;
      transition: transform 0.2s ease, box-shadow 0.2s ease;
    }
    .pillar-card:hover {
      transform: translateY(-4px);
      box-shadow: var(--shadow-md);
      border-color: var(--color-taupe);
    }
    .pillar-icon {
      font-size: 2.25rem;
      margin-bottom: 1rem;
    }
    .pillar-name {
      margin: 0.75rem 0 0.5rem;
      font-size: 1.35rem;
    }
    .pillar-desc {
      font-size: 0.9rem;
      line-height: 1.6;
      margin-bottom: 1.5rem;
      flex-grow: 1;
    }
    .pillar-link {
      font-weight: 700;
      color: var(--color-cyan);
      font-size: 0.9rem;
    }
    .listings-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 1.5rem;
    }
    .listing-item-card {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
    }
    .card-featured {
      border: 2px solid #F59E0B !important;
      background: linear-gradient(180deg, #FFFDF5 0%, #FFFFFF 100%) !important;
      box-shadow: 0 4px 14px rgba(245, 158, 11, 0.15) !important;
    }
    .badge-featured {
      background: linear-gradient(135deg, #F59E0B 0%, #D97706 100%);
      color: #FFFFFF;
      font-size: 0.65rem;
      font-weight: 800;
      letter-spacing: 0.05em;
      padding: 0.2rem 0.5rem;
      border-radius: 4px;
    }
    .listing-top {
      display: flex;
      justify-content: space-between;
    }
    .listing-card-title {
      font-size: 1.15rem;
    }
    .listing-card-title a {
      color: var(--color-charcoal);
    }
    .listing-card-title a:hover {
      color: var(--color-cyan);
    }
    .listing-skills-row {
      display: flex;
      flex-wrap: wrap;
      gap: 0.4rem;
      margin: 0.25rem 0;
    }
    .skill-chip {
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      font-size: 0.75rem;
      padding: 0.2rem 0.5rem;
      border-radius: 4px;
      font-weight: 600;
      color: var(--color-slate);
    }
    .skill-chip-more {
      font-size: 0.75rem;
      color: var(--color-slate);
      align-self: center;
    }
    .listing-card-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: auto;
      padding-top: 0.75rem;
      border-top: 1px solid var(--color-border);
    }
    .listing-btns {
      display: flex;
      gap: 0.5rem;
      align-items: center;
    }
    .listing-rate {
      font-weight: 700;
      font-size: 0.95rem;
      color: var(--color-charcoal);
    }
    .trust-guarantee-section {
      background: var(--color-surface-subtle);
      padding: 4.5rem 0;
      border-top: 1px solid var(--color-border);
      border-bottom: 1px solid var(--color-border);
    }
    .trust-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 1.5rem;
      margin-top: 2rem;
    }
    .trust-box {
      background: #FFFFFF;
      border: 1px solid var(--color-border);
      border-radius: 10px;
      padding: 1.5rem;
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
    }
    .trust-icon {
      font-size: 2rem;
    }
    .trust-box h4 {
      font-size: 1.05rem;
      color: var(--color-charcoal);
      margin: 0;
    }
    .trust-box p {
      font-size: 0.85rem;
      color: var(--color-slate);
      line-height: 1.5;
      margin: 0;
    }
    @media (max-width: 900px) {
      .hero-container, .ownership-grid, .pillars-grid, .listings-grid, .trust-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class LandingComponent implements OnInit {
  recentListings: Listing[] = [];
  currentUser: User | null = null;

  constructor(
    private apiService: ApiService,
    public authService: AuthService,
    public i18n: I18nService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(u => {
      this.currentUser = u;
    });

    this.apiService.browseListings({ size: 12, sort: 'featured,desc' }).subscribe({
      next: (res) => {
        const list = res.data || [];
        const featured = list.filter((l: any) => this.isListingFeatured(l));
        this.recentListings = featured.length > 0 ? featured : list.slice(0, 3);
      },
      error: () => {}
    });
  }

  isListingFeatured(l: any): boolean {
    if (!l) return false;
    const isFeat = !!(l.isFeatured || l.featured);
    if (!isFeat) return false;
    if (l.featuredUntil) {
      return new Date(l.featuredUntil).getTime() > Date.now();
    }
    return true;
  }

  onDetailsClick(l: Listing): void {
    if (!this.authService.isAuthenticated()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: `/listings/${l.id}` } });
      return;
    }
    if (this.isSeeker()) {
      const current = this.authService.currentUser;
      if (current && (l.ownerUserId === current.userId || l.ownerName === current.fullName)) {
        this.router.navigate(['/listings', l.id, 'applications']);
        return;
      }
    }
    this.router.navigate(['/listings', l.id]);
  }

  onApplyClick(l: Listing): void {
    if (!this.authService.isAuthenticated()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: `/listings/${l.id}?action=apply` } });
      return;
    }
    if (this.isSeeker()) {
      this.router.navigate(['/listings', l.id, 'applications']);
      return;
    }
    this.router.navigate(['/listings', l.id], { queryParams: { action: 'apply' } });
  }

  selectAudience(role: 'SEEKER' | 'PROVIDER'): void {
    if (!this.currentUser) {
      this.router.navigate(['/register'], { queryParams: { role } });
    } else {
      if (role === 'SEEKER') {
        if (this.isSeeker()) {
          this.router.navigate(['/listings/new']);
        } else {
          this.router.navigate(['/browse']);
        }
      } else {
        if (this.isProvider()) {
          this.router.navigate(['/recommended']);
        } else {
          this.router.navigate(['/browse']);
        }
      }
    }
  }

  isSeeker(): boolean {
    return this.authService.isSeeker();
  }

  isProvider(): boolean {
    return this.authService.isProvider();
  }

  isAdmin(): boolean {
    return this.authService.isAdmin();
  }
}
