import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface RestockOrderLineDto {
  id: number;
  storeProductId: number;
  productName: string;
  quantity: number;
  receivedQuantity: number;
}

export interface RestockOrder {
  id: number;
  storeId: number;
  storeName: string;
  status: string;
  expectedDeliveryAt: string | null;
  deliveredAt: string | null;
  notes: string | null;
  createdAt: string;
  createdById: number | null;
  createdByUsername: string | null;
  lines: RestockOrderLineDto[];
}

export interface PlaceRestockOrderRequest {
  storeId: number;
  lines: { storeProductId: number; quantity: number }[];
  expectedDeliveryAt?: string | null;
  notes?: string | null;
}

@Injectable({ providedIn: 'root' })
export class RestockOrderService {
  private base = `${environment.apiUrl}/api/restock-orders`;

  constructor(private http: HttpClient) {}

  list(storeId?: number) {
    let params = new HttpParams();
    if (storeId != null) params = params.set('storeId', String(storeId));
    return this.http.get<RestockOrder[]>(this.base, { params });
  }

  get(id: number) {
    return this.http.get<RestockOrder>(`${this.base}/${id}`);
  }

  placeOrder(request: PlaceRestockOrderRequest) {
    return this.http.post<RestockOrder>(this.base, request);
  }

  updateStatus(id: number, status: string) {
    return this.http.patch<RestockOrder>(`${this.base}/${id}/status`, { status });
  }
}
