import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RestockOrderService, RestockOrder } from './restock-order.service';
import { StoreService, Store } from '../stores/store.service';
import { RestockService, RestockReportItem } from '../restock/restock.service';
import { PageCardComponent } from '../shared/components/page-card/page-card.component';
import { DataTableComponent } from '../shared/components/data-table/data-table.component';
import { DialogComponent } from '../shared/components/dialog/dialog.component';
import type { DataColumn, TableActionButton, TableActionEvent } from '../shared/models/data-table.model';
import { getApiErrorMessage } from '../shared/utils/api.util';

@Component({
  selector: 'app-restock-orders',
  standalone: true,
  imports: [CommonModule, FormsModule, PageCardComponent, DataTableComponent, DialogComponent],
  templateUrl: './restock-orders.component.html',
})
export class RestockOrdersComponent implements OnInit {
  orders: RestockOrder[] = [];
  stores: Store[] = [];
  selectedStoreId: number | null = null;
  loading = false;
  error = '';
  detailOpen = false;
  selectedOrder: RestockOrder | null = null;
  statusOptions = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'];
  updateStatusValue = '';

  placeOrderDialogOpen = false;
  placeOrderReport: RestockReportItem[] = [];
  placeOrderStoreId: number | null = null;
  placeOrderLines: { item: RestockReportItem; quantity: number }[] = [];
  placeOrderExpectedDate = '';
  placeOrderNotes = '';
  placeOrderSubmitting = false;
  placeOrderLoadingReport = false;

  tableColumns: DataColumn[] = [
    { key: 'storeName', label: 'Store' },
    { key: 'status', label: 'Status' },
    { key: 'expectedDeliveryAt', label: 'Expected delivery', type: 'date' },
    { key: 'createdAt', label: 'Created' },
    { key: 'createdByUsername', label: 'Placed by' },
  ];

  tableActions: TableActionButton[] = [
    { id: 'view', label: 'View / Track', class: 'secondary' },
  ];

  constructor(
    private restockOrderService: RestockOrderService,
    private storeService: StoreService,
    private restockService: RestockService,
  ) {}

  ngOnInit(): void {
    this.storeService.list().subscribe({ next: (list) => this.stores = list });
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.restockOrderService.list(this.selectedStoreId ?? undefined).subscribe({
      next: (list) => { this.orders = list; this.loading = false; },
      error: (e) => { this.error = getApiErrorMessage(e, 'Failed to load orders'); this.loading = false; },
    });
  }

  onTableAction(event: TableActionEvent<RestockOrder>): void {
    if (event.actionId === 'view') {
      this.selectedOrder = event.row;
      this.updateStatusValue = event.row.status;
      this.detailOpen = true;
    }
  }

  saveStatus(): void {
    if (!this.selectedOrder) return;
    this.restockOrderService.updateStatus(this.selectedOrder.id, this.updateStatusValue).subscribe({
      next: (updated) => {
        this.selectedOrder = updated;
        const idx = this.orders.findIndex(o => o.id === updated.id);
        if (idx >= 0) this.orders[idx] = updated;
        this.detailOpen = false;
      },
      error: (e) => this.error = getApiErrorMessage(e, 'Update failed'),
    });
  }

  formatDate(s: string | null): string {
    if (!s) return '—';
    try {
      return new Date(s).toLocaleDateString(undefined, { dateStyle: 'short' });
    } catch {
      return s;
    }
  }

  get storesInReport(): { id: number; name: string }[] {
    const storeIds = new Set(this.placeOrderReport.map(r => r.storeId));
    return this.stores.filter(s => storeIds.has(s.id));
  }

  openPlaceOrderDialog(): void {
    this.placeOrderStoreId = null;
    this.placeOrderLines = [];
    this.placeOrderExpectedDate = '';
    this.placeOrderNotes = '';
    this.placeOrderDialogOpen = true;
    this.placeOrderLoadingReport = true;
    this.restockService.getReport(undefined).subscribe({
      next: (list) => {
        this.placeOrderReport = list;
        this.placeOrderStoreId = this.storesInReport[0]?.id ?? null;
        this.refreshPlaceOrderLines();
        this.placeOrderLoadingReport = false;
      },
      error: () => {
        this.placeOrderLoadingReport = false;
      },
    });
  }

  onPlaceOrderStoreChange(): void {
    this.refreshPlaceOrderLines();
  }

  refreshPlaceOrderLines(): void {
    if (this.placeOrderStoreId == null) {
      this.placeOrderLines = [];
      return;
    }
    const forStore = this.placeOrderReport.filter(r => r.storeId === this.placeOrderStoreId);
    this.placeOrderLines = forStore
      .filter(r => r.restockSoon || (r.suggestedOrderQty != null && r.suggestedOrderQty > 0))
      .map(item => ({ item, quantity: item.suggestedOrderQty ?? 1 }));
  }

  submitPlaceOrder(): void {
    const lines = this.placeOrderLines.filter(l => l.quantity > 0);
    if (!this.placeOrderStoreId || lines.length === 0) {
      this.error = 'Select a store and at least one product with quantity.';
      return;
    }
    this.placeOrderSubmitting = true;
    this.error = '';
    this.restockOrderService.placeOrder({
      storeId: this.placeOrderStoreId,
      lines: lines.map(l => ({ storeProductId: l.item.productId, quantity: l.quantity })),
      expectedDeliveryAt: this.placeOrderExpectedDate ? this.placeOrderExpectedDate + 'T12:00:00Z' : null,
      notes: this.placeOrderNotes || null,
    }).subscribe({
      next: () => {
        this.placeOrderDialogOpen = false;
        this.placeOrderSubmitting = false;
        this.load();
      },
      error: (e) => {
        this.error = getApiErrorMessage(e, 'Failed to place order');
        this.placeOrderSubmitting = false;
      },
    });
  }
}
