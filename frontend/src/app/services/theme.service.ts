import { Injectable, signal } from '@angular/core';

export type ThemeMode = 'light' | 'dark';

@Injectable({
  providedIn: 'root'
})
export class ThemeService {
  private readonly STORAGE_KEY = 'eb_theme';
  readonly theme = signal<ThemeMode>('light');

  constructor() {
    let initial: ThemeMode = 'light';
    if (typeof window !== 'undefined' && window.localStorage) {
      const saved = localStorage.getItem(this.STORAGE_KEY);
      if (saved === 'dark' || saved === 'light') {
        initial = saved;
      }
    }
    this.setTheme(initial, false);
  }

  isDark(): boolean {
    return this.theme() === 'dark';
  }

  toggleTheme(): void {
    this.setTheme(this.isDark() ? 'light' : 'dark');
  }

  setTheme(mode: ThemeMode, persist: boolean = true): void {
    this.theme.set(mode);
    if (persist && typeof window !== 'undefined' && window.localStorage) {
      localStorage.setItem(this.STORAGE_KEY, mode);
    }
    if (typeof document !== 'undefined' && document.documentElement) {
      const root = document.documentElement;
      root.setAttribute('data-theme', mode);
      root.classList.toggle('dark-theme', mode === 'dark');
      root.style.colorScheme = mode;
    }
  }
}
