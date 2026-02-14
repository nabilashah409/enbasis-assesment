import { Injectable, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap, catchError, of } from 'rxjs';
import { environment } from '../../environments/environment';

export type Role = 'OWNER' | 'MANAGER' | 'VIEWER';

export interface LoginResponse {
  token: string;
  username: string;
  role: Role;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private tokenKey = 'auth_token';
  private usernameKey = 'auth_username';

  private tokenSignal = signal<string | null>(this.getStoredToken());
  private roleSignal = signal<Role | null>(localStorage.getItem('auth_role') as Role | null);
  token = this.tokenSignal.asReadonly();
  role = this.roleSignal.asReadonly();
  isLoggedIn = computed(() => !!this.tokenSignal());

  constructor(private http: HttpClient, private router: Router) {}

  private roleKey = 'auth_role';

  getStoredToken(): string | null {
    return localStorage.getItem(this.tokenKey);
  }

  private persistAuthAndNavigate(res: LoginResponse): void {
    localStorage.setItem(this.tokenKey, res.token);
    localStorage.setItem(this.usernameKey, res.username);
    if (res.role) localStorage.setItem(this.roleKey, res.role);
    this.tokenSignal.set(res.token);
    this.roleSignal.set(res.role ?? null);
    this.router.navigate(['/']);
  }

  login(username: string, password: string) {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/api/auth/login`, { username, password }).pipe(
      tap((res) => this.persistAuthAndNavigate(res)),
      catchError(() => of(null))
    );
  }

  register(username: string, password: string) {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/api/auth/register`, { username, password }).pipe(
      tap((res) => this.persistAuthAndNavigate(res)),
      catchError((err) => { throw err; })
    );
  }

  logout() {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.usernameKey);
    localStorage.removeItem(this.roleKey);
    this.tokenSignal.set(null);
    this.roleSignal.set(null);
    this.router.navigate(['/login']);
  }

  getUsername(): string | null {
    return localStorage.getItem(this.usernameKey);
  }
}
