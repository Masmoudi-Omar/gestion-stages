import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { jwtInterceptor } from './jwt.interceptor';

describe('jwtInterceptor', () => {
  let http: HttpClient;
  let ctrl: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('gs_token', 'jeton-abc');
    localStorage.setItem('gs_username', 'sami');
    localStorage.setItem('gs_roles', JSON.stringify(['ROLE_ETUDIANT']));

    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'login', children: [] }]),
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    ctrl = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => {
    ctrl.verify();
    localStorage.clear();
  });

  it('adds the Bearer token to /api requests', () => {
    http.get('/api/stages').subscribe();

    const req = ctrl.expectOne('/api/stages');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jeton-abc');
    req.flush([]);
  });

  it('does not add the token to the login request', () => {
    http.post('/api/auth/login', { username: 'sami', password: 'etud123' }).subscribe();

    const req = ctrl.expectOne('/api/auth/login');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({ token: 'nouveau', username: 'sami', roles: ['ROLE_ETUDIANT'] });
  });

  it('clears the session when the API answers 401', () => {
    http.get('/api/stages').subscribe({ error: () => undefined });

    const req = ctrl.expectOne('/api/stages');
    req.flush({ message: 'Authentification requise', statut: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.estConnecte()).toBe(false);
  });
});
