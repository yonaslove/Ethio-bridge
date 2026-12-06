import { TestBed } from '@angular/core/testing';
import { I18nService } from './i18n.service';

describe('I18nService', () => {
  let service: I18nService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({});
    service = TestBed.inject(I18nService);
  });

  it('exposes English, Amharic, Tigrigna, and Afaan Oromoo options', () => {
    const codes = service.availableLanguages.map(l => l.code);
    expect(codes).toEqual(['en', 'am', 'ti', 'om']);
  });

  it('cycles through all four languages with toggleLanguage and persists to localStorage', () => {
    expect(service.lang()).toBe('en');
    service.toggleLanguage();
    expect(service.lang()).toBe('am');
    service.toggleLanguage();
    expect(service.lang()).toBe('ti');
    service.toggleLanguage();
    expect(service.lang()).toBe('om');
    expect(localStorage.getItem('eb_lang')).toBe('om');
    service.toggleLanguage();
    expect(service.lang()).toBe('en');
  });

  it('resolves dictionary keys for ti and om via t()', () => {
    service.setLanguage('ti');
    expect(service.t('nav.browse')).toBe('ዕዳጋ ዳህስስ');
    expect(service.t('verification.faydaId')).toBe('ሃገራዊ መንነት ፋይዳ (FAN)');

    service.setLanguage('om');
    expect(service.t('nav.browse')).toBe('Gabaa Sakatta\'i');
    expect(service.t('contracts.releasePayment')).toBe('Kaffaltii Gad-lakkisi');
  });

  it('translates static and dynamic 2-arg translate() phrases for ti and om', () => {
    service.setLanguage('ti');
    expect(service.translate('Browse Marketplace', 'ገበያ አስስ')).toBe('ዕዳጋ ዳህስስ');
    expect(service.translate('Download All Files (3)', 'ሁሉንም ፋይሎች አውርድ (3)')).toBe('ኩሎም ፋይላት ኣውርድ (3)');

    service.setLanguage('om');
    expect(service.translate('Browse Marketplace', 'ገበያ አስስ')).toBe('Gabaa Sakatta\'i');
    expect(service.translate('Download All Files (3)', 'ሁሉንም ፋይሎች አውርድ (3)')).toBe('Faayiloota Hunda Buusi (3)');
  });

  it('restores saved Tigrigna or Oromifa preference from localStorage on init', () => {
    localStorage.setItem('eb_lang', 'ti');
    const tiService = new I18nService();
    expect(tiService.lang()).toBe('ti');

    localStorage.setItem('eb_lang', 'om');
    const omService = new I18nService();
    expect(omService.lang()).toBe('om');
  });
});
