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
      ['login', 'pingWarmup', 'getDemoPersonas', 'quickLoginAs', 'getGoogleAuthConfig', 'loginWithGoogle'],
      { currentUser$: of(null) }
    );
    authServiceSpy.getDemoPersonas.and.returnValue(of([]));
    authServiceSpy.getGoogleAuthConfig.and.returnValue(of({ enabled: false, clientId: '' }));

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

  it('should toggle password visibility and render email/password login without phone OTP tab', () => {
    expect(component.showPassword).toBeFalse();
    component.showPassword = true;
    expect(component.showPassword).toBeTrue();
    const text = fixture.nativeElement.textContent || '';
    expect(text).not.toContain('Phone SMS OTP');
  });

  it('should call quickLoginAs for quick persona sign-in', () => {
    authServiceSpy.quickLoginAs.and.returnValue(of({ token: 't', roles: ['SEEKER'], user: {} } as any));
    component.loginAsPersona('seeker1');
    expect(authServiceSpy.quickLoginAs).toHaveBeenCalledWith('seeker1');
  });

  it('should render Continue with Google button and handle Google OAuth token callback', () => {
    const text = fixture.nativeElement.textContent || '';
    expect(text).toContain('Continue with Google');

    component.googleClientId = 'test-google-client-id';
    authServiceSpy.loginWithGoogle.and.returnValue(of({ token: 't', roles: ['SEEKER'], user: {} } as any));

    (window as any).google = {
      accounts: {
        oauth2: {
          initTokenClient: (cfg: any) => ({
            requestAccessToken: () => cfg.callback({ access_token: 'google-access-token-123' })
          })
        }
      }
    };

    component.continueWithGoogle();
    expect(authServiceSpy.loginWithGoogle).toHaveBeenCalledWith({ accessToken: 'google-access-token-123' });
    delete (window as any).google;
  });
});
