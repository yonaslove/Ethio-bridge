import { Injectable, OnDestroy } from '@angular/core';
import { I18nService, Language } from './i18n.service';
import { environment } from '../../environments/environment';

/**
 * Translates any remaining untranslated UI labels, enums, locations, and dynamic
 * database text (listing titles, descriptions, skills, notifications, profiles)
 * across the DOM whenever the active language changes or new views render.
 */
@Injectable({
  providedIn: 'root'
})
export class DomTranslationService implements OnDestroy {
  private originalTextMap = new WeakMap<Text, string>();
  private appliedTextMap = new WeakMap<Text, string>();
  private originalAttrMap = new WeakMap<Element, Map<string, string>>();
  private appliedAttrMap = new WeakMap<Element, Map<string, string>>();

  private cacheByLang: Record<string, Map<string, string>> = {};
  private inFlightByLang: Record<string, Set<string>> = {};
  private observer: MutationObserver | null = null;
  private scanTimer: any = null;
  private isApplying = false;
  private started = false;

  /**
   * Exposed for unit tests: Karma sets window.__karma__, so automatic external HTTP
   * calls stay disabled during unrelated specs unless explicitly enabled.
   */
  public allowExternalFetchInTest = false;

  private readonly SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'CODE', 'PRE', 'SVG', 'TEXTAREA']);
  private readonly ETHIOPIC_RE = /[\u1200-\u137F]/;
  private readonly LATIN_WORD_RE = /[A-Za-z]{2,}/;
  private readonly EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  private readonly URL_RE = /^https?:\/\/\S+$/i;

  private readonly INSTANT_GLOSSARY: Record<Language, Record<string, string>> = {
    en: {},
    am: {
      'OPEN': 'ክፍት',
      'CLOSED': 'ዝግ',
      'DRAFT': 'ረቂቅ',
      'FILLED': 'ተይዟል',
      'ACTIVE': 'ንቁ',
      'PENDING': 'በመጠባበቅ ላይ',
      'COMPLETED': 'ተጠናቋል',
      'FUNDED': 'ክፍያ ተሞልቷል',
      'APPROVED': 'ጸድቋል',
      'REJECTED': 'ተቀባይነት አላገኘም',
      'SHORTLISTED': 'ለቃለ-መጠይቅ ተመርጧል',
      'SUBMITTED': 'ቀርቧል',
      'WITHDRAWN': 'ተሰርዟል',
      'PART_TIME': 'የትርፍ ጊዜ',
      'FULL_TIME': 'ሙሉ ጊዜ',
      'HOURLY': 'በሰዓት',
      'ONE_OFF': 'አንድ ጊዜ',
      'ON_SITE': 'በቦታው',
      'HYBRID': 'ድብልቅ',
      'REMOTE': 'በርቀት',
      'Remote': 'በርቀት',
      'ETB': 'ብር',
      'Map View': 'የካርታ እይታ',
      'List View': 'የዝርዝር እይታ',
      'Addis Ababa': 'አዲስ አበባ',
      'Addis Ababa - Bole': 'አዲስ አበባ - ቦሌ',
      'Hawassa': 'ሀዋሳ',
      'Adama': 'አዳማ',
      'Bahir Dar': 'ባህር ዳር',
      'Mekelle': 'መቀሌ',
      'Dire Dawa': 'ድሬዳዋ',
      'Gondar': 'ጎንደር',
      'Jimma': 'ጅማ',
      'Communication': 'ተግባቦት',
      'Senior Backend Engineer': 'Senior Backend Engineer (ሲኒየር ባክኤንድ መሐንዲስ)',
      'Full Stack Angular and Python Developer': 'Full-Stack Developer — Angular & Python',
      'Full-Stack Angular & Python Developer': 'Full-Stack Developer — Angular & Python'
    },
    ti: {
      'OPEN': 'ክፉት',
      'CLOSED': 'ዕጹው',
      'DRAFT': 'ድራፍት',
      'FILLED': 'ተተኪኡ',
      'ACTIVE': 'ንጡፍ',
      'PENDING': 'ኣብ ምጽባይ',
      'COMPLETED': 'ተዛዚሙ',
      'PART_TIME': 'ክፋል ግዜ',
      'FULL_TIME': 'ምሉእ ግዜ',
      'HOURLY': 'ብሰዓት',
      'ONE_OFF': 'ሓደ ግዜ',
      'ETB': 'ብር',
      'Map View': 'ምርኢት ካርታ',
      'List View': 'ምርኢት ዝርዝር',
      'Addis Ababa': 'ኣዲስ ኣበባ',
      'Mekelle': 'መቐለ',
      'Hawassa': 'ሃዋሳ'
    },
    om: {
      'OPEN': 'Banaa',
      'CLOSED': 'Cufaa',
      'DRAFT': 'Wixinee',
      'FILLED': 'Guutameera',
      'ACTIVE': 'Hojii irra',
      'PENDING': 'Eegamaa jira',
      'COMPLETED': 'Xumurameera',
      'PART_TIME': 'Yeroo Gartokkee',
      'FULL_TIME': 'Yeroo Guutuu',
      'HOURLY': 'Sa\'aatiin',
      'ONE_OFF': 'Yeroo Tokko',
      'ETB': 'ETB',
      'Map View': 'Mul\'ata Kaartaa',
      'List View': 'Mul\'ata Tarree',
      'Addis Ababa': 'Finfinnee',
      'Adama': 'Adaamaa',
      'Hawassa': 'Hawaasaa',
      'Jimma': 'Jimmaa'
    }
  };

  constructor(private i18n: I18nService) {}

  start(): void {
    if (this.started || typeof document === 'undefined' || typeof MutationObserver === 'undefined') {
      return;
    }
    if (typeof window !== 'undefined' && (window as any).__karma__ && !this.allowExternalFetchInTest) {
      return;
    }
    this.started = true;
    this.observer = new MutationObserver(() => {
      if (!this.isApplying) {
        this.scheduleScan(120);
      }
    });
    if (document.body) {
      this.observer.observe(document.body, {
        childList: true,
        subtree: true,
        characterData: true
      });
    }
    this.scheduleScan(50);
  }

  scheduleScan(delayMs: number = 80): void {
    if (typeof window === 'undefined') return;
    if (this.scanTimer) {
      clearTimeout(this.scanTimer);
    }
    this.scanTimer = setTimeout(() => {
      this.scanTimer = null;
      this.translateDocument();
    }, delayMs);
  }

  translateDocument(): void {
    if (typeof document === 'undefined' || !document.body) return;
    const targetLang = this.i18n.lang();

    const textNodes: Text[] = [];
    const attrTargets: Array<{ el: Element; attr: string }> = [];

    const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT);
    let node: Node | null;
    while ((node = walker.nextNode())) {
      if (node.nodeType === Node.ELEMENT_NODE) {
        const el = node as Element;
        if (this.shouldSkipElement(el)) continue;
        if (el.hasAttribute('placeholder')) attrTargets.push({ el, attr: 'placeholder' });
        if (el.hasAttribute('title')) attrTargets.push({ el, attr: 'title' });
      } else if (node.nodeType === Node.TEXT_NODE) {
        const textNode = node as Text;
        const parent = textNode.parentElement;
        if (!parent || this.shouldSkipElement(parent)) continue;
        textNodes.push(textNode);
      }
    }

    const pendingToFetch = new Set<string>();

    this.isApplying = true;
    try {
      for (const textNode of textNodes) {
        const current = textNode.nodeValue || '';
        const prevApplied = this.appliedTextMap.get(textNode);
        if (prevApplied !== undefined && current !== prevApplied) {
          // Angular or app code updated this bound node cleanly; track the new source value
          this.originalTextMap.set(textNode, current);
          this.appliedTextMap.delete(textNode);
        } else if (!this.originalTextMap.has(textNode)) {
          this.originalTextMap.set(textNode, current);
        }

        const source = this.originalTextMap.get(textNode) || '';
        const resolved = this.resolveImmediate(source, targetLang);
        if (resolved !== null) {
          if (current !== resolved) {
            textNode.nodeValue = resolved;
          }
          this.appliedTextMap.set(textNode, resolved);
        } else if (this.needsNetworkTranslation(source, targetLang)) {
          pendingToFetch.add(source.trim());
        }
      }

      for (const { el, attr } of attrTargets) {
        const currentVal = el.getAttribute(attr) || '';
        let origMap = this.originalAttrMap.get(el);
        let appMap = this.appliedAttrMap.get(el);
        if (!origMap) {
          origMap = new Map<string, string>();
          this.originalAttrMap.set(el, origMap);
        }
        if (!appMap) {
          appMap = new Map<string, string>();
          this.appliedAttrMap.set(el, appMap);
        }

        const prevApplied = appMap.get(attr);
        if (prevApplied !== undefined && currentVal !== prevApplied) {
          origMap.set(attr, currentVal);
          appMap.delete(attr);
        } else if (!origMap.has(attr)) {
          origMap.set(attr, currentVal);
        }

        const sourceVal = origMap.get(attr) || '';
        const resolved = this.resolveImmediate(sourceVal, targetLang);
        if (resolved !== null) {
          if (currentVal !== resolved) {
            el.setAttribute(attr, resolved);
          }
          appMap.set(attr, resolved);
        } else if (this.needsNetworkTranslation(sourceVal, targetLang)) {
          pendingToFetch.add(sourceVal.trim());
        }
      }
    } finally {
      this.isApplying = false;
    }

    if (pendingToFetch.size > 0) {
      this.fetchAndApplyBatch(Array.from(pendingToFetch), targetLang);
    }
  }

  private shouldSkipElement(el: Element): boolean {
    if (this.SKIP_TAGS.has(el.tagName)) return true;
    if (el.closest('.notranslate, [data-no-translate], .lang-select-wrap, .brand-logo-badge, .brand-mini-badge, .brand-badge, .jasmine_html-reporter')) {
      return true;
    }
    if (el.tagName === 'SELECT' && el.classList.contains('lang-select')) {
      return true;
    }
    return false;
  }

  private isTranslatableText(raw: string): boolean {
    const trimmed = raw.trim();
    if (!trimmed || trimmed.length < 2) return false;
    if (trimmed === 'EB' || trimmed === 'API' || trimmed === 'AI' || trimmed === 'OK' || trimmed === 'ID') return false;
    if (this.EMAIL_RE.test(trimmed) || this.URL_RE.test(trimmed)) return false;
    const hasLetters = this.LATIN_WORD_RE.test(trimmed) || this.ETHIOPIC_RE.test(trimmed);
    return hasLetters;
  }

  private isAlreadyTargetScript(text: string, targetLang: Language): boolean {
    const trimmed = text.trim();
    if (targetLang === 'en') {
      return !this.ETHIOPIC_RE.test(trimmed);
    }
    if (this.i18n.isKnownTranslation(trimmed, targetLang)) {
      return true;
    }
    if (targetLang === 'am' || targetLang === 'ti') {
      // If text already contains Ethiopic and has no 2+ letter Latin words outside standard acronyms, treat as translated
      if (this.ETHIOPIC_RE.test(trimmed)) {
        const cleaned = trimmed.replace(/\b(AI|UI|UX|API|CV|PDF|SMS|OTP|KYC|URL|OK|ID|HR|IT|QA|ETB|EB)\b/g, '');
        return !/[A-Za-z]{2,}/.test(cleaned);
      }
      return false;
    }
    return false;
  }

  private resolveImmediate(source: string, targetLang: Language): string | null {
    const trimmed = source.trim();
    if (!this.isTranslatableText(source)) {
      return source;
    }
    if (targetLang === 'en') {
      if (!this.ETHIOPIC_RE.test(trimmed)) {
        return source;
      }
      const cached = this.getCache(targetLang).get(trimmed);
      return cached ? this.preservePadding(source, cached) : null;
    }

    if (this.isAlreadyTargetScript(source, targetLang)) {
      return source;
    }

    const glossaryVal = this.INSTANT_GLOSSARY[targetLang]?.[trimmed];
    if (glossaryVal) {
      return this.preservePadding(source, glossaryVal);
    }

    const cached = this.getCache(targetLang).get(trimmed);
    if (cached) {
      return this.preservePadding(source, cached);
    }

    // Check inline pattern like "400000 - 4000000 ETB"
    const budgetMatch = trimmed.match(/^([0-9,.\s\-–—]+)\s+ETB(\/hr)?$/);
    if (budgetMatch) {
      const unit = targetLang === 'am'
        ? (budgetMatch[2] ? 'ብር/ሰዓት' : 'ብር')
        : targetLang === 'ti'
          ? (budgetMatch[2] ? 'ብር/ሰዓት' : 'ብር')
          : (budgetMatch[2] ? 'ETB/sa\'aatii' : 'ETB');
      return this.preservePadding(source, `${budgetMatch[1].trim()} ${unit}`);
    }

    return null;
  }

  private needsNetworkTranslation(source: string, targetLang: Language): boolean {
    if (!this.isTranslatableText(source)) return false;
    if (this.isAlreadyTargetScript(source, targetLang)) return false;
    const trimmed = source.trim();
    if (targetLang === 'om' && this.getCache('om').has(trimmed)) return false;
    return !this.getCache(targetLang).has(trimmed) && !this.getInFlight(targetLang).has(trimmed);
  }

  private preservePadding(raw: string, core: string): string {
    const leadMatch = raw.match(/^\s*/);
    const trailMatch = raw.match(/\s*$/);
    return `${leadMatch ? leadMatch[0] : ''}${core}${trailMatch ? trailMatch[0] : ''}`;
  }

  private getCache(lang: Language): Map<string, string> {
    if (!this.cacheByLang[lang]) {
      const map = new Map<string, string>();
      if (typeof window !== 'undefined' && window.localStorage) {
        try {
          const raw = localStorage.getItem(`eb_dom_tr_v1_${lang}`);
          if (raw) {
            const parsed = JSON.parse(raw);
            if (parsed && typeof parsed === 'object') {
              Object.entries(parsed).forEach(([k, v]) => {
                if (typeof v === 'string') map.set(k, v);
              });
            }
          }
        } catch {}
      }
      this.cacheByLang[lang] = map;
    }
    return this.cacheByLang[lang];
  }

  private saveCache(lang: Language): void {
    if (typeof window === 'undefined' || !window.localStorage) return;
    try {
      const map = this.getCache(lang);
      const obj: Record<string, string> = {};
      // Keep most recent 400 entries to stay compact in localStorage
      const entries = Array.from(map.entries()).slice(-400);
      entries.forEach(([k, v]) => {
        obj[k] = v;
      });
      localStorage.setItem(`eb_dom_tr_v1_${lang}`, JSON.stringify(obj));
    } catch {}
  }

  private getInFlight(lang: Language): Set<string> {
    if (!this.inFlightByLang[lang]) {
      this.inFlightByLang[lang] = new Set<string>();
    }
    return this.inFlightByLang[lang];
  }

  private async fetchAndApplyBatch(texts: string[], targetLang: Language): Promise<void> {
    if (typeof fetch === 'undefined') return;
    if (typeof window !== 'undefined' && (window as any).__karma__ && !this.allowExternalFetchInTest) {
      return;
    }

    const inFlight = this.getInFlight(targetLang);
    const cache = this.getCache(targetLang);
    const toTranslate = texts.filter(t => !inFlight.has(t) && !cache.has(t)).slice(0, 48);
    if (toTranslate.length === 0) return;

    toTranslate.forEach(t => inFlight.add(t));

    try {
      // Batch in chunks of 10 using a newline-safe delimiter
      const DELIM = '\n[[[EB_SEP]]]\n';
      for (let i = 0; i < toTranslate.length; i += 10) {
        const chunk = toTranslate.slice(i, i + 10);
        const joined = chunk.join(DELIM);
        const translatedChunk = await this.translateChunkText(joined, targetLang);

        if (translatedChunk) {
          const parts = translatedChunk.split(/\n?\[\[\[?\s*EB_SEP\s*\]?\]\]\n?/i);
          if (parts.length === chunk.length) {
            chunk.forEach((src, idx) => {
              const out = (parts[idx] || '').trim();
              if (out) cache.set(src, out);
            });
          } else {
            // Fallback per-item for this small chunk so alignment stays 100% accurate
            await Promise.all(
              chunk.map(async (src) => {
                const single = await this.translateChunkText(src, targetLang);
                if (single && single.trim()) {
                  cache.set(src, single.trim());
                }
              })
            );
          }
        }
      }
      this.saveCache(targetLang);
    } finally {
      toTranslate.forEach(t => inFlight.delete(t));
      if (this.i18n.lang() === targetLang) {
        this.translateDocument();
      }
    }
  }

  private async translateChunkText(text: string, targetLang: Language): Promise<string | null> {
    const q = encodeURIComponent(text);
    const tl = encodeURIComponent(targetLang);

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

    // Backend proxy fallback (protected/authenticated or glossary fallback)
    try {
      const token = typeof window !== 'undefined' ? localStorage.getItem('ethiobridge_token') : null;
      const headers: Record<string, string> = { 'Content-Type': 'application/json' };
      if (token) headers['Authorization'] = `Bearer ${token}`;
      const backendRes = await fetch(`${environment.apiUrl}/ai/translate`, {
        method: 'POST',
        headers,
        body: JSON.stringify({ text, targetLang })
      });
      if (backendRes.ok) {
        const json = await backendRes.json();
        if (json?.translatedText) return String(json.translatedText);
      }
    } catch {}

    return null;
  }

  ngOnDestroy(): void {
    if (this.scanTimer) {
      clearTimeout(this.scanTimer);
    }
    this.observer?.disconnect();
  }
}
