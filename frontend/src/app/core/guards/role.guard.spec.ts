import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { roleGuard } from './role.guard';
import { AuthService } from '../services/auth.service';

describe('roleGuard', () => {
  let state: { authenticated: boolean; role: string | null };
  let navigated: string[];

  const routeWith = (roles?: string[]) => ({ data: roles ? { roles } : {} }) as any;

  beforeEach(() => {
    state = { authenticated: true, role: 'ADMIN' };
    navigated = [];
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => state.authenticated, getUserRole: () => state.role },
        },
        { provide: Router, useValue: { navigate: (commands: string[]) => navigated.push(commands.join('/')) } },
      ],
    });
  });

  it('sends a signed-out visitor to /login', () => {
    state.authenticated = false;
    const result = TestBed.runInInjectionContext(() => roleGuard(routeWith(['ADMIN']), {} as any));
    expect(result).toBe(false);
    expect(navigated).toEqual(['/login']);
  });

  it('allows a role listed on the route', () => {
    const result = TestBed.runInInjectionContext(() => roleGuard(routeWith(['ADMIN', 'OPERATIONS']), {} as any));
    expect(result).toBe(true);
    expect(navigated).toEqual([]);
  });

  it('sends a user with the wrong role to /home', () => {
    state.role = 'PASSENGER';
    const result = TestBed.runInInjectionContext(() => roleGuard(routeWith(['ADMIN']), {} as any));
    expect(result).toBe(false);
    expect(navigated).toEqual(['/home']);
  });

  it('allows any signed-in user when the route lists no roles', () => {
    state.role = 'AGENT';
    expect(TestBed.runInInjectionContext(() => roleGuard(routeWith(), {} as any))).toBe(true);
  });
});
