import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

export interface RestockReportItem {
  storeId: number;
  storeName: string;
  productId: number;
  productName: string;
  ourPrice: number;
  stock: number;
  restockAt: number;
  restockSoon: boolean;
  marketPrice: number | null;
  priceFlag: string;
  suggestedOrderQty?: number;
  leadTimeDays?: number | null;
  estimatedArrivalAt?: string | null;
  estimatedDaysUntilOutOfStock?: number | null;
}

@Injectable({ providedIn: 'root' })
export class RestockService {
  private base = `${environment.apiUrl}/api/restock`;

  constructor(private http: HttpClient) {}

  getReport(storeId?: number) {
    const options = storeId != null ? { params: { storeId: String(storeId) } } : {};
    return this.http.get<RestockReportItem[]>(`${this.base}/report`, options);
  }

  /** Run market price refresh from PricesAPI (admin/manager only). */
  refreshPrices() {
    return this.http.post<{ ok: boolean; message: string }>(`${this.base}/refresh-prices`, {});
  }

  /** Simulate dummy sales: randomly reduce stock on up to 5 products (for testing low-stock flow). */
  simulateSales() {
    return this.http.post<{
      ok: boolean;
      updated: number;
      items: Array<{ productName: string; storeName: string; reducedBy: number; newStock: number }>;
    }>(`${this.base}/simulate-sales`, {});
  }
}
