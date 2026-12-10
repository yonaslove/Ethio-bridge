import { TestBed } from '@angular/core/testing';
import { DomTranslationService } from './dom-translation.service';
import { I18nService } from './i18n.service';

describe('DomTranslationService', () => {
  let service: DomTranslationService;
  let i18n: I18nService;
  let container: HTMLElement;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({});
    i18n = TestBed.inject(I18nService);
    service = TestBed.inject(DomTranslationService);

    container = document.createElement('div');
    container.innerHTML = `
      <span id="status-el">OPEN</span>
      <span id="avail-el">PART_TIME</span>
      <span id="title-el">Hotel manager</span>
      <input id="input-el" placeholder="Map View" />
      <span id="email-el">sara@ethiobridge.et</span>
    `;
    document.body.appendChild(container);
  });

  afterEach(() => {
    container.remove();
    i18n.setLanguage('en');
    localStorage.clear();
  });

  it('should translate enums, dynamic text, and placeholders to Amharic and restore when switching back to English', async () => {
    service.allowExternalFetchInTest = true;
    const originalFetch = window.fetch;
    spyOn(window, 'fetch').and.resolveTo(new Response(
      JSON.stringify([[['የሆቴል ስራ አስኪያጅ', 'Hotel manager', null, null, 10]], null, 'en']),
      { status: 200, headers: { 'Content-Type': 'application/json' } }
    ));

    i18n.setLanguage('am');
    service.translateDocument();
    await new Promise(resolve => setTimeout(resolve, 30));

    expect(container.querySelector('#status-el')?.textContent?.trim()).toBe('ክፍት');
    expect(container.querySelector('#avail-el')?.textContent?.trim()).toBe('የትርፍ ጊዜ');
    expect(container.querySelector('#title-el')?.textContent?.trim()).toBe('የሆቴል ስራ አስኪያጅ');
    expect((container.querySelector('#input-el') as HTMLInputElement)?.placeholder).toBe('የካርታ እይታ');
    expect(container.querySelector('#email-el')?.textContent?.trim()).toBe('sara@ethiobridge.et');

    i18n.setLanguage('en');
    service.translateDocument();
    expect(container.querySelector('#status-el')?.textContent?.trim()).toBe('OPEN');
    expect(container.querySelector('#title-el')?.textContent?.trim()).toBe('Hotel manager');

    window.fetch = originalFetch;
  });
});
