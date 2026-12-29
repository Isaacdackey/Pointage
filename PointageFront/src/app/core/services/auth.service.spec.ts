import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';

function makeJwt(expSeconds: number): string {
  const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const payload = btoa(JSON.stringify({ sub: 'admin@geofleet.sn', uid: 1, role: 'SUPER_ADMIN', exp: expSeconds }));
  return `${header}.${payload}.signature`;
}

describe('AuthService', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('should NOT auto-login as SUPER_ADMIN when localStorage is empty', () => {
    const service = TestBed.inject(AuthService);
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.getCurrentUser()).toBeNull();
    expect(service.getToken()).toBeNull();
  });

  it('should reject an expired JWT from localStorage', () => {
    localStorage.setItem('geofleet_session', JSON.stringify({
      id: 1,
      username: 'admin@geofleet.sn',
      fullName: 'Amadou Diallo',
      role: 'SUPER_ADMIN',
      roleLabel: 'Super Administrateur',
      location: 'Dakar',
      avatarText: 'AD',
      canDelete: true,
      token: makeJwt(Math.floor(Date.now() / 1000) - 60)
    }));

    const service = TestBed.inject(AuthService);
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.getCurrentUser()).toBeNull();
  });

  it('should accept a valid non-expired JWT session and clear it on logout', () => {
    const service = TestBed.inject(AuthService);
    const validToken = makeJwt(Math.floor(Date.now() / 1000) + 3600);

    service.setSessionFromPayload({
      id: 1,
      email: 'admin@geofleet.sn',
      fullName: 'Amadou Diallo',
      role: 'SUPER_ADMIN',
      location: 'Dakar',
      token: validToken
    });

    expect(service.isAuthenticated()).toBeTrue();
    expect(service.getToken()).toBe(validToken);

    service.logout();
    expect(service.isAuthenticated()).toBeFalse();
    expect(localStorage.getItem('geofleet_session')).toBeNull();
  });
});
