import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { authGuard } from './auth.guard';
import { AuthService } from '../services/auth.service';

describe('authGuard', () => {
  let authenticated: boolean;

  beforeEach(() => {
    authenticated = false;
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { isAuthenticated: () => authenticated } },
        { provide: Router, useValue: { parseUrl: (url: string) => ({ url }) } },
      ],
    });
  });

  it('allows the route when the user has a token', () => {
    authenticated = true;
    expect(TestBed.runInInjectionContext(() => authGuard({} as any, {} as any))).toBe(true);
  });

  it('redirects to /login when the user is signed out', () => {
    expect(TestBed.runInInjectionContext(() => authGuard({} as any, {} as any))).toEqual({ url: '/login' });
  });
});
