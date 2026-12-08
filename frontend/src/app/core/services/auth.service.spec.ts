import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('starts signed out', () => {
    expect(service.isAuthenticated()).toBe(false);
    expect(service.getToken()).toBeNull();
    expect(service.getUserRole()).toBeNull();
    expect(service.getCurrentUser()).toBeNull();
  });

  it('stores the session when the login call succeeds', () => {
    let response: any;
    service.login({ email: 'passenger@skyelite.com', password: 'password123' }).subscribe((r) => (response = r));

    const request = httpMock.expectOne('http://localhost:8080/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'passenger@skyelite.com', password: 'password123' });
    request.flush({ token: 'jwt-1', role: 'PASSENGER', email: 'passenger@skyelite.com' });

    expect(response.token).toBe('jwt-1');
    expect(service.isAuthenticated()).toBe(true);
    expect(service.getToken()).toBe('jwt-1');
    expect(service.getUserRole()).toBe('PASSENGER');
    expect(service.getCurrentUser()).toEqual({ email: 'passenger@skyelite.com' });
    expect(localStorage.getItem('token')).toBe('jwt-1');
    expect(localStorage.getItem('role')).toBe('PASSENGER');
  });

  it('keeps the previous session when the login call fails', () => {
    service.login({ email: 'a@b.c', password: 'x' }).subscribe({ error: () => undefined });
    httpMock.expectOne('http://localhost:8080/api/v1/auth/login').flush(
      { message: 'Bad credentials' },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(service.isAuthenticated()).toBe(false);
    expect(localStorage.getItem('token')).toBeNull();
  });

  it('stores the session when registration succeeds', () => {
    service.register({ email: 'new@skyelite.com', password: 'password123' }).subscribe();
    const request = httpMock.expectOne('http://localhost:8080/api/v1/auth/register');
    expect(request.request.method).toBe('POST');
    request.flush({ token: 'jwt-2', role: 'PASSENGER', email: 'new@skyelite.com' });

    expect(service.getToken()).toBe('jwt-2');
    expect(service.getUserRole()).toBe('PASSENGER');
  });

  it('clears everything on logout', () => {
    service.login({ email: 'a@b.c', password: 'x' }).subscribe();
    httpMock.expectOne('http://localhost:8080/api/v1/auth/login').flush({ token: 'jwt-3', role: 'ADMIN', email: 'a@b.c' });

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.getCurrentUser()).toBeNull();
    expect(localStorage.getItem('token')).toBeNull();
    expect(localStorage.getItem('role')).toBeNull();
    expect(localStorage.getItem('email')).toBeNull();
  });

  it('restores a session saved in localStorage', () => {
    TestBed.resetTestingModule();
    localStorage.setItem('token', 'stored-token');
    localStorage.setItem('role', 'AGENT');
    localStorage.setItem('email', 'agent@skyelite.com');

    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fresh = TestBed.inject(AuthService);

    expect(fresh.isAuthenticated()).toBe(true);
    expect(fresh.getUserRole()).toBe('AGENT');
    expect(fresh.getCurrentUser()).toEqual({ email: 'agent@skyelite.com' });
  });
});
