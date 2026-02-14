import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface Store {
  id: number;
  name: string;
  slug: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class StoreService {
  private base = `${environment.apiUrl}/api/stores`;

  constructor(private http: HttpClient) {}

  list() {
    return this.http.get<Store[]>(this.base);
  }

  get(id: number) {
    return this.http.get<Store>(`${this.base}/${id}`);
  }

  create(body: { name: string; slug: string }) {
    return this.http.post<Store>(this.base, body);
  }

  update(id: number, body: { name: string; slug: string }) {
    return this.http.put<Store>(`${this.base}/${id}`, body);
  }

  delete(id: number) {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' });
  }
}
