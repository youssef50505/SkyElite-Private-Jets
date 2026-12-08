import { TestBed } from '@angular/core/testing';
import { HttpRequest, HttpResponse } from '@angular/common/http';
import { of } from 'rxjs';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from '../services/auth.service';

describe('authInterceptor', () => {
  let token: string | null;

  beforeEach(() => {
    token = null;
    TestBed.configureTestingModule({
      providers: [{ provide: AuthService, useValue: { getToken: () => token } }],
    });
  });

  const run = (request: HttpRequest<unknown>) => {
    let seen: HttpRequest<unknown> | undefined;
    TestBed.runInInjectionContext(() =>
      authInterceptor(request, (req) => {
        seen = req as HttpRequest<unknown>;
        return of(new HttpResponse({ status: 200 }));
      }).subscribe()
    );
    return seen!;
  };

  it('passes the request through untouched without a token', () => {
    expect(run(new HttpRequest('GET', '/api/v1/flights')).headers.has('Authorization')).toBe(false);
  });

  it('adds the bearer token', () => {
    token = 'jwt-abc';
    expect(run(new HttpRequest('GET', '/api/v1/flights')).headers.get('Authorization')).toBe('Bearer jwt-abc');
  });
});
