import { Injectable, OnDestroy } from '@angular/core';
import { Subject, Subscription } from 'rxjs';
import { AuthService } from './auth.service';
import { environment } from '../../environments/environment';

export interface RealtimeNotificationEvent {
  id: string;
  title: string;
  message: string;
  type: string;
  linkUrl?: string;
  isRead: boolean;
  createdAt: string;
}

export interface RealtimeChatMessageEvent {
  id: string;
  threadId: string;
  senderUserId: string;
  recipientUserId: string;
  senderName?: string;
  content: string;
  isRead: boolean;
  createdAt: string;
  editedAt?: string;
}

export interface RealtimeChatMessageUpdatedEvent {
  id: string;
  threadId: string;
  content: string;
  editedAt: string;
}

export interface RealtimeChatMessagesDeletedEvent {
  messageIds: string[];
  forEveryone: boolean;
}

export interface RealtimeCallSignalEvent {
  threadId: string;
  callerUserId: string;
  callerName: string;
  signalType: 'CALL_RINGING' | 'CALL_ACCEPTED' | 'CALL_DECLINED' | 'CALL_ENDED' | string;
  roomUrl: string;
}

@Injectable({
  providedIn: 'root'
})
export class RealtimeService implements OnDestroy {
  private ws: WebSocket | null = null;
  private reconnectTimer: any;
  private pingTimer: any;
  private authSub?: Subscription;
  private reconnectAttempt = 0;

  private notificationSubject = new Subject<RealtimeNotificationEvent>();
  public notification$ = this.notificationSubject.asObservable();

  private chatMessageSubject = new Subject<RealtimeChatMessageEvent>();
  public chatMessage$ = this.chatMessageSubject.asObservable();

  private chatMessageUpdatedSubject = new Subject<RealtimeChatMessageUpdatedEvent>();
  public chatMessageUpdated$ = this.chatMessageUpdatedSubject.asObservable();

  private chatMessagesDeletedSubject = new Subject<RealtimeChatMessagesDeletedEvent>();
  public chatMessagesDeleted$ = this.chatMessagesDeletedSubject.asObservable();

  private callSignalSubject = new Subject<RealtimeCallSignalEvent>();
  public callSignal$ = this.callSignalSubject.asObservable();

  private webrtcSignalSubject = new Subject<{ type: string; payload: any }>();
  public webrtcSignal$ = this.webrtcSignalSubject.asObservable();

  constructor(private authService: AuthService) {
    this.authSub = this.authService.currentUser$.subscribe(user => {
      if (user && this.authService.token) {
        this.connect();
      } else {
        this.disconnect();
      }
    });
  }

  private buildWsUrl(token: string): string | null {
    if (typeof window === 'undefined') return null;
    let apiUrl = environment.apiUrl;
    if (apiUrl.startsWith('/')) {
      const wsProto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
      return `${wsProto}//${window.location.host}/ws/events?token=${encodeURIComponent(token)}`;
    }
    const wsBase = apiUrl
      .replace(/^https:/i, 'wss:')
      .replace(/^http:/i, 'ws:')
      .replace(/\/api\/v1\/?$/, '');
    return `${wsBase}/ws/events?token=${encodeURIComponent(token)}`;
  }

  connect(): void {
    if (typeof window === 'undefined' || typeof WebSocket === 'undefined') return;
    const token = this.authService.token;
    if (!token) return;
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return;
    }

    const url = this.buildWsUrl(token);
    if (!url) return;

    try {
      this.ws = new WebSocket(url);

      this.ws.onopen = () => {
        this.reconnectAttempt = 0;
        this.startHeartbeat();
      };

      this.ws.onmessage = (event: MessageEvent) => {
        try {
          const data = JSON.parse(event.data);
          if (!data || !data.type) return;
          if (data.type === 'NOTIFICATION' && data.payload) {
            this.notificationSubject.next(data.payload as RealtimeNotificationEvent);
          } else if (data.type === 'CHAT_MESSAGE' && data.payload) {
            this.chatMessageSubject.next(data.payload as RealtimeChatMessageEvent);
          } else if (data.type === 'CHAT_MESSAGE_UPDATED' && data.payload) {
            this.chatMessageUpdatedSubject.next(data.payload as RealtimeChatMessageUpdatedEvent);
          } else if (data.type === 'CHAT_MESSAGES_DELETED' && data.payload) {
            this.chatMessagesDeletedSubject.next(data.payload as RealtimeChatMessagesDeletedEvent);
          } else if (data.type === 'CALL_SIGNAL' && data.payload) {
            this.callSignalSubject.next(data.payload as RealtimeCallSignalEvent);
          } else if (
            ['WEBRTC_OFFER', 'WEBRTC_ANSWER', 'WEBRTC_ICE', 'WEBRTC_JOIN', 'WEBRTC_HANGUP'].includes(data.type) &&
            data.payload
          ) {
            this.webrtcSignalSubject.next({ type: data.type, payload: data.payload });
          }
        } catch {
          // Ignore non-JSON frames
        }
      };

      this.ws.onclose = () => {
        this.stopHeartbeat();
        this.ws = null;
        if (this.authService.token && this.authService.currentUser) {
          const delayMs = Math.min(3000 * Math.pow(1.5, this.reconnectAttempt), 15000);
          this.reconnectAttempt++;
          clearTimeout(this.reconnectTimer);
          this.reconnectTimer = setTimeout(() => this.connect(), delayMs);
        }
      };

      this.ws.onerror = () => {
        // Error handler closes cleanly via onclose
      };
    } catch {
      // Ignore connection setup errors in restricted environments
    }
  }

  disconnect(): void {
    clearTimeout(this.reconnectTimer);
    this.stopHeartbeat();
    if (this.ws) {
      try {
        this.ws.close(1000, 'Client disconnect');
      } catch {}
      this.ws = null;
    }
  }

  private startHeartbeat(): void {
    this.stopHeartbeat();
    this.pingTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        try {
          this.ws.send('PING');
        } catch {}
      }
    }, 25000);
  }

  private stopHeartbeat(): void {
    if (this.pingTimer) {
      clearInterval(this.pingTimer);
      this.pingTimer = null;
    }
  }

  sendWebRtcSignal(type: 'WEBRTC_OFFER' | 'WEBRTC_ANSWER' | 'WEBRTC_ICE' | 'WEBRTC_JOIN' | 'WEBRTC_HANGUP', targetUserId: string, payload: any): void {
    if (!targetUserId || !this.ws || this.ws.readyState !== WebSocket.OPEN) {
      return;
    }
    try {
      this.ws.send(JSON.stringify({ type, targetUserId, payload }));
    } catch {}
  }

  playIncomingCallTone(): void {
    if (typeof window === 'undefined') return;
    try {
      const AudioCtx = (window as any).AudioContext || (window as any).webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      const now = ctx.currentTime;
      [0, 0.25, 0.5].forEach(offset => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(660, now + offset);
        gain.gain.setValueAtTime(0.08, now + offset);
        gain.gain.exponentialRampToValueAtTime(0.001, now + offset + 0.18);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now + offset);
        osc.stop(now + offset + 0.2);
      });
    } catch {
      // Browser autoplay policy may block audio before user gesture
    }
  }

  ngOnDestroy(): void {
    this.authSub?.unsubscribe();
    this.disconnect();
  }
}
