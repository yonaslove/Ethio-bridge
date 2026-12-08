import { ComponentFixture, TestBed } from '@angular/core/testing';
import { WalletComponent } from './wallet.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';
import { of } from 'rxjs';

describe('WalletComponent', () => {
  let component: WalletComponent;
  let fixture: ComponentFixture<WalletComponent>;
  let apiServiceSpy: jasmine.SpyObj<ApiService>;
  let toastServiceSpy: jasmine.SpyObj<ToastService>;

  beforeEach(async () => {
    apiServiceSpy = jasmine.createSpyObj('ApiService', [
      'getPayoutSettings',
      'updatePayoutSettings',
      'getMyProviderPayouts',
      'getMyPaymentHistory',
      'getWalletSummary',
      'getMyWithdrawals',
      'requestWithdrawal',
      'downloadPaymentReceiptPdf'
    ]);
    apiServiceSpy.getPayoutSettings.and.returnValue(of({ payoutMethod: 'TELEBIRR', payoutAccount: '0911223344', payoutAccountName: 'Dawit', verified: true }));
    apiServiceSpy.getMyProviderPayouts.and.returnValue(of([]));
    apiServiceSpy.getMyPaymentHistory.and.returnValue(of([]));
    apiServiceSpy.getWalletSummary.and.returnValue(of({ totalNetEarnings: 4500, totalWithdrawn: 1000, availableBalance: 3500 }));
    apiServiceSpy.getMyWithdrawals.and.returnValue(of([]));
    apiServiceSpy.requestWithdrawal.and.returnValue(of({ transferRef: 'WDR-123', status: 'SETTLED' }));

    toastServiceSpy = jasmine.createSpyObj('ToastService', ['success', 'error', 'info', 'warning']);

    await TestBed.configureTestingModule({
      imports: [WalletComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ApiService, useValue: apiServiceSpy },
        { provide: ToastService, useValue: toastServiceSpy },
        { provide: AuthService, useValue: { currentUser: { fullName: 'Dawit' } } }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(WalletComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should load wallet summary and submit withdrawal cleanly', () => {
    expect(component).toBeTruthy();
    expect(component.availableBalance).toBe(3500);

    component.withdrawAmount = 500;
    component.submitWithdrawal();
    expect(apiServiceSpy.requestWithdrawal).toHaveBeenCalledWith({ amount: 500 });
  });
});
