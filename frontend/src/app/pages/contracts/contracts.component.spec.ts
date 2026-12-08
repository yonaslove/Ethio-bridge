import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ContractsComponent } from './contracts.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, ActivatedRoute } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';
import { of } from 'rxjs';

describe('ContractsComponent', () => {
  let component: ContractsComponent;
  let fixture: ComponentFixture<ContractsComponent>;
  let apiServiceSpy: jasmine.SpyObj<ApiService>;
  let toastServiceSpy: jasmine.SpyObj<ToastService>;

  const mockContract = {
    id: 'contract-1',
    listingId: 'listing-1',
    title: 'Fintech Mobile Integration',
    seekerUserId: 'seeker-1',
    providerUserId: 'provider-1',
    status: 'COMPLETED',
    totalAmount: 6000,
    currency: 'ETB',
    milestones: [
      {
        id: 'milestone-1',
        contractId: 'contract-1',
        title: 'Phase 1: Backend API',
        amount: 3000,
        status: 'PENDING'
      }
    ]
  };

  beforeEach(async () => {
    apiServiceSpy = jasmine.createSpyObj('ApiService', [
      'getMyContracts',
      'initializeChapaCheckout',
      'verifyChapaPayment',
      'releaseMilestone',
      'raiseDispute',
      'reviewContract',
      'getPaymentMethods',
      'getMyThreads'
    ]);
    apiServiceSpy.getMyContracts.and.returnValue(of([mockContract as any]));
    apiServiceSpy.getPaymentMethods.and.returnValue(of([]));
    apiServiceSpy.getMyThreads.and.returnValue(of([]));
    apiServiceSpy.reviewContract.and.returnValue(of({ id: 'rev-1' }));

    toastServiceSpy = jasmine.createSpyObj('ToastService', ['success', 'error', 'info', 'warning']);

    await TestBed.configureTestingModule({
      imports: [ContractsComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { queryParams: of({}) }
        },
        { provide: ApiService, useValue: apiServiceSpy },
        { provide: ToastService, useValue: toastServiceSpy },
        {
          provide: AuthService,
          useValue: {
            currentUser: { userId: 'seeker-1', email: 'seeker@ethiobridge.et', roles: ['SEEKER'] },
            isSeeker: () => true,
            isProvider: () => false,
            getAuthHeaders: () => ({})
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ContractsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create ContractsComponent and load contracts', () => {
    expect(component).toBeTruthy();
    expect(component.contracts.length).toBe(1);
    expect(component.contracts[0].title).toBe('Fintech Mobile Integration');
  });

  it('should open and submit two-way contract review modal', () => {
    component.openReviewModal(mockContract as any);
    expect(component.reviewModalContract).toEqual(mockContract as any);
    component.reviewRating = 5;
    component.reviewComment = 'Clean delivery';
    component.submitContractReview();
    expect(apiServiceSpy.reviewContract).toHaveBeenCalledWith('contract-1', 5, 'Clean delivery');
  });
});
