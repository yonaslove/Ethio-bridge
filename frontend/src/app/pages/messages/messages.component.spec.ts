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
      'translateChatMessage',
      'editMessage',
      'deleteMessage',
      'batchDeleteMessages',
      'deleteThread',
      'batchDeleteThreads',
      'clearThreadMessages',
      'markThreadRead',
      'markThreadUnread'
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

  it('should filter threads and copy selected user details', async () => {
    const t2 = {
      ...mockThread,
      id: 'thread-2',
      otherUserName: 'Meron Alemu',
      otherUserEmail: 'meron@ethiobridge.et',
      subject: 'UI Design'
    };
    component.threads = [mockThread as any, t2 as any];
    component.threadSearchQuery = 'meron';

    expect(component.filteredThreads.length).toBe(1);
    expect(component.filteredThreads[0].id).toBe('thread-2');

    const writeTextSpy = jasmine.createSpy('writeText').and.resolveTo();
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: { writeText: writeTextSpy }
    });

    component.toggleThreadSelection('thread-2');
    component.copySelectedThreadsInfo();
    await new Promise(resolve => setTimeout(resolve, 10));

    expect(writeTextSpy).toHaveBeenCalledWith('Meron Alemu <meron@ethiobridge.et> — UI Design');
  });

  it('should copy, edit, reply, and delete selected messages cleanly', async () => {
    const myMsg = { id: 'm1', threadId: 'thread-1', senderUserId: 'user-1', content: 'Hello Dawit', createdAt: new Date().toISOString() };
    const theirMsg = { id: 'm2', threadId: 'thread-1', senderUserId: 'user-2', content: 'Hi Sara', createdAt: new Date().toISOString() };
    component.selectedThread = mockThread as any;
    component.messages = [myMsg, theirMsg];

    const writeTextSpy = jasmine.createSpy('writeText').and.resolveTo();
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: { writeText: writeTextSpy }
    });

    // Multi-select & copy
    component.toggleMessageSelection('m1');
    component.toggleMessageSelection('m2');
    expect(component.selectedMessageIds.size).toBe(2);
    component.copySelectedMessages();
    await new Promise(resolve => setTimeout(resolve, 10));
    expect(writeTextSpy).toHaveBeenCalledWith('Hello Dawit\nHi Sara');

    // Ownership check on delete-for-everyone
    component.promptDeleteSelectedMessages();
    expect(component.canDeleteSelectedForEveryone).toBeFalse();

    // Delete only own message allows delete-for-everyone
    component.clearMessageSelection();
    component.promptDeleteSingleMessage(myMsg);
    expect(component.canDeleteSelectedForEveryone).toBeTrue();
    apiServiceSpy.deleteMessage.and.returnValue(of({ deletedCount: 1 }));
    component.confirmDeleteMessages(true);
    expect(apiServiceSpy.deleteMessage).toHaveBeenCalledWith('m1', true);
    expect(component.messages.some(m => m.id === 'm1')).toBeFalse();

    // Edit own message
    const ownMsg2 = { id: 'm3', threadId: 'thread-1', senderUserId: 'user-1', content: 'Initial', createdAt: new Date().toISOString() };
    component.messages = [ownMsg2];
    component.startEditingMessage(ownMsg2);
    expect(component.newMessageText).toBe('Initial');
    component.newMessageText = 'Updated content';
    apiServiceSpy.editMessage.and.returnValue(of({ ...ownMsg2, content: 'Updated content', editedAt: '2026-12-09T12:00:00Z' } as any));
    component.submitComposer();
    expect(apiServiceSpy.editMessage).toHaveBeenCalledWith('m3', 'Updated content');
    expect(component.messages[0].content).toBe('Updated content');
  });

  it('should delete selected conversation threads via API', () => {
    const t2 = { ...mockThread, id: 'thread-2', otherUserName: 'Meron Alemu' };
    component.threads = [mockThread as any, t2 as any];
    component.selectedThread = mockThread as any;
    component.toggleThreadSelection('thread-1');
    component.promptDeleteSelectedThreads();
    apiServiceSpy.deleteThread.and.returnValue(of({ deletedThreads: 1 }));

    component.confirmDeleteThreads();

    expect(apiServiceSpy.deleteThread).toHaveBeenCalledWith('thread-1');
    expect(component.threads.length).toBe(1);
    expect(component.threads[0].id).toBe('thread-2');
    expect(component.selectedThread.id).toBe('thread-2');
  });
});
