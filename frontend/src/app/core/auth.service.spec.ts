import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('stores the token and profile returned by /api/auth/login', () => {
    auth.connexion({ username: 'sami', password: 'etud123' }).subscribe();

    const req = http.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'sami', password: 'etud123' });
    req.flush({ token: 'jeton-abc', username: 'sami', roles: ['ROLE_ETUDIANT'] });

    expect(auth.estConnecte()).toBe(true);
    expect(auth.token()).toBe('jeton-abc');
    expect(auth.username()).toBe('sami');
    expect(auth.roles()).toEqual(['ROLE_ETUDIANT']);
    expect(localStorage.getItem('gs_token')).toBe('jeton-abc');
  });

  it('clears the session on logout', () => {
    auth.connexion({ username: 'sami', password: 'etud123' }).subscribe();
    const req = http.expectOne('/api/auth/login');
    req.flush({ token: 'jeton-abc', username: 'sami', roles: ['ROLE_ETUDIANT'] });
    expect(auth.estConnecte()).toBe(true);

    auth.viderSession();

    expect(auth.estConnecte()).toBe(false);
    expect(localStorage.getItem('gs_token')).toBeNull();
  });
});
