import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface Product {
  id: number;
  storeId: number;
  categoryId: number;
  name: string;
  description: string | null;
  price: number;
  stock: number;
  seller: string | null;
  restockAt: number;
  createdAt: string;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class ProductService {
  private base = `${environment.apiUrl}/api/products`;

  constructor(private http: HttpClient) {}

  list(storeId: number, categoryId?: number) {
    const params: Record<string, number> = { storeId };
    if (categoryId != null) params['categoryId'] = categoryId;
    return this.http.get<Product[]>(this.base, { params });
  }

  get(id: number) {
    return this.http.get<Product>(`${this.base}/${id}`);
  }

  private toProductBody(body: Partial<Product> & { storeId: number; categoryId: number; name: string; price: number; stock: number }) {
    return {
      storeId: body.storeId,
      categoryId: body.categoryId,
      name: body.name,
      description: body.description ?? null,
      price: body.price,
      stock: body.stock ?? 0,
      seller: body.seller ?? null,
      restockAt: body.restockAt ?? 10,
    };
  }

  create(body: Partial<Product> & { storeId: number; categoryId: number; name: string; price: number; stock: number }) {
    return this.http.post<Product>(this.base, this.toProductBody(body));
  }

  update(id: number, body: Partial<Product> & { storeId: number; categoryId: number; name: string; price: number; stock: number }) {
    return this.http.put<Product>(`${this.base}/${id}`, this.toProductBody(body));
  }

  delete(id: number) {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' });
  }
}
