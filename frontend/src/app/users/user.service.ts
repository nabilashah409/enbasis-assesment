import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface User {
  id: number;
  username: string;
  role: string;
}

/** Current user profile (from /me). */
export interface UserProfile {
  id: number;
  username: string;
  email: string | null;
  role: string;
}

@Injectable({ providedIn: 'root' })
export class UserService {
  private base = `${environment.apiUrl}/api/users`;

  constructor(private http: HttpClient) {}

  list() {
    return this.http.get<User[]>(this.base);
  }

  getProfile() {
    return this.http.get<UserProfile>(`${this.base}/me`);
  }

  updateProfile(email: string | null) {
    return this.http.patch<UserProfile>(`${this.base}/me`, { email: email?.trim() || null });
  }

  changePassword(currentPassword: string, newPassword: string) {
    return this.http.post<void>(`${this.base}/me/change-password`, { currentPassword, newPassword });
  }

  getStoreIds(userId: number) {
    return this.http.get<number[]>(`${this.base}/${userId}/stores`);
  }

  setStoreAccess(userId: number, storeIds: number[]) {
    return this.http.put<number[]>(`${this.base}/${userId}/stores`, { storeIds });
  }
}
