import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface Category {
  id: number;
  storeId: number;
  name: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private base = `${environment.apiUrl}/api/categories`;

  constructor(private http: HttpClient) {}

  listByStore(storeId: number) {
    return this.http.get<Category[]>(this.base, { params: { storeId } });
  }

  get(id: number) {
    return this.http.get<Category>(`${this.base}/${id}`);
  }

  create(body: { storeId: number; name: string }) {
    return this.http.post<Category>(this.base, body);
  }

  update(id: number, body: { storeId: number; name: string }) {
    return this.http.put<Category>(`${this.base}/${id}`, body);
  }

  delete(id: number) {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' });
  }
}
