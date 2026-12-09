import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MessagesComponent } from './messages.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, ActivatedRoute } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { of } from 'rxjs';

describe('MessagesComponent', () => {
  let component: MessagesComponent;
  let fixture: ComponentFixture<MessagesComponent>;
  let apiServiceSpy: jasmine.SpyObj<ApiService>;

  const mockThread = {
    id: 'thread-1',
    otherUserId: 'user-2',
    otherUserName: 'Dawit Tadesse',
    otherUserEmail: 'dawit@ethiobridge.et',
    subject: 'Project Inquiry',
    lastMessageContent: 'Hello Sara',
    lastMessageAt: new Date().toISOString(),
    unreadCount: 0
  };

  beforeEach(async () => {
    apiServiceSpy = jasmine.createSpyObj('ApiService', [
      'getMyThreads',
      'getThreadMessages',
      'sendMessage',
      'sendOfferInThread',
      'createOrGetThread',
      'translateChatMessage'
    ]);
    apiServiceSpy.getMyThreads.and.returnValue(of([mockThread as any]));
    apiServiceSpy.getThreadMessages.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [MessagesComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            queryParams: of({})
          }
        },
        { provide: ApiService, useValue: apiServiceSpy },
        {
          provide: AuthService,
          useValue: {
            currentUser$: of({ userId: 'user-1', email: 'sara@ethiobridge.et', fullName: 'Sara Bekele', roles: ['SEEKER'] }),
            currentUser: { userId: 'user-1', email: 'sara@ethiobridge.et', fullName: 'Sara Bekele', roles: ['SEEKER'] },
            token: null,
            getAuthHeaders: () => ({}),
            isSeeker: () => true,
            isProvider: () => false
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(MessagesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create MessagesComponent', () => {
    expect(component).toBeTruthy();
  });

  it('should load conversation threads on initialization', () => {
    expect(component.threads.length).toBe(1);
    expect(component.threads[0].otherUserName).toBe('Dawit Tadesse');
  });

  it('should clear new message input after send', () => {
    component.selectedThread = mockThread as any;
    component.newMessageText = 'Test message';
    apiServiceSpy.sendMessage.and.returnValue(of({
      id: 'msg-1',
      threadId: 'thread-1',
      senderUserId: 'user-1',
      content: 'Test message',
      createdAt: new Date().toISOString()
    } as any));

    component.sendCurrentMessage();

    expect(apiServiceSpy.sendMessage).toHaveBeenCalledWith('thread-1', 'Test message');
    expect(component.newMessageText).toBe('');
  });

  it('should translate arbitrary text via browser fallback when backend falls back to glossary', async () => {
    apiServiceSpy.translateChatMessage.and.returnValue(of({
      translatedText: 'I love you?',
      targetLang: 'am',
      provider: 'GLOSSARY_FALLBACK'
    }));

    const originalFetch = window.fetch;
    spyOn(window, 'fetch').and.resolveTo(new Response(
      JSON.stringify([[['አፈቅርሃለሁ፧', 'I love you?', null, null, 10]], null, 'en']),
      { status: 200, headers: { 'Content-Type': 'application/json' } }
    ));

    component.translateBubble({ id: 'msg-free', content: 'I love you?' });
    await new Promise(resolve => setTimeout(resolve, 20));

    expect(component.translatedMessages['msg-free']).toBe('አፈቅርሃለሁ፧');
    window.fetch = originalFetch;
  });

  it('should keep manually selected thread active across background refreshes when initial targetThreadId was different', () => {
    const adminThread = { ...mockThread, id: 'thread-admin', otherUserName: 'System Administrator' };
    const saraThread = { ...mockThread, id: 'thread-sara', otherUserName: 'Sara Bekele' };
    component.targetThreadId = 'thread-admin';
    component.threads = [adminThread as any, saraThread as any];
    component.selectedThread = adminThread as any;

    component.selectThread(saraThread);
    expect(component.targetThreadId).toBe('thread-sara');
    expect(component.selectedThread.id).toBe('thread-sara');

    apiServiceSpy.getMyThreads.and.returnValue(of([adminThread as any, saraThread as any]));
    component.refreshThreadsQuietly();

    expect(component.selectedThread.id).toBe('thread-sara');
    expect(component.selectedThread.otherUserName).toBe('Sara Bekele');
  });
});
