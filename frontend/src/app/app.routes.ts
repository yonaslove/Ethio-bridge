import { Routes } from '@angular/router';
import { LandingComponent } from './pages/landing/landing.component';
import { authGuard, seekerGuard, providerGuard, adminGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: '', component: LandingComponent },
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./pages/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'browse',
    loadComponent: () => import('./pages/listings-browse/listings-browse.component').then(m => m.ListingsBrowseComponent)
  },
  {
    path: 'listings/new',
    loadComponent: () => import('./pages/listing-create/listing-create.component').then(m => m.ListingCreateComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'listings/my',
    loadComponent: () => import('./pages/my-listings/my-listings.component').then(m => m.MyListingsComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'listings/:id',
    loadComponent: () => import('./pages/listing-detail/listing-detail.component').then(m => m.ListingDetailComponent)
  },
  {
    path: 'listings/:id/edit',
    loadComponent: () => import('./pages/listing-create/listing-create.component').then(m => m.ListingCreateComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'listings/:id/candidates',
    loadComponent: () => import('./pages/candidates-view/candidates-view.component').then(m => m.CandidatesViewComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'listings/:id/applications',
    loadComponent: () => import('./pages/applications-received/applications-received.component').then(m => m.ApplicationsReceivedComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'profile/provider',
    loadComponent: () => import('./pages/provider-profile/provider-profile.component').then(m => m.ProviderProfileComponent),
    canActivate: [providerGuard]
  },
  {
    path: 'profile/seeker',
    loadComponent: () => import('./pages/seeker-profile/seeker-profile.component').then(m => m.SeekerProfileComponent),
    canActivate: [seekerGuard]
  },
  {
    path: 'recommended',
    loadComponent: () => import('./pages/recommended-listings/recommended-listings.component').then(m => m.RecommendedListingsComponent),
    canActivate: [providerGuard]
  },
  {
    path: 'my-applications',
    loadComponent: () => import('./pages/my-applications/my-applications.component').then(m => m.MyApplicationsComponent),
    canActivate: [providerGuard]
  },
  {
    path: 'providers/:id',
    loadComponent: () => import('./pages/provider-detail/provider-detail.component').then(m => m.ProviderDetailComponent)
  },
  {
    path: 'messages',
    loadComponent: () => import('./pages/messages/messages.component').then(m => m.MessagesComponent),
    canActivate: [authGuard]
  },
  {
    path: 'contracts',
    loadComponent: () => import('./pages/contracts/contracts.component').then(m => m.ContractsComponent),
    canActivate: [authGuard]
  },
  {
    path: 'wallet',
    loadComponent: () => import('./pages/wallet/wallet.component').then(m => m.WalletComponent),
    canActivate: [authGuard]
  },
  {
    path: 'saved',
    loadComponent: () => import('./pages/saved-opportunities/saved-opportunities.component').then(m => m.SavedOpportunitiesComponent),
    canActivate: [authGuard]
  },
  {
    path: 'checkout/sandbox',
    loadComponent: () => import('./pages/sandbox-checkout/sandbox-checkout.component').then(m => m.SandboxCheckoutComponent),
    canActivate: [authGuard]
  },
  {
    path: 'verification',
    loadComponent: () => import('./pages/verification/verification.component').then(m => m.VerificationComponent),
    canActivate: [authGuard]
  },
  {
    path: 'about',
    loadComponent: () => import('./pages/about/about.component').then(m => m.AboutComponent)
  },
  {
    path: 'terms',
    loadComponent: () => import('./pages/terms/terms.component').then(m => m.TermsComponent)
  },
  {
    path: 'privacy',
    loadComponent: () => import('./pages/privacy/privacy.component').then(m => m.PrivacyComponent)
  },
  {
    path: 'admin',
    loadComponent: () => import('./pages/admin/admin.component').then(m => m.AdminComponent),
    canActivate: [adminGuard]
  },
  {
    path: 'evaluation',
    loadComponent: () => import('./pages/evaluation/evaluation.component').then(m => m.EvaluationComponent)
  },
  { path: '**', redirectTo: '' }
];
