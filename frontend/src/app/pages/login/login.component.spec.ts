import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LoginComponent } from './login.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { of } from 'rxjs';

describe('LoginComponent', () => {
  let component: LoginComponent;
  let fixture: ComponentFixture<LoginComponent>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;

  beforeEach(async () => {
    authServiceSpy = jasmine.createSpyObj(
      'AuthService',
      ['login', 'pingWarmup', 'getDemoPersonas', 'quickLoginAs', 'sendLoginPhoneOtp', 'loginWithPhoneOtp'],
      { currentUser$: of(null) }
    );
    authServiceSpy.getDemoPersonas.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: authServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create LoginComponent instance', () => {
    expect(component).toBeTruthy();
  });

  it('should toggle password visibility and login modes', () => {
    expect(component.showPassword).toBeFalse();
    component.showPassword = true;
    expect(component.showPassword).toBeTrue();

    expect(component.loginMode).toBe('PASSWORD');
    component.loginMode = 'PHONE_OTP';
    expect(component.loginMode).toBe('PHONE_OTP');
  });

  it('should call quickLoginAs for quick persona sign-in', () => {
    authServiceSpy.quickLoginAs.and.returnValue(of({ token: 't', roles: ['SEEKER'], user: {} } as any));
    component.loginAsPersona('seeker1');
    expect(authServiceSpy.quickLoginAs).toHaveBeenCalledWith('seeker1');
  });
});
