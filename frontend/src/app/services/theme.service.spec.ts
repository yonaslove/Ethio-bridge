import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  beforeEach(() => {
    localStorage.removeItem('eb_theme');
    document.documentElement.removeAttribute('data-theme');
    document.documentElement.classList.remove('dark-theme');
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    localStorage.removeItem('eb_theme');
    document.documentElement.setAttribute('data-theme', 'light');
    document.documentElement.classList.remove('dark-theme');
  });

  it('should toggle between light and dark theme and persist to localStorage and document root', () => {
    const service = TestBed.inject(ThemeService);
    expect(service.theme()).toBe('light');
    expect(service.isDark()).toBeFalse();

    service.toggleTheme();
    expect(service.theme()).toBe('dark');
    expect(service.isDark()).toBeTrue();
    expect(localStorage.getItem('eb_theme')).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
    expect(document.documentElement.classList.contains('dark-theme')).toBeTrue();

    service.toggleTheme();
    expect(service.theme()).toBe('light');
    expect(localStorage.getItem('eb_theme')).toBe('light');
    expect(document.documentElement.classList.contains('dark-theme')).toBeFalse();
  });
});
