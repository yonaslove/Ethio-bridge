import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RegisterComponent } from './register.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { ApiService } from '../../services/api.service';
import { of } from 'rxjs';

describe('RegisterComponent', () => {
  let component: RegisterComponent;
  let fixture: ComponentFixture<RegisterComponent>;
  let apiServiceSpy: jasmine.SpyObj<ApiService>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;

  beforeEach(async () => {
    apiServiceSpy = jasmine.createSpyObj('ApiService', ['getLocations', 'getSkills']);
    apiServiceSpy.getLocations.and.returnValue(of([]));
    apiServiceSpy.getSkills.and.returnValue(of([]));

    authServiceSpy = jasmine.createSpyObj('AuthService', [
      'register',
      'sendRegistrationPhoneOtp',
      'verifyRegistrationPhoneOtp'
    ]);

    await TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ApiService, useValue: apiServiceSpy },
        { provide: AuthService, useValue: authServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(RegisterComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create RegisterComponent and switch roles', () => {
    expect(component).toBeTruthy();
    component.selectedRole = 'SEEKER';
    expect(component.selectedRole).toBe('SEEKER');
    component.selectedRole = 'PROVIDER';
    expect(component.selectedRole).toBe('PROVIDER');
  });

  it('should send and verify phone OTP during registration and pass phoneVerificationToken on submit', () => {
    authServiceSpy.sendRegistrationPhoneOtp.and.returnValue(of({
      message: 'Verification OTP sent to +251911***44 [Carrier Code: 123456]',
      otpCode: '123456',
      phone: '+251911***44',
      liveDispatched: false
    }));
    authServiceSpy.verifyRegistrationPhoneOtp.and.returnValue(of({
      verified: true,
      verificationToken: 'eb-reg-phone-token-1',
      message: 'Phone number verified successfully'
    }));
    authServiceSpy.register.and.returnValue(of({} as any));

    component.fullName = 'Sara Bekele';
    component.email = 'sara.new@ethiobridge.et';
    component.password = 'SecurePass123';
    component.confirmPassword = 'SecurePass123';
    component.selectedRole = 'SEEKER';
    component.phoneNumber = '0911223344';

    component.sendRegistrationOtp();
    expect(authServiceSpy.sendRegistrationPhoneOtp).toHaveBeenCalledWith('+251911223344');
    expect(component.otpSent).toBeTrue();

    component.otpCode = '123456';
    component.verifyRegistrationOtp();
    expect(authServiceSpy.verifyRegistrationPhoneOtp).toHaveBeenCalledWith('+251911223344', '123456');
    expect(component.phoneVerified).toBeTrue();
    expect(component.phoneVerificationToken).toBe('eb-reg-phone-token-1');

    component.onSubmit();
    expect(authServiceSpy.register).toHaveBeenCalledWith(jasmine.objectContaining({
      email: 'sara.new@ethiobridge.et',
      phoneNumber: '+251911223344',
      phoneVerificationToken: 'eb-reg-phone-token-1'
    }));
  });
});
