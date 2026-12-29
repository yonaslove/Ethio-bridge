import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { I18nService } from '../../services/i18n.service';

@Component({
  selector: 'app-about',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <div class="container" style="max-width: 1080px; margin: 2.5rem auto; padding: 0 1.25rem;">
      <div class="card" style="padding: 2.5rem; margin-bottom: 2rem;">
        <span style="display:inline-block;padding:0.25rem 0.75rem;border-radius:999px;font-size:0.75rem;font-weight:700;background:rgba(8,145,178,0.12);color:var(--color-cyan,#0891B2);margin-bottom:0.75rem;">
          {{ i18n.translate('ABOUT ETHIOBRIDGE', 'ስለ ኢትዮብሪጅ') }}
        </span>
        <h1 style="margin: 0 0 1rem; font-size: 2.1rem;">
          {{ i18n.translate('Building Trusted Digital Work & Commerce Across Ethiopia', 'በኢትዮጵያ ታማኝ የዲጂታል ስራ እና የአገልግሎት ገበያ መገንባት') }}
        </h1>
        <p style="font-size: 1.05rem; line-height: 1.7; color: var(--color-slate); margin-bottom: 1.5rem;">
          {{ i18n.translate(
            'EthioBridge is Ethiopia’s unified marketplace connecting verified software engineers, skilled tradespeople, and businesses. With milestone-based escrow protection, local Chapa/Telebirr/CBE Birr payments, Fayda ID verification, and AI-assisted talent matching, we remove payment risk and help Ethiopian talent thrive.',
            'ኢትዮብሪጅ የተረጋገጡ የሶፍትዌር መሐንዲሶችን፣ የእጅ ባለሙያዎችን እና ንግዶችን የሚያገናኝ የኢትዮጵያ የስራ ገበያ ነው። በእስክሮው ክፍያ ዋስትና፣ በቻፓ/ቴሌብር ክፍያ፣ በፋይዳ መታወቂያ ማረጋገጫ እና በAI እገዛ አስተማማኝ ስራን ያረጋግጣል።'
          ) }}
        </p>
        <div style="display: flex; gap: 0.75rem; flex-wrap: wrap;">
          <a routerLink="/browse" class="btn btn-primary">{{ i18n.translate('Explore Marketplace', 'ገበያውን ይመልከቱ') }}</a>
          <a routerLink="/register" class="btn btn-outline">{{ i18n.translate('Join EthioBridge', 'ኢትዮብሪጅን ይቀላቀሉ') }}</a>
        </div>
      </div>

      <!-- Live Database Platform Analytics -->
      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1.25rem; margin-bottom: 2rem;">
        <div class="card" style="padding: 1.5rem;">
          <div style="font-size: 0.85rem; color: var(--color-slate); margin-bottom: 0.35rem;">{{ i18n.translate('Open Opportunities (Live DB)', 'ክፍት የስራ እድሎች') }}</div>
          <div style="font-size: 2rem; font-weight: 800; color: var(--color-cyan, #0891B2);">{{ openListingsCount }}</div>
        </div>
        <div class="card" style="padding: 1.5rem;">
          <div style="font-size: 0.85rem; color: var(--color-slate); margin-bottom: 0.35rem;">{{ i18n.translate('Verified Talent Profiles (Live DB)', 'የተመዘገቡ ባለሙያዎች') }}</div>
          <div style="font-size: 2rem; font-weight: 800; color: var(--color-cyan, #0891B2);">{{ providersCount }}</div>
        </div>
        <div class="card" style="padding: 1.5rem;">
          <div style="font-size: 0.85rem; color: var(--color-slate); margin-bottom: 0.35rem;">{{ i18n.translate('Supported Languages', 'የሚደገፉ ቋንቋዎች') }}</div>
          <div style="font-size: 2rem; font-weight: 800;">4</div>
          <div style="font-size: 0.78rem; color: var(--color-slate);">English, አማርኛ, ትግርኛ, Afaan Oromoo</div>
        </div>
      </div>

      <!-- Company & Support Info -->
      <div class="card" style="padding: 2rem;">
        <h3 style="margin: 0 0 1rem;">{{ i18n.translate('Company & Support Information', 'የድርጅት እና የድጋፍ መረጃ') }}</h3>
        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1.25rem;">
          <div>
            <strong>{{ i18n.translate('Support Email', 'የድጋፍ ኢሜይል') }}</strong>
            <p style="margin: 0.35rem 0 0; color: var(--color-slate);">ethiobridgesupport&#64;gmail.com</p>
          </div>
          <div>
            <strong>{{ i18n.translate('Headquarters', 'ዋና መሥሪያ ቤት') }}</strong>
            <p style="margin: 0.35rem 0 0; color: var(--color-slate);">Addis Ababa, Ethiopia (Bole Tech Corridor)</p>
          </div>
          <div>
            <strong>{{ i18n.translate('Escrow & Payments', 'ክፍያ እና ዋስትና') }}</strong>
            <p style="margin: 0.35rem 0 0; color: var(--color-slate);">Chapa, Telebirr, CBE Birr (ETB)</p>
          </div>
        </div>
      </div>
    </div>
  `
})
export class AboutComponent implements OnInit {
  openListingsCount = 0;
  providersCount = 0;

  constructor(private apiService: ApiService, public i18n: I18nService) {}

  ngOnInit(): void {
    this.apiService.browseListings({ page: 0, size: 1 }).subscribe({
      next: (res: any) => this.openListingsCount = res?.totalElements ?? (res?.content?.length || 0),
      error: () => {}
    });
    this.apiService.browseProviders({ page: 0, size: 1 }).subscribe({
      next: (res: any) => this.providersCount = res?.totalElements ?? (res?.content?.length || 0),
      error: () => {}
    });
  }
}
