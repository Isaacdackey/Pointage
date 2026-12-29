import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, map, tap } from 'rxjs';
import { environment } from '../../../environments/environment';

export type UserRole = 'SUPER_ADMIN' | 'USER';

export interface UserSession {
  id: number;
  username: string;
  fullName: string;
  role: UserRole;
  roleLabel: string;
  location: string;
  avatarText: string;
  canDelete: boolean;
  token: string;
}

export interface ApiRestResponse<T> {
  success: boolean;
  status: number;
  message: string;
  data: T;
  timestamp: string;
}

export interface AuthApiPayload {
  token: string;
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  location: string;
}

const STORAGE_KEY = 'geofleet_session';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private http = inject(HttpClient);
  private currentUserSubject = new BehaviorSubject<UserSession | null>(this.loadStoredSession());
  currentUser$: Observable<UserSession | null> = this.currentUserSubject.asObservable();

  private loadStoredSession(): UserSession | null {
    try {
      const stored = localStorage.getItem(STORAGE_KEY);
      if (!stored) {
        return null;
      }
      const parsed = JSON.parse(stored) as UserSession;
      if (!parsed || !parsed.token || !this.isTokenNotExpired(parsed.token)) {
        localStorage.removeItem(STORAGE_KEY);
        return null;
      }
      return parsed;
    } catch {
      return null;
    }
  }

  private isTokenNotExpired(token: string): boolean {
    const parts = token.split('.');
    if (parts.length !== 3) {
      return false;
    }
    try {
      const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      const payload = JSON.parse(atob(padded)) as { exp?: number };
      if (!payload.exp) {
        return false;
      }
      return Math.floor(Date.now() / 1000) < payload.exp;
    } catch {
      return false;
    }
  }

  getCurrentUser(): UserSession | null {
    const current = this.currentUserSubject.getValue();
    if (current && !this.isTokenNotExpired(current.token)) {
      this.logout();
      return null;
    }
    return current;
  }

  getToken(): string | null {
    return this.getCurrentUser()?.token ?? null;
  }

  isAuthenticated(): boolean {
    return this.getCurrentUser() !== null;
  }

  getUserRole(): UserRole | null {
    return this.getCurrentUser()?.role ?? null;
  }

  loginWithCredentials(email: string, password: string): Observable<UserSession> {
    return this.http.post<ApiRestResponse<AuthApiPayload>>(
      `${environment.apiUrl}/users/login`,
      { email: email.trim().toLowerCase(), password }
    ).pipe(
      map(res => {
        if (!res.success || !res.data?.token) {
          throw new Error(res.message || 'Échec de l\'authentification');
        }
        return this.toSession(res.data);
      }),
      tap(session => this.persistSession(session))
    );
  }

  changePassword(currentPassword: string, newPassword: string, confirmPassword: string): Observable<ApiRestResponse<void>> {
    const user = this.getCurrentUser();
    if (!user) {
      throw new Error('Utilisateur non authentifié');
    }
    return this.http.patch<ApiRestResponse<void>>(
      `${environment.apiUrl}/users/${user.id}/change-password`,
      { currentPassword, newPassword, confirmPassword }
    );
  }

  setSessionFromPayload(payload: AuthApiPayload): UserSession {
    const session = this.toSession(payload);
    this.persistSession(session);
    return session;
  }

  private toSession(payload: AuthApiPayload): UserSession {
    const initials = (payload.fullName || payload.email)
      .split(/\s+/)
      .filter(Boolean)
      .map(part => part[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();

    return {
      id: payload.id,
      username: payload.email,
      fullName: payload.fullName,
      role: payload.role,
      roleLabel: payload.role === 'SUPER_ADMIN' ? 'Super Administrateur' : 'Responsable Flotte & Logistique',
      location: payload.location || 'Exploitation',
      avatarText: initials || 'GF',
      canDelete: payload.role === 'SUPER_ADMIN',
      token: payload.token
    };
  }

  private persistSession(session: UserSession): void {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    } catch {
      // Stockage local indisponible
    }
    this.currentUserSubject.next(session);
  }

  logout(): void {
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      // ignore
    }
    this.currentUserSubject.next(null);
  }
}
